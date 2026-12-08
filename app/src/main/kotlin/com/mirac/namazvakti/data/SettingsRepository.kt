package com.mirac.namazvakti.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mirac.namazvakti.domain.AsrSchool
import com.mirac.namazvakti.domain.CalcMethod
import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.HighLatitude
import com.mirac.namazvakti.domain.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Single source of truth for user choices. Every write goes through [update]; the app-wide
 * collector in [com.mirac.namazvakti.App] reschedules alarms on each emitted change, so no
 * screen has to remember to do it.
 */
class SettingsRepository(private val store: DataStore<Preferences>) {

    val settings: Flow<Settings> = store.data.map(::decode).distinctUntilChanged()

    suspend fun current(): Settings = settings.first()

    suspend fun update(transform: (Settings) -> Settings) {
        store.edit { prefs ->
            val next = transform(decode(prefs))
            encode(next, prefs)
        }
    }

    private fun decode(p: Preferences): Settings {
        val location = run {
            val lat = p[K.LAT] ?: return@run null
            val lon = p[K.LON] ?: return@run null
            SavedLocation(
                mode = enumOr(p[K.LOC_MODE], LocationMode.MANUAL),
                label = p[K.LOC_LABEL].orEmpty(),
                latitude = lat,
                longitude = lon,
                zoneId = p[K.ZONE] ?: java.util.TimeZone.getDefault().id,
            )
        }
        val adjustments = Prayer.entries.associateWith { p[K.adjust(it)] ?: 0 }.filterValues { it != 0 }
        val reminders = Prayer.reminderPrayers.associateWith {
            ReminderConfig(
                preEnabled = p[K.preOn(it)] ?: ReminderConfig.defaultFor(it).preEnabled,
                atTimeEnabled = p[K.atOn(it)] ?: ReminderConfig.defaultFor(it).atTimeEnabled,
                preMinutesOverride = p[K.preMin(it)]?.takeIf { v -> v >= 0 },
            )
        }
        return Settings(
            location = location,
            calculation = CalculationConfig(
                method = enumOr(p[K.METHOD], CalcMethod.DIYANET),
                asrSchool = enumOr(p[K.ASR], AsrSchool.STANDARD),
                highLatitude = enumOr(p[K.HIGH_LAT], HighLatitude.AUTO),
                adjustments = adjustments,
            ),
            defaultPreMinutes = p[K.DEFAULT_PRE] ?: Settings.DEFAULT_PRE_MINUTES,
            reminders = reminders,
            countdownEnabled = p[K.COUNTDOWN] ?: true,
            countdownHiddenUntil = p[K.HIDDEN_UNTIL] ?: 0L,
            countdownStyle = enumOr(p[K.COUNTDOWN_STYLE], CountdownStyle.LARGE),
            use24h = p[K.USE_24H] ?: true,
            theme = enumOr(p[K.THEME], ThemeMode.SYSTEM),
            palette = enumOr(p[K.PALETTE], ColorPalette.TEAL),
            locationPermissionAsked = p[K.PERM_ASKED] ?: false,
            notificationPermissionAsked = p[K.NOTIF_ASKED] ?: false,
        )
    }

    private fun encode(s: Settings, p: MutablePreferences) {
        val loc = s.location
        if (loc == null) {
            listOf(K.LAT, K.LON).forEach { p.remove(it) }
            listOf(K.LOC_MODE, K.LOC_LABEL, K.ZONE).forEach { p.remove(it) }
        } else {
            p[K.LAT] = loc.latitude
            p[K.LON] = loc.longitude
            p[K.LOC_MODE] = loc.mode.name
            p[K.LOC_LABEL] = loc.label
            p[K.ZONE] = loc.zoneId
        }
        p[K.METHOD] = s.calculation.method.name
        p[K.ASR] = s.calculation.asrSchool.name
        p[K.HIGH_LAT] = s.calculation.highLatitude.name
        Prayer.entries.forEach { p[K.adjust(it)] = s.calculation.adjustment(it) }
        p[K.DEFAULT_PRE] = s.defaultPreMinutes.coerceIn(0, Settings.MAX_PRE_MINUTES)
        Prayer.reminderPrayers.forEach {
            val r = s.reminder(it)
            p[K.preOn(it)] = r.preEnabled
            p[K.atOn(it)] = r.atTimeEnabled
            p[K.preMin(it)] = r.preMinutesOverride?.coerceIn(0, Settings.MAX_PRE_MINUTES) ?: -1
        }
        p[K.COUNTDOWN] = s.countdownEnabled
        p[K.HIDDEN_UNTIL] = s.countdownHiddenUntil
        p[K.COUNTDOWN_STYLE] = s.countdownStyle.name
        p[K.USE_24H] = s.use24h
        p[K.THEME] = s.theme.name
        p[K.PALETTE] = s.palette.name
        p[K.PERM_ASKED] = s.locationPermissionAsked
        p[K.NOTIF_ASKED] = s.notificationPermissionAsked
    }

    private inline fun <reified E : Enum<E>> enumOr(raw: String?, default: E): E =
        raw?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    private object K {
        val LAT = doublePreferencesKey("loc_lat")
        val LON = doublePreferencesKey("loc_lon")
        val LOC_MODE = stringPreferencesKey("loc_mode")
        val LOC_LABEL = stringPreferencesKey("loc_label")
        val ZONE = stringPreferencesKey("loc_zone")
        val METHOD = stringPreferencesKey("calc_method")
        val ASR = stringPreferencesKey("calc_asr")
        val HIGH_LAT = stringPreferencesKey("calc_high_lat")
        val DEFAULT_PRE = intPreferencesKey("pre_default_min")
        val COUNTDOWN = booleanPreferencesKey("countdown_enabled")
        val HIDDEN_UNTIL = longPreferencesKey("countdown_hidden_until")
        val COUNTDOWN_STYLE = stringPreferencesKey("countdown_style")
        val USE_24H = booleanPreferencesKey("use_24h")
        val THEME = stringPreferencesKey("theme")
        val PALETTE = stringPreferencesKey("palette")
        val PERM_ASKED = booleanPreferencesKey("loc_perm_asked")
        val NOTIF_ASKED = booleanPreferencesKey("notif_perm_asked")
        fun adjust(p: Prayer) = intPreferencesKey("adjust_${p.key}")
        fun preOn(p: Prayer) = booleanPreferencesKey("pre_on_${p.key}")
        fun atOn(p: Prayer) = booleanPreferencesKey("at_on_${p.key}")
        fun preMin(p: Prayer) = intPreferencesKey("pre_min_${p.key}")
    }
}
