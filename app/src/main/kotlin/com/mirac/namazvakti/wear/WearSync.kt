package com.mirac.namazvakti.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * Mirrors the times to a paired Wear OS watch (the :wear app shows them on a tile and a
 * complication). The Data Layer only syncs when the bytes change, so calling this from every
 * reschedule is cheap: in practice it sends once a day or when the place or method changes.
 */
class WearSync(private val context: Context) {

    fun push(city: String?, schedule: PrayerSchedule?, now: Instant) {
        val request = PutDataMapRequest.create(PATH).apply {
            if (city != null && schedule != null) {
                dataMap.putString(KEY_CITY, city)
                dataMap.putString(KEY_ZONE, schedule.zone.id)
                dataMap.putLongArray(KEY_TIMES, times(schedule, now))
            }
        }.asPutDataRequest().setUrgent()
        // No Play services, or no watch ever paired: nothing to do.
        runCatching { Wearable.getDataClient(context).putDataItem(request) }
    }

    companion object {
        // Shared with the watch's WatchTimes; keep both in step.
        const val PATH = "/prayer-times"
        const val KEY_CITY = "city"
        const val KEY_ZONE = "zone"
        const val KEY_TIMES = "times"
        const val DAYS = 8

        /** Six times per day from yesterday on, so the watch can always see the running period. */
        fun times(schedule: PrayerSchedule, now: Instant): LongArray {
            val yesterday = schedule.localDate(now).minus(DatePeriod(days = 1))
            return (0 until DAYS).flatMap { d ->
                val day = schedule.day(yesterday.plus(DatePeriod(days = d)))
                Prayer.entries.map { day[it].toEpochMilliseconds() }
            }.toLongArray()
        }
    }
}
