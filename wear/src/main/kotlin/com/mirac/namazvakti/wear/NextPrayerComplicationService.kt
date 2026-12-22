package com.mirac.namazvakti.wear

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingTimelineComplicationDataSourceService
import androidx.wear.watchface.complications.datasource.TimeInterval
import androidx.wear.watchface.complications.datasource.TimelineEntry
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Watch-face complication for the next prayer, behaving like the phone's status bar: the time
 * ("Öğle 12:38") until the last hour, then a countdown the watch face ticks by itself.
 */
class NextPrayerComplicationService : SuspendingTimelineComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationDataTimeline? {
        val type = request.complicationType
        if (type != ComplicationType.SHORT_TEXT && type != ComplicationType.LONG_TEXT) return null
        val t = WatchTimes.load(this)
        val now = System.currentTimeMillis()
        val first = t?.nextIndex(now) ?: -1
        if (t == null || first < 0) return ComplicationDataTimeline(NoDataComplicationData(), emptyList())

        val entries = mutableListOf<TimelineEntry>()
        val last = minOf(t.times.size - 1, first + ENTRIES)
        for (i in first..last) {
            val at = t.times[i]
            val from = if (i == first) now else t.times[i - 1]
            val countFrom = maxOf(from, at - HOUR_MS)
            if (countFrom > from) entries += TimelineEntry(interval(from, countFrom), data(type, t, i, counting = false))
            entries += TimelineEntry(interval(countFrom, at), data(type, t, i, counting = true))
        }
        // The periodic update (see the manifest) replaces this long before the entries run out.
        return ComplicationDataTimeline(entries.first().complicationData, entries)
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        val sample = getString(R.string.complication_preview)
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(plain("12:38"), plain(sample))
                .setTitle(plain(prayerName(2))).build()
            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(plain(prayerName(2) + " 12:38"), plain(sample))
                .build()
            else -> null
        }
    }

    private fun data(type: ComplicationType, t: WatchTimes, index: Int, counting: Boolean): ComplicationData {
        val name = prayerName(t.prayerOf(index))
        val clock = t.clock(t.times[index])
        val description = plain(getString(R.string.complication_description, name, clock))
        val tap = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val countdown: (String?) -> ComplicationText = { template ->
            TimeDifferenceComplicationText.Builder(
                TimeDifferenceStyle.SHORT_DUAL_UNIT,
                CountDownTimeReference(Instant.ofEpochMilli(t.times[index])),
            ).setMinimumTimeUnit(TimeUnit.MINUTES).apply { template?.let(::setText) }.build()
        }
        return if (type == ComplicationType.SHORT_TEXT) {
            ShortTextComplicationData.Builder(if (counting) countdown(null) else plain(clock), description)
                .setTitle(plain(name))
                .setTapAction(tap)
                .build()
        } else {
            val text = if (counting) countdown("$name $clock · ^1") else plain("$name $clock")
            LongTextComplicationData.Builder(text, description)
                .setTitle(plain(t.city))
                .setTapAction(tap)
                .build()
        }
    }

    private fun plain(s: String) = PlainComplicationText.Builder(s).build()

    private fun interval(from: Long, to: Long) = TimeInterval(Instant.ofEpochMilli(from), Instant.ofEpochMilli(to))

    private companion object {
        const val HOUR_MS = 60 * 60 * 1000L
        const val ENTRIES = 12
    }
}
