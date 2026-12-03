package com.mirac.namazvakti.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.ui.common.Format
import com.mirac.namazvakti.ui.common.timeLabel
import com.mirac.namazvakti.ui.theme.LocalAppColors
import java.util.Locale

@Composable
fun HomeScreen(
    state: HomeState?,
    exactAlarmMissing: Boolean,
    onToggleReminder: (Prayer) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenLocation: () -> Unit,
    onFixExactAlarm: () -> Unit,
    onOpenAdjustments: () -> Unit,
) {
    val app = LocalAppColors.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(onToggleTheme, onOpenReliability, onOpenSettings)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            if (exactAlarmMissing) ExactAlarmBanner(onFixExactAlarm)
            if (state == null) return@Column
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp)),
            ) {
                DateStrip(state)
                LocationAndClock(state, app.ink, onOpenLocation)
                TimeTable(state, onToggleReminder)
                Countdown(state)
                Spacer(Modifier.height(20.dp))
            }
            Text(
                stringResource(R.string.home_accuracy_note),
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAdjustments)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TopBar(onToggleTheme: () -> Unit, onOpenReliability: () -> Unit, onOpenSettings: () -> Unit) {
    val app = LocalAppColors.current
    Column(Modifier.fillMaxWidth().background(app.bar)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarButton(
                if (app.dark) R.drawable.ic_moon else R.drawable.ic_sun,
                stringResource(R.string.cd_toggle_theme),
                tint = if (app.dark) Color(0xFFE9E3B0) else Color(0xFFFFC233),
                onClick = onToggleTheme,
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_logo_bar), contentDescription = null, Modifier.size(44.dp))
            }
            BarButton(R.drawable.ic_help, stringResource(R.string.reliability_title), app.onBar, onOpenReliability)
            Spacer(Modifier.width(10.dp))
            BarButton(R.drawable.ic_settings, stringResource(R.string.settings), app.onBar, onOpenSettings)
        }
        // Thin accent line under the bar, as in the reference look.
        Box(Modifier.fillMaxWidth().height(3.dp).background(MaterialTheme.colorScheme.primary))
    }
}

@Composable
private fun BarButton(icon: Int, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(LocalAppColors.current.barButton)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ExactAlarmBanner(onFix: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.home_exact_alarm_missing),
            Modifier.weight(1f).padding(vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        TextButton(onClick = onFix) {
            Text(stringResource(R.string.action_allow), color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DateStrip(state: HomeState) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text(
            Format.gregorian(state.date),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            Format.hijri(androidx.compose.ui.platform.LocalContext.current, state.hijri),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun LocationAndClock(state: HomeState, ink: Color, onOpenLocation: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenLocation).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                state.locationLabel.substringBefore(',').upper(),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.35.em),
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                painterResource(R.drawable.ic_refresh),
                contentDescription = stringResource(R.string.location_change),
                Modifier.padding(start = 4.dp).size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        val compact = LocalConfiguration.current.screenHeightDp < SMALL_SCREEN_DP
        Text(
            Format.time(state.now, state.zone, state.use24h),
            style = TextStyle(
                fontSize = if (compact) 72.sp else 96.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.03).em,
            ),
            color = ink,
        )
    }
}

@Composable
private fun TimeTable(state: HomeState, onToggleReminder: (Prayer) -> Unit) {
    val rowHeight: Dp = if (LocalConfiguration.current.screenHeightDp < SMALL_SCREEN_DP) 42.dp else 50.dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            val header = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.25.em)
            val c = MaterialTheme.colorScheme.onSurfaceVariant
            Text(stringResource(R.string.home_col_time).upper(), Modifier.weight(1f), style = header, color = c)
            Text(stringResource(R.string.home_col_hour).upper(), style = header, color = c)
            Spacer(Modifier.width(BELL_SLOT))
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            state.rows.forEach { row -> PrayerRow(row, state, rowHeight, onToggleReminder) }
        }
    }
}

@Composable
private fun PrayerRow(row: TimeRow, state: HomeState, height: Dp, onToggleReminder: (Prayer) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val ink = LocalAppColors.current.ink
    val nameColor = when {
        row.isCurrent -> ink
        row.isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        else -> ink.copy(alpha = 0.88f)
    }
    val timeColor = when {
        row.isCurrent -> accent
        row.isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        else -> ink.copy(alpha = 0.88f)
    }
    val shape = RoundedCornerShape(14.dp)
    var mod = Modifier.fillMaxWidth().height(height)
    if (row.isCurrent) {
        mod = mod
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(2.dp, accent, shape)
    }
    Row(mod.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(row.prayer.timeLabel()).upper(),
            Modifier.weight(1f),
            style = TextStyle(
                fontSize = if (row.isCurrent) 26.sp else 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.16.em,
            ),
            color = nameColor,
            maxLines = 1,
        )
        Text(
            Format.time(row.at, state.zone, state.use24h),
            style = TextStyle(fontSize = if (row.isCurrent) 26.sp else 22.sp, fontWeight = FontWeight.ExtraBold),
            color = timeColor,
        )
        Box(
            Modifier.size(BELL_SLOT, height).clickable { onToggleReminder(row.prayer) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (row.reminderOn) R.drawable.ic_bell else R.drawable.ic_bell_off),
                contentDescription = stringResource(
                    if (row.reminderOn) R.string.cd_reminder_on else R.string.cd_reminder_off,
                    stringResource(row.prayer.timeLabel()),
                ),
                Modifier.size(18.dp),
                tint = if (row.reminderOn) accent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun Countdown(state: HomeState) {
    val label = if (state.next == Prayer.SUNRISE) {
        stringResource(R.string.countdown_label_sunrise)
    } else {
        stringResource(R.string.countdown_label, stringResource(state.next.timeLabel()))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label.upper(),
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.em),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
        )
        Text(
            Format.hms(state.nextAt - state.now),
            style = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Black, letterSpacing = 0.02.em),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Locale-aware upper case, so Turkish "i" becomes "İ" (İMSAK, İKİNDİ) and not "I". */
private fun String.upper(): String = uppercase(Locale.getDefault())

private val BELL_SLOT = 40.dp
private const val SMALL_SCREEN_DP = 700
