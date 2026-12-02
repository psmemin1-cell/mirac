package com.mirac.namazvakti.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.LocationMode
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.data.ThemeMode
import com.mirac.namazvakti.domain.AsrSchool
import com.mirac.namazvakti.domain.CalcMethod
import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.HighLatitude
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.notify.NotificationChannels
import com.mirac.namazvakti.ui.common.BackTopBar
import com.mirac.namazvakti.ui.common.ChoiceRow
import com.mirac.namazvakti.ui.common.ClickRow
import com.mirac.namazvakti.ui.common.SectionHeader
import com.mirac.namazvakti.ui.common.StepperRow
import com.mirac.namazvakti.ui.common.SwitchRow
import com.mirac.namazvakti.ui.common.prayerLabel
import com.mirac.namazvakti.ui.common.timeLabel

/** Index of the adjustments header in the list, for the home screen's accuracy shortcut. */
const val ADJUSTMENTS_ITEM_INDEX = 6

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    settings: Settings,
    scrollToAdjustments: Boolean,
    onBack: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenReliability: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (scrollToAdjustments) ADJUSTMENTS_ITEM_INDEX else 0)
    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), state = listState) {
            locationSection(settings, onOpenLocation) // items 0..1
            calculationSection(vm, settings) // items 2..5
            adjustmentsSection(vm, settings) // header is item 6
            remindersSection(vm, settings, context)
            item {
                SectionHeader(stringResource(R.string.section_status_bar))
                SwitchRow(
                    stringResource(R.string.countdown_setting),
                    settings.countdownEnabled,
                    stringResource(R.string.countdown_setting_desc),
                ) { on -> vm.update { it.copy(countdownEnabled = on, countdownHiddenUntil = 0L) } }
            }
            item {
                SectionHeader(stringResource(R.string.section_reliability))
                ClickRow(stringResource(R.string.reliability_title), stringResource(R.string.reliability_desc), onOpenReliability)
            }
            appearanceSection(vm, settings, context)
            item {
                SectionHeader(stringResource(R.string.section_about))
                Text(
                    stringResource(R.string.about_text),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun LazyListScope.locationSection(settings: Settings, onOpenLocation: () -> Unit) {
    item { SectionHeader(stringResource(R.string.section_location)) }
    item {
        val loc = settings.location
        val mode = when (loc?.mode) {
            LocationMode.AUTO -> stringResource(R.string.location_mode_auto)
            LocationMode.MANUAL -> stringResource(R.string.location_mode_manual)
            null -> ""
        }
        ClickRow(stringResource(R.string.location_change), listOfNotNull(loc?.label, mode).joinToString(" · "), onOpenLocation)
    }
}

private fun LazyListScope.calculationSection(vm: SettingsViewModel, settings: Settings) {
    item { SectionHeader(stringResource(R.string.section_calculation)) }
    item {
        ChoiceRow(
            stringResource(R.string.calc_method),
            listOf(
                CalcMethod.DIYANET to stringResource(R.string.method_diyanet),
                CalcMethod.MWL to stringResource(R.string.method_mwl),
                CalcMethod.ISNA to stringResource(R.string.method_isna),
                CalcMethod.UMM_AL_QURA to stringResource(R.string.method_umm_al_qura),
                CalcMethod.EGYPT to stringResource(R.string.method_egypt),
                CalcMethod.KARACHI to stringResource(R.string.method_karachi),
            ),
            settings.calculation.method,
        ) { m -> vm.updateCalc { it.copy(method = m) } }
    }
    item {
        ChoiceRow(
            stringResource(R.string.calc_asr),
            listOf(
                AsrSchool.STANDARD to stringResource(R.string.asr_shafi),
                AsrSchool.HANAFI to stringResource(R.string.asr_hanafi),
            ),
            settings.calculation.asrSchool,
        ) { a -> vm.updateCalc { it.copy(asrSchool = a) } }
    }
    item {
        ChoiceRow(
            stringResource(R.string.calc_high_lat),
            listOf(
                HighLatitude.AUTO to stringResource(R.string.high_lat_auto),
                HighLatitude.MIDDLE_OF_NIGHT to stringResource(R.string.high_lat_middle),
                HighLatitude.SEVENTH_OF_NIGHT to stringResource(R.string.high_lat_seventh),
            ),
            settings.calculation.highLatitude,
        ) { h -> vm.updateCalc { it.copy(highLatitude = h) } }
    }
}

private fun LazyListScope.adjustmentsSection(vm: SettingsViewModel, settings: Settings) {
    item {
        Column {
            SectionHeader(stringResource(R.string.section_adjustments))
            Text(
                stringResource(R.string.adjustments_desc),
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Prayer.entries.forEach { p ->
        item {
            val unit = stringResource(R.string.unit_min_short)
            StepperRow(
                stringResource(p.timeLabel()),
                settings.calculation.adjustment(p),
                CalculationConfig.MIN_ADJUST..CalculationConfig.MAX_ADJUST,
                format = { v -> (if (v > 0) "+$v" else "$v") + " " + unit },
            ) { v -> vm.setAdjustment(p, v) }
        }
    }
}

private fun LazyListScope.remindersSection(vm: SettingsViewModel, settings: Settings, context: Context) {
    item {
        SectionHeader(stringResource(R.string.section_reminders))
        val unit = stringResource(R.string.unit_min_short)
        StepperRow(
            stringResource(R.string.pre_default),
            settings.defaultPreMinutes,
            0..Settings.MAX_PRE_MINUTES,
            step = Settings.PRE_MINUTES_STEP,
            format = { "$it $unit" },
        ) { v -> vm.update { it.copy(defaultPreMinutes = v) } }
    }
    Prayer.reminderPrayers.forEach { p ->
        item {
            val r = settings.reminder(p)
            val unit = stringResource(R.string.unit_min_short)
            HorizontalDivider(Modifier.padding(top = 8.dp))
            Text(
                stringResource(p.prayerLabel()),
                Modifier.padding(start = 16.dp, top = 12.dp),
                style = MaterialTheme.typography.titleMedium,
            )
            SwitchRow(stringResource(R.string.pre_reminder), r.preEnabled) { on ->
                vm.updateReminder(p) { it.copy(preEnabled = on) }
            }
            if (r.preEnabled) {
                StepperRow(
                    stringResource(R.string.pre_minutes),
                    r.preMinutesOverride ?: settings.defaultPreMinutes,
                    0..Settings.MAX_PRE_MINUTES,
                    step = Settings.PRE_MINUTES_STEP,
                    format = { "$it $unit" },
                ) { v -> vm.updateReminder(p) { it.copy(preMinutesOverride = v) } }
                if (r.preMinutesOverride != null) {
                    TextButton(
                        onClick = { vm.updateReminder(p) { it.copy(preMinutesOverride = null) } },
                        modifier = Modifier.padding(start = 8.dp),
                    ) { Text(stringResource(R.string.pre_use_default)) }
                }
            }
            SwitchRow(stringResource(R.string.at_time_notification), r.atTimeEnabled) { on ->
                vm.updateReminder(p) { it.copy(atTimeEnabled = on) }
            }
            ClickRow(stringResource(R.string.notification_sound), stringResource(R.string.notification_sound_desc)) {
                openChannelSettings(context, NotificationChannels.adhan(p))
            }
        }
    }
}

private fun LazyListScope.appearanceSection(vm: SettingsViewModel, settings: Settings, context: Context) {
    item {
        SectionHeader(stringResource(R.string.section_appearance))
        ChoiceRow(
            stringResource(R.string.clock_format),
            listOf(true to stringResource(R.string.clock_24h), false to stringResource(R.string.clock_12h)),
            settings.use24h,
        ) { v -> vm.update { it.copy(use24h = v) } }
        ChoiceRow(
            stringResource(R.string.theme),
            listOf(
                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                ThemeMode.DARK to stringResource(R.string.theme_dark),
            ),
            settings.theme,
        ) { t -> vm.update { it.copy(theme = t) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ClickRow(stringResource(R.string.language), stringResource(R.string.language_desc)) {
                val intent = Intent(AndroidSettings.ACTION_APP_LOCALE_SETTINGS)
                    .setData(Uri.fromParts("package", context.packageName, null))
                context.startActivity(intent)
            }
        }
    }
}

fun openChannelSettings(context: Context, channelId: String) {
    val intent = Intent(AndroidSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(AndroidSettings.EXTRA_CHANNEL_ID, channelId)
    context.startActivity(intent)
}
