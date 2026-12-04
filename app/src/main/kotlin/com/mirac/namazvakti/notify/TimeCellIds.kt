package com.mirac.namazvakti.notify

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.ui.common.Format
import com.mirac.namazvakti.ui.common.timeLabel
import com.mirac.namazvakti.ui.theme.Tones
import java.util.Locale
import kotlin.time.Instant

/** View ids of one six-cell row of times; the notification and the widget each have one. */
internal class TimeCellIds(val bg: IntArray, val name: IntArray, val time: IntArray) {
    companion object {
        val NOTIFICATION = TimeCellIds(
            intArrayOf(R.id.n_cellbg0, R.id.n_cellbg1, R.id.n_cellbg2, R.id.n_cellbg3, R.id.n_cellbg4, R.id.n_cellbg5),
            intArrayOf(R.id.n_name0, R.id.n_name1, R.id.n_name2, R.id.n_name3, R.id.n_name4, R.id.n_name5),
            intArrayOf(R.id.n_time0, R.id.n_time1, R.id.n_time2, R.id.n_time3, R.id.n_time4, R.id.n_time5),
        )
        val WIDGET = TimeCellIds(
            intArrayOf(R.id.w_cellbg0, R.id.w_cellbg1, R.id.w_cellbg2, R.id.w_cellbg3, R.id.w_cellbg4, R.id.w_cellbg5),
            intArrayOf(R.id.w_name0, R.id.w_name1, R.id.w_name2, R.id.w_name3, R.id.w_name4, R.id.w_name5),
            intArrayOf(R.id.w_time0, R.id.w_time1, R.id.w_time2, R.id.w_time3, R.id.w_time4, R.id.w_time5),
        )
    }
}

/** Fills the six cells: the next time on an accent pill, passed times dimmed. */
internal fun RemoteViews.fillTimes(
    context: Context,
    ids: TimeCellIds,
    snap: PrayerSnapshot,
    tones: Tones,
    use24h: Boolean,
) {
    val zone = snap.day.timeZone
    Prayer.entries.forEachIndexed { i, p ->
        val at = snap.day[p]
        val isNext = p == snap.next.prayer
        val passed = at <= snap.now
        val color = when {
            isNext -> tones.onPrimary
            passed -> dim(tones.onSurfaceVariant)
            else -> tones.ink
        }
        setTextViewText(ids.name[i], context.getString(p.timeLabel()).uppercase(Locale.getDefault()))
        setTextViewText(ids.time[i], Format.time(at, zone, use24h))
        setTextColor(ids.name[i], color)
        setTextColor(ids.time[i], color)
        setViewVisibility(ids.bg[i], if (isNext) View.VISIBLE else View.GONE)
        if (isNext) setInt(ids.bg[i], "setColorFilter", tones.primary)
    }
}

/** A countdown chronometer that reaches 0:00 exactly at [target]. */
internal fun RemoteViews.countdown(id: Int, now: Instant, target: Instant) {
    val base = SystemClock.elapsedRealtime() + (target - now).inWholeMilliseconds
    setChronometer(id, base, null, true)
    setChronometerCountDown(id, true)
}

internal fun dim(color: Int): Int = (color and 0x00FFFFFF) or (0x99 shl 24)
