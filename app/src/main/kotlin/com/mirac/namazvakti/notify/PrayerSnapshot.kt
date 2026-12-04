package com.mirac.namazvakti.notify

import android.content.Context
import android.content.res.Configuration
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.data.ThemeMode
import com.mirac.namazvakti.domain.NextPrayer
import com.mirac.namazvakti.domain.PrayerDay
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.ui.theme.Palettes
import com.mirac.namazvakti.ui.theme.Tones
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Everything the notification and the widget draw, computed once per reschedule. */
data class PrayerSnapshot(
    val now: Instant,
    val next: NextPrayer,
    val previous: NextPrayer,
    /** The day [next] belongs to: after Yatsı this is tomorrow, so İmsak is in the list. */
    val day: PrayerDay,
    val place: String,
) {
    /** 0..1 share of the current period already elapsed. */
    val progress: Float
        get() {
            val total = (next.at - previous.at).inWholeSeconds.coerceAtLeast(1)
            return ((now - previous.at).inWholeSeconds.toFloat() / total).coerceIn(0f, 1f)
        }

    companion object {
        fun of(schedule: PrayerSchedule, now: Instant, place: String): PrayerSnapshot {
            val next = schedule.next(now)
            return PrayerSnapshot(
                now = now,
                next = next,
                previous = schedule.previous(now),
                day = schedule.day(next.at.toLocalDateTime(schedule.zone).date),
                place = place.substringBefore(',').trim(),
            )
        }
    }
}

/** Palette tones matching what the user sees: app theme setting, else the system night mode. */
internal fun Context.tonesFor(s: Settings, systemDark: Boolean = isSystemDark()): Tones {
    val dark = when (s.theme) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    return Palettes.tones(s.palette, dark)
}

internal fun Context.isSystemDark(): Boolean =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
