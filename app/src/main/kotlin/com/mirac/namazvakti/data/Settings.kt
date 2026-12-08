package com.mirac.namazvakti.data

import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.GeoPoint
import com.mirac.namazvakti.domain.Prayer

enum class LocationMode { AUTO, MANUAL }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Color palettes; the order is the order shown in settings. Names are stored, never ordinals. */
enum class ColorPalette { TEAL, OCEAN, EMERALD, NIGHT, LAVENDER, AMBER, ROSE, GRAPHITE }

/** A resolved place. Coordinates never leave the device: there is no network code path at all. */
data class SavedLocation(
    val mode: LocationMode,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    /** IANA zone id; for AUTO this is the device zone at the time of the fix. */
    val zoneId: String,
) {
    val point: GeoPoint get() = GeoPoint(latitude, longitude)
}

data class ReminderConfig(
    val preEnabled: Boolean = true,
    val atTimeEnabled: Boolean = true,
    /** Overrides [Settings.defaultPreMinutes] for this prayer when non-null. */
    val preMinutesOverride: Int? = null,
) {
    companion object {
        /** Güneş reminders are opt-in; the five prayers remind by default. */
        fun defaultFor(prayer: Prayer): ReminderConfig =
            if (prayer == Prayer.SUNRISE) ReminderConfig(preEnabled = false, atTimeEnabled = false) else ReminderConfig()
    }
}

data class Settings(
    val location: SavedLocation? = null,
    val calculation: CalculationConfig = CalculationConfig(),
    val defaultPreMinutes: Int = DEFAULT_PRE_MINUTES,
    val reminders: Map<Prayer, ReminderConfig> = emptyMap(),
    val countdownEnabled: Boolean = true,
    /** Epoch millis; "Hide today" sets it to the next İmsak. Kept < 48 h ahead by construction. */
    val countdownHiddenUntil: Long = 0L,
    val countdownStyle: CountdownStyle = CountdownStyle.LARGE,
    val use24h: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val palette: ColorPalette = ColorPalette.TEAL,
    val locationPermissionAsked: Boolean = false,
    val notificationPermissionAsked: Boolean = false,
) {
    fun reminder(prayer: Prayer): ReminderConfig = reminders[prayer] ?: ReminderConfig.defaultFor(prayer)

    /** Minutes before the time for the pre-reminder; 0 means "no pre-reminder". */
    fun preMinutes(prayer: Prayer): Int {
        val r = reminder(prayer)
        if (!r.preEnabled) return 0
        return (r.preMinutesOverride ?: defaultPreMinutes).coerceIn(0, MAX_PRE_MINUTES)
    }

    companion object {
        const val DEFAULT_PRE_MINUTES = 15
        const val MAX_PRE_MINUTES = 60
        const val PRE_MINUTES_STEP = 5
    }
}

/**
 * How the countdown notification looks. [LARGE] is our own layout with the remaining time as its
 * biggest element. [LIVE] is Android 16's Live Update (status-bar chip); the system draws it, so
 * custom layouts are not allowed there and the time is shown smaller.
 */
enum class CountdownStyle { LARGE, LIVE }
