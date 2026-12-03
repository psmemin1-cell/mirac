package com.mirac.namazvakti.ui.common

import android.content.Context
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.HijriDate
import kotlinx.datetime.TimeZone
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Instant

object Format {
    fun time(at: Instant, zone: TimeZone, use24h: Boolean, locale: Locale = Locale.getDefault()): String {
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        val zdt = java.time.Instant.ofEpochMilli(at.toEpochMilliseconds()).atZone(ZoneId.of(zone.id))
        return DateTimeFormatter.ofPattern(pattern, locale).format(zdt)
    }

    /** "3 Aralık 2026" in the device language. */
    fun gregorian(date: kotlinx.datetime.LocalDate, locale: Locale = Locale.getDefault()): String =
        DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
            .format(java.time.LocalDate.of(date.year, date.month.ordinal + 1, date.day))

    /** Countdown as HH:MM:SS, never negative. */
    fun hms(d: kotlin.time.Duration): String {
        val total = d.inWholeSeconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(Locale.ROOT, total / 3600, total / 60 % 60, total % 60)
    }

    fun hijri(context: Context, date: HijriDate): String {
        val months = context.resources.getStringArray(R.array.hijri_months)
        return context.getString(R.string.hijri_format, date.day, months[date.month - 1], date.year)
    }
}
