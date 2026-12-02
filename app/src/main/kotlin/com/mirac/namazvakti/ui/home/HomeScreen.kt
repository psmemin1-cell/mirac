package com.mirac.namazvakti.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.ui.common.Format
import com.mirac.namazvakti.ui.common.timeLabel

@Composable
fun HomeScreen(
    state: HomeState?,
    exactAlarmMissing: Boolean,
    onToggleReminder: (com.mirac.namazvakti.domain.Prayer) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocation: () -> Unit,
    onFixExactAlarm: () -> Unit,
    onOpenAdjustments: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings))
            }
        }
        if (state == null) return@Column

        // Header: next time + remaining, the one thing the app is for.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.home_next, stringResource(state.next.timeLabel())),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                Format.remaining(context, state.minutesLeft),
                fontSize = 44.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(20.dp))

        if (exactAlarmMissing) {
            Card(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.home_exact_alarm_missing),
                        Modifier.weight(1f).padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    TextButton(onClick = onFixExactAlarm) { Text(stringResource(R.string.action_allow)) }
                }
            }
        }

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.rows.forEach { row -> TimeRowView(row, state, onToggleReminder) }
        }

        Text(
            stringResource(R.string.home_accuracy_note),
            Modifier.fillMaxWidth().clickable(onClick = onOpenAdjustments).padding(vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clickable(onClick = onOpenLocation).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_place), contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(state.locationLabel, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            Text(
                Format.hijri(context, state.hijri),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimeRowView(
    row: TimeRow,
    state: HomeState,
    onToggleReminder: (com.mirac.namazvakti.domain.Prayer) -> Unit,
) {
    val highlight = row.isNext
    val container = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val content = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (row.isPast && !highlight) PAST_ALPHA else 1f)
            .background(container, RoundedCornerShape(16.dp))
            .padding(start = 18.dp, end = 4.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(row.prayer.timeLabel()),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = content,
        )
        Text(
            Format.time(row.at, state.zone, state.use24h),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = content,
        )
        val on = row.reminderOn
        if (on == null) {
            Spacer(Modifier.width(48.dp))
        } else {
            IconButton(onClick = { onToggleReminder(row.prayer) }) {
                Icon(
                    painterResource(if (on) R.drawable.ic_bell else R.drawable.ic_bell_off),
                    contentDescription = stringResource(
                        if (on) R.string.cd_reminder_on else R.string.cd_reminder_off,
                        stringResource(row.prayer.timeLabel()),
                    ),
                    tint = if (on) content else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

private const val PAST_ALPHA = 0.45f
