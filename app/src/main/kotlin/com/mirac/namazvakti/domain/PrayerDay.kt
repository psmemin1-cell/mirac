package com.mirac.namazvakti.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** The six times of one local calendar day at one place. */
data class PrayerDay(
    val date: LocalDate,
    val timeZone: TimeZone,
    val times: Map<Prayer, Instant>,
) {
    operator fun get(prayer: Prayer): Instant = times.getValue(prayer)
}
