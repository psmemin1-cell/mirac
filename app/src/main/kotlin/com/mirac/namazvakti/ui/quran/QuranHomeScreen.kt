package com.mirac.namazvakti.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.Hatim
import com.mirac.namazvakti.quran.QuranData
import com.mirac.namazvakti.quran.QuranText
import com.mirac.namazvakti.quran.ReadingStats
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration

@Composable
fun QuranHomeScreen(data: QuranData, text: QuranText?, actions: QuranHomeActions) {
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Hatim?>(null) }
    var deleting by remember { mutableStateOf<Hatim?>(null) }
    val active = data.hatims.filterNot { it.completed }
    val done = data.hatims.filter { it.completed }.sortedByDescending { it.completedAt }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TabTopBar(
            stringResource(R.string.quran_title),
            start = { BarIcon(R.drawable.ic_list, stringResource(R.string.cd_surahs), actions::openSurahs) },
            end = { BarIcon(R.drawable.ic_history, stringResource(R.string.cd_history), actions::openHistory) },
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ContinueCard(data, text, actions) }
            item { StatsCard(data) }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.quran_hatims),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TextButton(onClick = { creating = true }) {
                        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.quran_new_hatim))
                    }
                }
            }
            if (active.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.quran_no_hatim),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(active, key = { it.id }) { h ->
                HatimCard(h, data, text, actions, onEdit = { editing = h }, onDelete = { deleting = h })
            }
            if (done.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.quran_completed_hatims),
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                items(done, key = { it.id }) { h ->
                    HatimCard(h, data, text, actions, onEdit = { editing = h }, onDelete = { deleting = h })
                }
            }
        }
    }

    val defaultName = stringResource(R.string.quran_hatim_default_name, data.hatims.size + 1)
    if (creating) {
        HatimDialog(null, defaultName, onDismiss = { creating = false }) { n, c, l ->
            actions.addHatim(n, c, l)
            creating = false
        }
    }
    editing?.let { h ->
        HatimDialog(h, h.name, onDismiss = { editing = null }) { n, c, l ->
            actions.editHatim(h.id, n, c, l)
            editing = null
        }
    }
    deleting?.let { h ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(stringResource(R.string.quran_delete_hatim_q, h.name)) },
            confirmButton = {
                TextButton(onClick = {
                    actions.deleteHatim(h.id)
                    deleting = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun ContinueCard(data: QuranData, text: QuranText?, actions: QuranHomeActions) {
    val hatim = data.hatim(data.prefs.lastHatimId)?.takeUnless { it.completed }
    val page = hatim?.page ?: data.prefs.lastPage
    val who = hatim?.name ?: stringResource(R.string.quran_free_reading)
    val surah = text?.surahsOnPage(page)?.firstOrNull()?.name
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { actions.openReader(hatim?.id, page) }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_book),
            null,
            Modifier.size(36.dp),
            tint = hatim?.uiColor ?: MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.quran_continue),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                listOfNotNull(who, surah).joinToString(" · ") + " · " + stringResource(R.string.quran_page, page),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun StatsCard(data: QuranData) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val s = data.sessions
    val streak = ReadingStats.streak(s, zone, today)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            StatTile(stringResource(R.string.quran_today), ReadingStats.between(s, zone, today, today).seconds, Modifier.weight(1f))
            val week = ReadingStats.between(s, zone, today.minusDays(6), today).seconds
            StatTile(stringResource(R.string.quran_week), week, Modifier.weight(1f))
            StatTile(stringResource(R.string.quran_total), ReadingStats.total(s).seconds, Modifier.weight(1f))
        }
        if (streak > 1) {
            Text(
                stringResource(R.string.quran_streak, streak),
                Modifier.fillMaxWidth().padding(top = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StatTile(label: String, seconds: Long, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            durationText(seconds),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun HatimCard(
    h: Hatim,
    data: QuranData,
    text: QuranText?,
    actions: QuranHomeActions,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val color = h.uiColor
    var menu by remember { mutableStateOf(false) }
    val seconds = data.sessions.filter { it.hatimId == h.id }.sumOf { it.seconds.toLong() }
    val shape = RoundedCornerShape(20.dp)
    val locale = LocalConfiguration.current.locales[0]
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable { actions.openReader(h.id, h.page) },
    ) {
        Box(Modifier.width(8.dp).fillMaxHeight().background(color))
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    h.name,
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (h.label.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    LabelChip(h.label, color)
                }
                Spacer(Modifier.weight(0.01f))
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(painterResource(R.drawable.ic_more), stringResource(R.string.cd_more))
                    }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(
                            text = { Text(stringResource(if (h.completed) R.string.quran_restart else R.string.quran_mark_complete)) },
                            onClick = { menu = false; actions.setCompleted(h.id, !h.completed) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.quran_delete_hatim)) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
            val surahName = text?.let { t -> if (h.ayah > 0) t.surahs[t.surahOf(h.ayah) - 1].name else t.surahsOnPage(h.page).first().name }
            Text(
                listOfNotNull(stringResource(R.string.quran_hatim_page, h.page, QuranText.PAGES), surahName).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (h.completed) {
                val date = h.completedAt?.let {
                    DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
                        .format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
                }
                Text(
                    stringResource(R.string.quran_hatim_done_on, date.orEmpty()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    stringResource(R.string.quran_hatim_mark, bookmarkText(h, text)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { h.progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = color.copy(alpha = 0.18f),
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.quran_hatim_time, durationText(seconds)) + "  ·  %" + (h.progress * 100).toInt(),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!h.completed && h.page == QuranText.PAGES) {
                    FilledTonalButton(onClick = { actions.setCompleted(h.id, true) }) {
                        Text(stringResource(R.string.quran_mark_complete))
                    }
                } else if (!h.completed) {
                    Button(
                        onClick = { actions.openReader(h.id, h.page) },
                        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
                    ) { Text(stringResource(R.string.quran_read)) }
                }
            }
        }
    }
}

@Composable
fun bookmarkText(h: Hatim, text: QuranText?): String {
    if (h.ayah <= 0 || text == null) return stringResource(R.string.quran_hatim_mark_page)
    val a = text.ayah(h.ayah)
    return stringResource(R.string.quran_hatim_mark_ayah, text.surahs[a.surah - 1].name, a.number)
}
