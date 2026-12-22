package com.mirac.namazvakti.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.LineSpacing
import com.mirac.namazvakti.quran.QuranFontChoice
import com.mirac.namazvakti.quran.QuranPrefs
import com.mirac.namazvakti.quran.ReaderTheme

private val ReaderTheme.label: Int get() = when (this) {
    ReaderTheme.AUTO -> R.string.reader_theme_auto
    ReaderTheme.WHITE -> R.string.reader_theme_white
    ReaderTheme.CREAM -> R.string.reader_theme_cream
    ReaderTheme.SEPIA -> R.string.reader_theme_sepia
    ReaderTheme.GREEN -> R.string.reader_theme_green
    ReaderTheme.NIGHT -> R.string.reader_theme_night
    ReaderTheme.BLACK -> R.string.reader_theme_black
}

private val QuranFontChoice.label: String get() = when (this) {
    QuranFontChoice.AMIRI -> "Amiri Quran"
    QuranFontChoice.SCHEHERAZADE -> "Scheherazade New"
    QuranFontChoice.NOTO_NASKH -> "Noto Naskh Arabic"
    QuranFontChoice.HAMDULLAH -> "Şeyh Hamdullah"
}

private val LineSpacing.label: Int get() = when (this) {
    LineSpacing.TIGHT -> R.string.reader_spacing_tight
    LineSpacing.NORMAL -> R.string.reader_spacing_normal
    LineSpacing.WIDE -> R.string.reader_spacing_wide
}

private const val SAMPLE = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"

/** Bottom sheet with the reading theme, typeface, size and line spacing; the page behind updates live. */
@Composable
fun AppearanceSheet(prefs: QuranPrefs, update: ((QuranPrefs) -> QuranPrefs) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
        Text(stringResource(R.string.reader_appearance), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        SectionTitle(R.string.reader_theme)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ReaderTheme.entries.forEach { t ->
                ThemeSwatch(t, selected = t == prefs.theme, family = prefs.font.effective().family()) { update { it.copy(theme = t) } }
            }
        }

        SectionTitle(R.string.reader_font)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            availableQuranFonts().forEach { f ->
                FontRow(f, selected = f == prefs.font.effective()) { update { it.copy(font = f) } }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionTitle(R.string.reader_fit_page)
                Text(
                    stringResource(R.string.reader_fit_page_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = prefs.fitPage, onCheckedChange = { on -> update { it.copy(fitPage = on) } })
        }

        SectionTitle(R.string.quran_text_size)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { update { it.copy(textSize = stepSize(it.textSize, -1)) } },
                enabled = prefs.textSize > QuranPrefs.MIN_TEXT_SIZE,
            ) { Text("A−", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Text(
                prefs.textSize.toString(),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            FilledTonalIconButton(
                onClick = { update { it.copy(textSize = stepSize(it.textSize, 1)) } },
                enabled = prefs.textSize < QuranPrefs.MAX_TEXT_SIZE,
            ) { Text("A+", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        }

        SectionTitle(R.string.reader_spacing)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LineSpacing.entries.forEach { s ->
                Choice(stringResource(s.label), selected = s == prefs.spacing, Modifier.weight(1f)) {
                    update { it.copy(spacing = s) }
                }
            }
        }
    }
}

private fun stepSize(size: Int, direction: Int) =
    (size + direction * QuranPrefs.TEXT_SIZE_STEP).coerceIn(QuranPrefs.MIN_TEXT_SIZE, QuranPrefs.MAX_TEXT_SIZE)

@Composable
private fun SectionTitle(res: Int) {
    Spacer(Modifier.height(18.dp))
    Text(stringResource(res), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ThemeSwatch(theme: ReaderTheme, selected: Boolean, family: FontFamily, onClick: () -> Unit) {
    val c = readerColors(theme)
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(c.paper)
                .border(
                    if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("بِسۡمِ", fontFamily = family, fontSize = 18.sp, color = c.ink)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(theme.label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else null,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FontRow(font: QuranFontChoice, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(110.dp)) {
            Text(font.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            if (selected) {
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            font.spell(SAMPLE),
            Modifier.weight(1f),
            fontFamily = font.family(),
            fontSize = 22.sp,
            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
            maxLines = 1,
        )
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        label,
        modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    )
}
