package com.mirac.namazvakti.notify

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.NextPrayer
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.schedule.AlarmReceiver
import com.mirac.namazvakti.ui.common.timeLabel
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** When the countdown wants to be woken next, and the number it is currently showing. */
data class CountdownTick(val prayer: Prayer, val at: Instant, val minutesShown: Int?)

/**
 * The persistent "time to next prayer" notification. Deliberately not a foreground service
 * (Android 14+ requires an FGS type and none fits a countdown).
 *
 * The shade text is a system-drawn chronometer, so it ticks by itself. Only the small status-bar
 * icon needs our help: inside the last [DIGIT_WINDOW_MIN] minutes we draw the number into the
 * icon and ask for a wake-up at the next minute boundary (a chained exact alarm, not a timer).
 * Outside that window the icon is static and the only alarm is the one that starts the chain.
 */
class OngoingCountdown(
    private val context: Context,
    private val icons: CountdownIconFactory,
) {
    /** Posts or removes the notification; returns the next wake-up the scheduler must arm. */
    fun update(s: Settings, schedule: PrayerSchedule, now: Instant): CountdownTick? {
        if (!s.countdownEnabled) {
            cancel()
            return null
        }
        if (now.toEpochMilliseconds() < s.countdownHiddenUntil) {
            cancel()
            // Wake up when "Hide today" expires so the countdown returns without user action.
            return CountdownTick(Prayer.FAJR, Instant.fromEpochMilliseconds(s.countdownHiddenUntil), null)
        }
        val next = schedule.next(now)
        val minutes = next.minutesLeft(now)
        val digit = minutes.takeIf { it in 1..DIGIT_WINDOW_MIN }
        if (!context.canPostNotifications()) {
            // Nothing to draw, but keep the chain armed so it resumes when permission is granted.
            return nextWake(next, now, digit)
        }
        context.postSafely(NOTIFICATION_ID, build(next, digit))
        return nextWake(next, now, digit)
    }

    fun cancel() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun nextWake(next: NextPrayer, now: Instant, digit: Int?): CountdownTick {
        val at = if (digit != null) {
            val ms = now.toEpochMilliseconds()
            Instant.fromEpochMilliseconds(ms - ms % MINUTE_MS + MINUTE_MS)
        } else {
            next.at - DIGIT_WINDOW_MIN.minutes
        }
        // Never later than the prayer itself: at that moment the countdown switches target.
        return CountdownTick(next.prayer, minOf(at, next.at), digit)
    }

    private fun build(next: NextPrayer, digit: Int?): NotificationCompat.Builder {
        val name = context.getString(next.prayer.timeLabel())
        val hide = PendingIntent.getBroadcast(
            context,
            HIDE_REQUEST,
            Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_HIDE_TODAY),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, NotificationChannels.COUNTDOWN)
            .setContentTitle(context.getString(R.string.countdown_title, name))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setLocalOnly(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(next.at.toEpochMilliseconds())
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(context.openAppIntent())
            .addAction(0, context.getString(R.string.countdown_hide_today), hide)
        if (digit != null) builder.setSmallIcon(icons.icon(digit)) else builder.setSmallIcon(R.drawable.ic_stat_crescent)
        return builder
    }

    companion object {
        const val NOTIFICATION_ID = 1
        const val DIGIT_WINDOW_MIN = 59
        private const val MINUTE_MS = 60_000L
        private const val HIDE_REQUEST = 200
    }
}
