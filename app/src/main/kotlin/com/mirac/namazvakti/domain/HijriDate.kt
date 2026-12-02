package com.mirac.namazvakti.domain

import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** Umm al-Qura based Hijri date. Diyanet's calendar may differ by one day around month starts. */
data class HijriDate(val day: Int, val month: Int, val year: Int) {
    companion object {
        fun from(date: kotlinx.datetime.LocalDate): HijriDate {
            val h = HijrahDate.from(java.time.LocalDate.of(date.year, date.month.ordinal + 1, date.day))
            return HijriDate(
                day = h.get(ChronoField.DAY_OF_MONTH),
                month = h.get(ChronoField.MONTH_OF_YEAR),
                year = h.get(ChronoField.YEAR),
            )
        }
    }
}
