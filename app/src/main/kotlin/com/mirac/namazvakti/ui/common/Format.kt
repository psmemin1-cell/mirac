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

    /** "47 dakika" below one hour, "3 sa 12 dk" above. */
    fun remaining(context: Context, minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h == 0) {
            context.resources.getQuantityString(R.plurals.remaining_minutes, m, m)
        } else {
            context.getString(R.string.remaining_hours_minutes, h, m)
        }
    }

    fun hijri(context: Context, date: HijriDate): String {
        val months = context.resources.getStringArray(R.array.hijri_months)
        return context.getString(R.string.hijri_format, date.day, months[date.month - 1], date.year)
    }
}
