package com.mirac.namazvakti.wear

import android.content.Context
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * What the phone pushed: six times per day (İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı) for a run
 * of consecutive local days starting yesterday. The watch never calculates, it only displays.
 */
class WatchTimes(val city: String, val zone: ZoneId, val times: LongArray) {

    /** Index into [times] of the first time strictly after [now], or -1 when the data ran out. */
    fun nextIndex(now: Long): Int = times.indexOfFirst { it > now }

    fun prayerOf(index: Int): Int = index % PER_DAY

    /** The six times of the day [index] belongs to. */
    fun dayOf(index: Int): LongArray {
        val start = index - index % PER_DAY
        return times.copyOfRange(start, start + PER_DAY)
    }

    fun clock(millis: Long): String = CLOCK.format(Instant.ofEpochMilli(millis).atZone(zone))

    companion object {
        const val PER_DAY = 6

        // Shared with the phone's WearSync; keep both in step.
        const val PATH = "/prayer-times"
        const val KEY_CITY = "city"
        const val KEY_ZONE = "zone"
        const val KEY_TIMES = "times"

        private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")
        private const val PREFS = "times"

        fun load(context: Context): WatchTimes? {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = p.getString(KEY_TIMES, null)?.takeIf { it.isNotBlank() } ?: return null
            val zone = runCatching { ZoneId.of(p.getString(KEY_ZONE, null)) }.getOrElse { ZoneId.systemDefault() }
            val times = raw.split(',').mapNotNull { it.toLongOrNull() }.toLongArray()
            if (times.isEmpty() || times.size % PER_DAY != 0) return null
            return WatchTimes(p.getString(KEY_CITY, null).orEmpty(), zone, times)
        }

        /** Stores what arrived; an empty [times] means the phone has no location any more. */
        fun save(context: Context, city: String?, zone: String?, times: LongArray?) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_CITY, city)
                .putString(KEY_ZONE, zone)
                .putString(KEY_TIMES, times?.joinToString(","))
                .apply()
        }
    }
}

/** Names in [WatchTimes] order. */
fun Context.prayerName(prayer: Int): String = resources.getStringArray(R.array.prayer_names)[prayer]
