package com.mirac.namazvakti.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.mirac.namazvakti.App
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.notify.PrayerSnapshot
import com.mirac.namazvakti.notify.TimeCellIds
import com.mirac.namazvakti.notify.countdown
import com.mirac.namazvakti.notify.fillTimes
import com.mirac.namazvakti.notify.openAppIntent
import com.mirac.namazvakti.notify.tonesFor
import com.mirac.namazvakti.ui.common.Format
import com.mirac.namazvakti.ui.common.timeLabel
import com.mirac.namazvakti.ui.theme.Tones
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.time.Instant

/**
 * Draws every placed widget. Called from PrayerScheduler.rescheduleAll(), which also arms an
 * alarm at the next prayer time while any widget exists, so the highlighted time and the
 * countdown target switch on time without periodic polling.
 */
class PrayerWidgets(private val context: Context) {
    private val manager get() = AppWidgetManager.getInstance(context)

    private fun ids(): IntArray =
        manager?.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java)) ?: IntArray(0)

    /** Returns false when no widget is placed, so there is nothing to keep fresh. */
    fun update(s: Settings, schedule: PrayerSchedule?, now: Instant): Boolean {
        val ids = ids()
        if (ids.isEmpty()) return false
        val snap = schedule?.let { PrayerSnapshot.of(it, now, s.location?.label.orEmpty()) }
        val tones = context.tonesFor(s)
        for (id in ids) {
            val small = isSmall(manager.getAppWidgetOptions(id))
            manager.updateAppWidget(id, render(s, snap, tones, small))
        }
        return true
    }

    private fun isSmall(options: Bundle?): Boolean {
        options ?: return false
        val category = options.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY)
        if (category == AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD) return true
        val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return (w in 1 until LARGE_MIN_WIDTH_DP) || (h in 1 until LARGE_MIN_HEIGHT_DP)
    }

    internal fun render(s: Settings, snap: PrayerSnapshot?, tones: Tones, small: Boolean): RemoteViews {
        val layout = if (small) R.layout.widget_small else R.layout.widget_large
        return RemoteViews(context.packageName, layout).apply {
            setInt(R.id.w_bg, "setColorFilter", tones.surface)
            setInt(R.id.w_bg, "setImageAlpha", BG_ALPHA)
            setOnClickPendingIntent(R.id.w_root, context.openAppIntent())
            setTextColor(R.id.w_label, tones.primary)
            setTextColor(R.id.w_chrono, tones.ink)
            setTextColor(R.id.w_place, tones.onSurfaceVariant)
            if (snap == null) {
                setTextViewText(R.id.w_label, context.getString(R.string.widget_no_location))
                setViewVisibility(R.id.w_chrono, View.GONE)
                return@apply
            }
            val label = context.getString(R.string.countdown_title, context.getString(snap.next.prayer.timeLabel()))
            setTextViewText(R.id.w_label, label.uppercase(Locale.getDefault()))
            setViewVisibility(R.id.w_chrono, View.VISIBLE)
            countdown(R.id.w_chrono, snap.now, snap.next.at)
            val at = Format.time(snap.next.at, snap.day.timeZone, s.use24h)
            val place = snap.place.uppercase(Locale.getDefault())
            if (small) {
                setTextViewText(R.id.w_place, listOf(at, place).filter { it.isNotBlank() }.joinToString(" · "))
            } else {
                setTextViewText(R.id.w_place, place)
                setTextViewText(R.id.w_at, at)
                setTextColor(R.id.w_at, tones.primary)
                fillTimes(context, TimeCellIds.WIDGET, snap, tones, s.use24h)
            }
        }
    }

    private companion object {
        const val LARGE_MIN_WIDTH_DP = 220
        const val LARGE_MIN_HEIGHT_DP = 100
        const val BG_ALPHA = 245
    }
}

/** Any widget event just runs the scheduler, which redraws widgets and re-arms their alarm. */
class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        refresh(context)

    override fun onDisabled(context: Context) = refresh(context)

    private fun refresh(context: Context) {
        val container = App.container(context)
        val pending = goAsync()
        container.scope.launch {
            try {
                container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}
