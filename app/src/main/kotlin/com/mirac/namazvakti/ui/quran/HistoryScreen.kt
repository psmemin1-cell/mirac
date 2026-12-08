package com.mirac.namazvakti.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.quran.QuranData
import com.mirac.namazvakti.quran.ReadingSession
import com.mirac.namazvakti.quran.ReadingStats
import com.mirac.namazvakti.quran.Totals
import com.mirac.namazvakti.ui.common.BackTopBar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration

/** Filter: everything, free reading only (hatim id null), or one hatim. */
private sealed interface Filter {
    data object All : Filter
    data class Of(val hatimId: Long?) : Filter
}

@Composable
fun HistoryScreen(data: QuranData, use24h: Boolean, onBack: () -> Unit, onDelete: (start: Long) -> Unit) {
    var filter by remember { mutableStateOf<Filter>(Filter.All) }
    var deleting by remember { mutableStateOf<ReadingSession?>(null) }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val sessions = when (val f = filter) {
        Filter.All -> data.sessions
        is Filter.Of -> data.sessions.filter { it.hatimId == f.hatimId }
    }
    val days = ReadingStats.byDay(sessions, zone)
    val locale = LocalConfiguration.current.locales[0]
    val timeFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", locale)
    val dayFmt = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", locale)

    Scaffold(topBar = { BackTopBar(stringResource(R.string.quran_history), onBack) }) { p ->
        LazyColumn(
            Modifier.fillMaxSize().padding(p),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(filter == Filter.All, { filter = Filter.All }, label = { Text(stringResource(R.string.quran_all)) })
                    }
                    items(data.hatims, key = { it.id }) { h ->
                        FilterChip(
                            filter == Filter.Of(h.id),
                            { filter = Filter.Of(h.id) },
                            label = { Text(h.name) },
                            leadingIcon = { ColorDot(h.uiColor, 10) },
                        )
                    }
                    item {
                        FilterChip(
                            filter == Filter.Of(null),
                            { filter = Filter.Of(null) },
                            label = { Text(stringResource(R.string.quran_free_reading)) },
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val todayTotals = ReadingStats.between(sessions, zone, today, today)
                        SummaryTile(stringResource(R.string.quran_today), todayTotals, Modifier.weight(1f))
                        SummaryTile(
                            stringResource(R.string.quran_week),
                            ReadingStats.between(sessions, zone, today.minusDays(6), today),
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryTile(
                            stringResource(R.string.quran_month),
                            ReadingStats.between(sessions, zone, today.withDayOfMonth(1), today),
                            Modifier.weight(1f),
                        )
                        SummaryTile(stringResource(R.string.quran_total), ReadingStats.total(sessions), Modifier.weight(1f))
                    }
                }
            }
            item { DayBars(ReadingStats.lastDays(sessions, zone, today, CHART_DAYS)) }
            if (days.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.quran_no_sessions),
                        Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            days.forEach { (day, list) ->
                item(key = "d$day") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            dayFmt.format(day),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            durationText(list.sumOf { it.seconds.toLong() }),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                items(list, key = { it.start }) { s -> SessionRow(s, data, zone, timeFmt) { deleting = s } }
            }
        }
    }
    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(stringResource(R.string.quran_delete_session_q)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(s.start)
                    deleting = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SummaryTile(label: String, t: Totals, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(durationText(t.seconds), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.quran_session_pages, t.pages),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayBars(days: List<Pair<LocalDate, Long>>) {
    val max = days.maxOf { it.second }.coerceAtLeast(1)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Text(
            stringResource(R.string.quran_last_14),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(BAR_HEIGHT.dp + 20.dp), verticalAlignment = Alignment.Bottom) {
            days.forEach { (d, secs) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val h = (BAR_HEIGHT * secs / max).toInt()
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .fillMaxWidth()
                            .height(if (secs > 0) h.coerceAtLeast(3).dp else 2.dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                if (secs > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                    Text(
                        d.dayOfMonth.toString(),
                        Modifier.width(24.dp),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: ReadingSession, data: QuranData, zone: ZoneId, fmt: DateTimeFormatter, onClick: () -> Unit) {
    val h = data.hatim(s.hatimId)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(h?.uiColor ?: MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                h?.name ?: stringResource(R.string.quran_free_reading),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            val start = fmt.format(Instant.ofEpochMilli(s.start).atZone(zone))
            val end = fmt.format(Instant.ofEpochMilli(s.end).atZone(zone))
            val range = if (s.pages > 0) " · " + stringResource(R.string.quran_session_range, s.fromPage, s.toPage) else ""
            Text(
                "$start – $end$range",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(durationText(s.seconds.toLong()), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.quran_session_pages, s.pages),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val CHART_DAYS = 14
private const val BAR_HEIGHT = 90
