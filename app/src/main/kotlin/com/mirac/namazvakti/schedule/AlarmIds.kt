package com.mirac.namazvakti.schedule

import com.mirac.namazvakti.domain.Prayer

/**
 * Deterministic PendingIntent request codes: `prayerOrdinal * 10 + type`. Because every code is
 * derived, rescheduleAll() can cancel the complete set without remembering what it set before.
 * Only the next occurrence of each (prayer, type) is ever armed, so one code per pair suffices.
 */
object AlarmIds {
    const val TYPE_PRE = 0
    const val TYPE_AT = 1
    const val TYPE_TICK = 2
    const val TYPE_REFRESH = 9

    /** Not derived from a prayer; outside the 0..52 range used by prayer codes. */
    const val REFRESH_CODE = 99

    /** Redraws home/lock screen widgets when the next time arrives. */
    const val WIDGET_CODE = 98

    fun code(prayer: Prayer, type: Int): Int = prayer.ordinal * 10 + type

    val allCodes: List<Int> =
        Prayer.entries.flatMap { p -> listOf(TYPE_PRE, TYPE_AT, TYPE_TICK).map { code(p, it) } } + REFRESH_CODE + WIDGET_CODE
}
