package com.mirac.namazvakti.ui.quran

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.Ayah
import com.mirac.namazvakti.quran.Hatim
import com.mirac.namazvakti.quran.QuranData
import com.mirac.namazvakti.quran.QuranFontChoice
import com.mirac.namazvakti.quran.QuranPrefs
import com.mirac.namazvakti.quran.QuranText
import com.mirac.namazvakti.quran.ReadingTracker
import com.mirac.namazvakti.ui.theme.LocalAppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What a bottom sheet is open for: an ayah (index > 0) or the page ribbon (index 0). */
private data class MarkTarget(val page: Int, val ayah: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(text: QuranText?, data: QuranData, hatimId: Long?, startPage: Int, actions: ReaderActions) {
    val pager = rememberPagerState(initialPage = startPage.coerceIn(1, QuranText.PAGES) - 1) { QuranText.PAGES }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hatim = data.hatim(hatimId)
    val bookmarkSet = stringResource(R.string.quran_bookmark_set, hatim?.name.orEmpty())
    val active = data.hatims.filterNot { it.completed }
    val showMeal = data.prefs.showMeal
    var target by remember { mutableStateOf<MarkTarget?>(null) }
    var picking by remember { mutableStateOf(false) }
    var styling by remember { mutableStateOf(false) }
    var fullScreen by remember { mutableStateOf(false) }
    val fit = data.prefs.fitPage && !showMeal
    val full = fullScreen && fit
    SystemBarsHidden(full)
    val colors = readerColors(data.prefs.theme)
    val font = data.prefs.font.effective()
    val family = font.family()

    val tracker = remember(hatimId) { ReadingTracker(hatimId) }
    TrackReading(tracker, pager.settledPage + 1, actions)
    KeepScreenOn()
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { actions.pageSettled(it + 1) }
    }

    val page = pager.currentPage + 1
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!full) ReaderTopBar(text, page, showMeal, actions, onSurahs = { picking = true }, onStyle = { styling = true })
        Box(Modifier.weight(1f).background(colors.paper)) {
            if (text != null) {
                // Mushaf order: the next page lies to the left, as in a printed Qur'an.
                HorizontalPager(pager, Modifier.fillMaxSize(), reverseLayout = true, beyondViewportPageCount = 1) { index ->
                    PageView(
                        text = text,
                        page = index + 1,
                        hatims = active,
                        showMeal = showMeal,
                        fit = fit,
                        style = PageStyle(colors, family, font, data.prefs.textSize.toFloat(), data.prefs.spacing.em),
                        onAyah = { target = MarkTarget(index + 1, it) },
                        onTap = { if (fit) fullScreen = !fullScreen },
                        onRibbon = {
                            if (hatim != null && !hatim.completed) {
                                actions.bookmark(hatim.id, index + 1, 0)
                                Toast.makeText(context, bookmarkSet, Toast.LENGTH_SHORT).show()
                            } else {
                                target = MarkTarget(index + 1, 0)
                            }
                        },
                        onRibbonLong = { target = MarkTarget(index + 1, 0) },
                    )
                }
            }
        }
        if (!full) ReaderBottomBar(hatim, tracker)
    }

    target?.let { t ->
        ModalBottomSheet(onDismissRequest = { target = null }) {
            MarkSheet(text, t, active, hatimId, family, font) { h ->
                if (h == null) actions.createAndBookmark(t.page, t.ayah) else actions.bookmark(h.id, t.page, t.ayah)
                target = null
            }
        }
    }
    if (styling) {
        ModalBottomSheet(onDismissRequest = { styling = false }) {
            AppearanceSheet(data.prefs, actions.prefs)
        }
    }
    if (picking && text != null) {
        ModalBottomSheet(onDismissRequest = { picking = false }) {
            SurahList(text, Modifier.fillMaxWidth().height(520.dp)) { p ->
                picking = false
                scope.launch { pager.scrollToPage(p - 1) }
            }
        }
    }
}

/** Runs a [ReadingTracker] while the reader is visible and in the foreground. */
@Composable
private fun TrackReading(tracker: ReadingTracker, page: Int, actions: ReaderActions) {
    val currentPage by rememberUpdatedState(page)
    val save by rememberUpdatedState(actions.session)
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, tracker) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> tracker.start(currentPage, System.currentTimeMillis())
                Lifecycle.Event.ON_PAUSE -> tracker.stop(System.currentTimeMillis())?.let(save)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            tracker.start(currentPage, System.currentTimeMillis())
        }
        onDispose {
            owner.lifecycle.removeObserver(observer)
            tracker.stop(System.currentTimeMillis())?.let(save)
        }
    }
    LaunchedEffect(page) { tracker.turnTo(page, System.currentTimeMillis()) }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun ReaderTopBar(
    text: QuranText?,
    page: Int,
    showMeal: Boolean,
    actions: ReaderActions,
    onSurahs: () -> Unit,
    onStyle: () -> Unit,
) {
    val app = LocalAppColors.current
    Column(Modifier.fillMaxWidth().background(app.bar)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = actions.back) {
                Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back), tint = app.onBar)
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onSurahs).padding(4.dp)) {
                Text(
                    text?.surahsOnPage(page)?.joinToString(" · ") { it.name }.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = app.onBar,
                    maxLines = 1,
                )
                Text(
                    stringResource(R.string.quran_page, page) +
                        (text?.let { " · " + stringResource(R.string.quran_juz, it.juzOfPage(page)) } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = app.onBar.copy(alpha = 0.8f),
                )
            }
            BarChip(stringResource(if (showMeal) R.string.quran_mushaf else R.string.quran_meal)) {
                actions.prefs { it.copy(showMeal = !it.showMeal) }
            }
            IconButton(onClick = onStyle) {
                Icon(painterResource(R.drawable.ic_text_size), stringResource(R.string.reader_appearance), tint = app.onBar)
            }
            IconButton(onClick = onSurahs) {
                Icon(painterResource(R.drawable.ic_list), stringResource(R.string.cd_surahs), tint = app.onBar)
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.primary))
    }
}

@Composable
private fun BarChip(label: String, onClick: () -> Unit) {
    val app = LocalAppColors.current
    Text(
        label,
        Modifier
            .clip(RoundedCornerShape(50))
            .background(app.barButton)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = app.onBar,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ReaderBottomBar(hatim: Hatim?, tracker: ReadingTracker) {
    // Ticks in its own scope so only this row recomposes every second, not the pager.
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(tracker) {
        while (true) {
            seconds = tracker.elapsedSeconds(System.currentTimeMillis())
            delay(1000)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(hatim?.uiColor ?: MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(8.dp))
        Text(
            hatim?.name ?: stringResource(R.string.quran_free_reading),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
        Text(
            stringResource(R.string.quran_session_timer, clockText(seconds)),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageView(
    text: QuranText,
    page: Int,
    hatims: List<Hatim>,
    showMeal: Boolean,
    fit: Boolean,
    style: PageStyle,
    onAyah: (Int) -> Unit,
    onTap: () -> Unit,
    onRibbon: () -> Unit,
    onRibbonLong: () -> Unit,
) {
    val ayahs = remember(page) { text.page(page) }
    val marks = hatims.filter { it.ayah > 0 && text.pageOf(it.ayah) == page }.associateBy { it.ayah }
    val pageMarks = hatims.filter { it.page == page && it.ayah == 0 }
    // Split the page at surah starts; each run of ayahs flows as one paragraph.
    val runs = remember(page) {
        val r = mutableListOf<MutableList<Ayah>>()
        ayahs.forEach { a -> if (a.number == 1 || r.isEmpty()) r += mutableListOf(a) else r.last() += a }
        r
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }) {
        if (fit) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
            ) {
                PageMarks(text, page, ayahs, style.colors, Modifier.height(28.dp).padding(end = 48.dp))
                FitToHeight(
                    key = listOf(page, style.font, style.lineHeight, marks.keys),
                    minSp = MIN_FIT_SP,
                    maxSp = QuranPrefs.MAX_TEXT_SIZE.toFloat(),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { size ->
                    val sized = style.copy(textSize = size)
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        runs.forEach { run ->
                            if (run.first().number == 1) SurahHeader(text, run.first(), sized)
                            MushafText(text, run, marks, sized, onAyah)
                        }
                    }
                }
                Text(
                    arabicDigits(page),
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontFamily = style.family,
                    color = style.colors.muted,
                )
            }
        } else Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (ayahs.isNotEmpty()) PageMarks(text, page, ayahs, style.colors, Modifier.padding(end = 40.dp))
            if (showMeal) {
                ayahs.forEach { a ->
                    if (a.number == 1) SurahHeader(text, a, style)
                    MealAyah(text, a, marks[a.index], style, onAyah)
                }
                Text(
                    stringResource(R.string.quran_meal_source),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.colors.muted,
                )
            } else {
                runs.forEach { run ->
                    if (run.first().number == 1) SurahHeader(text, run.first(), style)
                    MushafText(text, run, marks, style, onAyah)
                }
            }
            Text(
                arabicDigits(page),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontFamily = style.family,
                color = style.colors.muted,
            )
        }
        // The page ribbon at the top-right: filled in each hatim's color that stopped here.
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 12.dp)
                .combinedClickable(onClick = onRibbon, onLongClick = onRibbonLong)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy((-6).dp),
        ) {
            if (pageMarks.isEmpty()) {
                Icon(
                    painterResource(R.drawable.ic_bookmark_border),
                    stringResource(R.string.cd_bookmark),
                    Modifier.size(32.dp),
                    tint = style.colors.muted,
                )
            } else {
                pageMarks.forEach { h ->
                    Icon(painterResource(R.drawable.ic_bookmark), h.name, Modifier.size(34.dp), tint = h.uiColor)
                }
            }
        }
    }
}

@Composable
private fun SurahHeader(text: QuranText, first: Ayah, style: PageStyle) {
    val surah = text.surahs[first.surah - 1]
    val c = style.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.card)
            .border(1.dp, c.cardBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            style.font.spell("سورة " + surah.arabicName),
            fontFamily = style.family,
            fontSize = 24.sp,
            color = c.accent,
        )
        Text(
            "${surah.number}. ${surah.name}",
            style = MaterialTheme.typography.labelMedium,
            color = c.muted,
        )
    }
    // Al-Fatiha's first ayah is the basmala itself; At-Tawba has none.
    if (surah.number != 1 && surah.number != 9) {
        Text(
            style.font.spell(text.ayah(1).arabic),
            Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontFamily = style.family,
            fontSize = (style.textSize - 2).sp,
            color = c.ink,
        )
    }
}

/** How the reading page is drawn: colors, typeface, size (sp) and line height (em). */
private data class PageStyle(
    val colors: ReaderColors,
    val family: FontFamily,
    val font: QuranFontChoice,
    val textSize: Float,
    val lineHeight: Float,
)

/** Smallest text size the fitted page may shrink to before it clips (the longest pages). */
private const val MIN_FIT_SP = 14f

private fun quranStyle(size: Float, color: Color, family: FontFamily, lineHeight: Float = 2.1f) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    color = color,
    textDirection = TextDirection.Rtl,
    textAlign = TextAlign.Justify,
)

@Composable
private fun MushafText(text: QuranText, run: List<Ayah>, marks: Map<Int, Hatim>, style: PageStyle, onAyah: (Int) -> Unit) {
    val ink = style.colors.ink
    val accent = style.colors.accent
    val annotated = buildAnnotatedString {
        run.forEach { a ->
            if (text.quarterStartingAt(a.index) != null) {
                withStyle(SpanStyle(color = accent, fontFamily = FontFamily.Default)) { append(HIZB_MARK) }
                append('\u00A0')
            }
            append(style.font.spell(a.arabic))
            append('\u00A0')
            val mark = marks[a.index]
            val style = SpanStyle(color = mark?.uiColor ?: accent, fontWeight = if (mark != null) FontWeight.Bold else null)
            withLink(LinkAnnotation.Clickable("a${a.index}", TextLinkStyles(style)) { onAyah(a.index) }) {
                append("\u06DD" + arabicDigits(a.number))
            }
            if (text.isSajda(a.index)) {
                withStyle(SpanStyle(color = accent, fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold)) {
                    append("\u00A0" + SAJDA_MARK)
                }
            }
            // A ribbon in the hatim's color right after the ayah where it stopped.
            if (mark != null) {
                append("\u00A0\u00A0")
                appendInlineContent("m${a.index}", "*")
            }
            append(' ')
        }
    }
    val ribbon = Placeholder(0.9.em, 1.2.em, PlaceholderVerticalAlign.Center)
    val inline = marks.filterKeys { k -> run.any { it.index == k } }.map { (index, h) ->
        "m$index" to InlineTextContent(ribbon) {
            Icon(painterResource(R.drawable.ic_bookmark), h.name, Modifier.fillMaxSize(), tint = h.uiColor)
        }
    }.toMap()
    Text(
        annotated,
        Modifier.fillMaxWidth(),
        style = quranStyle(style.textSize, ink, style.family, style.lineHeight),
        inlineContent = inline,
    )
}

@Composable
private fun MealAyah(text: QuranText, a: Ayah, mark: Hatim?, style: PageStyle, onAyah: (Int) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val c = style.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.card)
            .border(if (mark != null) 2.dp else 1.dp, mark?.uiColor ?: c.cardBorder, shape)
            .clickable { onAyah(a.index) }
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${a.surah}:${a.number}",
                Modifier
                    .clip(CircleShape)
                    .background(mark?.uiColor ?: c.accent)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (mark != null || !c.dark) Color.White else c.paper,
            )
            if (mark != null) {
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_bookmark), null, Modifier.size(16.dp), tint = mark.uiColor)
                Text(mark.name, style = MaterialTheme.typography.labelMedium, color = mark.uiColor)
            }
            text.quarterStartingAt(a.index)?.let { q ->
                Spacer(Modifier.width(8.dp))
                Text("$HIZB_MARK " + hizbLabel(q), style = MaterialTheme.typography.labelMedium, color = c.accent)
            }
            if (text.isSajda(a.index)) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "$SAJDA_MARK " + stringResource(R.string.quran_sajda),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            style.font.spell(a.arabic) + " ۝" + arabicDigits(a.number) +
                (if (text.isSajda(a.index)) " " + SAJDA_MARK else ""),
            Modifier.fillMaxWidth().padding(top = 6.dp),
            style = quranStyle(style.textSize - 2, c.ink, style.family, style.lineHeight),
        )
        Text(
            a.meal,
            Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = c.ink,
        )
    }
    if (a.index == text.ayahCount) Spacer(Modifier.height(4.dp))
}

/** Bottom sheet: the ayah (with its meal) or page, and one row per hatim to bookmark it for. */
@Composable
private fun MarkSheet(
    text: QuranText?,
    t: MarkTarget,
    hatims: List<Hatim>,
    current: Long?,
    family: FontFamily,
    font: QuranFontChoice,
    onPick: (Hatim?) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        if (t.ayah > 0 && text != null) {
            val a = text.ayah(t.ayah)
            Text(
                stringResource(R.string.quran_ayah_title, text.surahs[a.surah - 1].name, a.number),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                font.spell(a.arabic),
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                style = quranStyle(22f, MaterialTheme.colorScheme.onSurface, family),
            )
            Text(a.meal, style = MaterialTheme.typography.bodyLarge)
            if (text.isSajda(a.index)) {
                Text(
                    "$SAJDA_MARK " + stringResource(R.string.quran_sajda_note),
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.quran_bookmark_here),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Text(
                stringResource(R.string.quran_bookmark_page_for) + " · " + stringResource(R.string.quran_page, t.page),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        if (hatims.isEmpty()) {
            Text(stringResource(R.string.quran_need_hatim), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.quran_create_and_mark)) }
        }
        // The hatim the reader was opened for comes first.
        hatims.sortedByDescending { it.id == current }.forEach { h ->
            val here = if (t.ayah > 0) h.ayah == t.ayah else h.page == t.page && h.ayah == 0
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(h) }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(if (here) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border),
                    null,
                    Modifier.size(24.dp),
                    tint = h.uiColor,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(h.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.quran_hatim_mark, bookmarkText(h, text)) + " · " +
                            stringResource(R.string.quran_page, h.page),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (h.label.isNotBlank()) LabelChip(h.label, h.uiColor)
            }
        }
    }
}
