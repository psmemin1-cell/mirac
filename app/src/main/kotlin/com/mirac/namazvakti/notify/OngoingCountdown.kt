package com.mirac.namazvakti.notify

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.CountdownStyle
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.NextPrayer
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.schedule.AlarmReceiver
import com.mirac.namazvakti.ui.common.Format
import com.mirac.namazvakti.ui.common.timeLabel
import com.mirac.namazvakti.ui.theme.Palettes
import com.mirac.namazvakti.ui.theme.Tones
import java.util.Locale
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** When the countdown wants to be woken next, and the number it is currently showing. */
data class CountdownTick(val prayer: Prayer, val at: Instant, val minutesShown: Int?)

/**
 * The persistent "time to next prayer" notification, public on the lock screen. Deliberately not
 * a foreground service (Android 14+ requires an FGS type and none fits a countdown).
 *
 * By default a custom layout whose largest element is the remaining time (also on the lock
 * screen), with the target time, a hairline of progress through the current period and the
 * day's times when expanded. On Android 16+ the user may choose a Live Update instead (promoted
 * ongoing notification, status-bar chip); custom layouts disqualify promotion, so it is plain.
 *
 * While more than [DIGIT_WINDOW_MIN] minutes remain it simply names the next prayer and its time;
 * only in the last [DIGIT_WINDOW_MIN] minutes does it count down, like the status-bar icon.
 * Remaining time is drawn by a system chronometer, so it ticks by itself. Only the small
 * status-bar icon needs help: in that window we draw the number into the icon and ask for a
 * wake-up at the next minute boundary (a chained exact alarm, not a timer). A chronometer never
 * outlives its target: if the system withholds the wake-up, the notification times out rather
 * than counting upward past the prayer.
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
        val snap = PrayerSnapshot.of(schedule, now, s.location?.label.orEmpty())
        val minutes = snap.next.minutesLeft(now)
        val digit = minutes.takeIf { it in 1..DIGIT_WINDOW_MIN }
        if (context.canPostNotifications()) {
            context.postSafely(NOTIFICATION_ID, build(s, snap, digit))
        }
        // Without permission nothing is drawn, but the chain stays armed so it resumes when granted.
        return nextWake(snap.next, now, digit)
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

    private fun build(s: Settings, snap: PrayerSnapshot, digit: Int?): NotificationCompat.Builder {
        val tones = Palettes.tones(s.palette, context.isSystemDark())
        val near = digit != null
        val name = context.getString(snap.next.prayer.timeLabel())
        val title = context.getString(if (near) R.string.countdown_title else R.string.countdown_label, name)
        val time = Format.time(snap.next.at, snap.day.timeZone, s.use24h)
        val sub = if (near) listOf(time, snap.place).filter { it.isNotBlank() }.joinToString(" · ") else snap.place
        val hide = PendingIntent.getBroadcast(
            context,
            HIDE_REQUEST,
            Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_HIDE_TODAY),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = NotificationCompat.Builder(context, NotificationChannels.COUNTDOWN)
            .setContentTitle(title)
            .setContentText(if (near) sub else listOf(time, snap.place).filter { it.isNotBlank() }.joinToString(" · "))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setWhen(snap.next.at.toEpochMilliseconds())
            .setColor(tones.primary)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(context.openAppIntent())
            .addAction(0, context.getString(R.string.countdown_hide_today), hide)
        if (digit != null) builder.setSmallIcon(icons.icon(digit)) else builder.setSmallIcon(R.drawable.ic_stat_crescent)
        if (near) {
            // Safety net: should the next wake-up be withheld (battery savers, force-stop), drop the
            // notification shortly after the prayer instead of letting the chronometer run past 0.
            builder.setTimeoutAfter((snap.next.at - snap.now).inWholeMilliseconds + TIMEOUT_GRACE_MS)
        }

        if (s.countdownStyle == CountdownStyle.LIVE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            // Live Update: the system draws it and shows the chronometer as a status-bar chip.
            // No ProgressStyle: its full-width bar outweighed the remaining time on the lock screen.
            builder
                .setShowWhen(near)
                .setUsesChronometer(near)
                .setChronometerCountDown(near)
                .setRequestPromotedOngoing(true)
        } else {
            // Our own big chronometer replaces the small one the header would otherwise repeat.
            builder
                .setShowWhen(false)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsed(snap, tones, near, title, time, sub))
                .setCustomBigContentView(expanded(s, snap, tones, near, title, time))
        }
        return builder
    }

    /** The large element: a running countdown when [near], otherwise the prayer's clock time. */
    private fun RemoteViews.lead(snap: PrayerSnapshot, tones: Tones, near: Boolean, time: String) {
        if (near) {
            countdown(R.id.n_chrono, snap.now, snap.next.at)
            setTextColor(R.id.n_chrono, tones.primary)
        } else {
            setChronometer(R.id.n_chrono, 0L, null, false)
            setTextViewText(R.id.n_time, time)
            setTextColor(R.id.n_time, tones.primary)
        }
        setViewVisibility(R.id.n_chrono, if (near) View.VISIBLE else View.GONE)
        setViewVisibility(R.id.n_time, if (near) View.GONE else View.VISIBLE)
    }

    private fun collapsed(snap: PrayerSnapshot, tones: Tones, near: Boolean, title: String, time: String, sub: String) =
        RemoteViews(context.packageName, R.layout.notif_countdown).apply {
            lead(snap, tones, near, time)
            setInt(R.id.n_rule, "setColorFilter", tones.primary)
            setTextViewText(R.id.n_label, title)
            setTextViewText(R.id.n_sub, sub)
            setViewVisibility(R.id.n_sub, if (sub.isBlank()) View.GONE else View.VISIBLE)
        }

    private fun expanded(s: Settings, snap: PrayerSnapshot, tones: Tones, near: Boolean, title: String, time: String) =
        RemoteViews(context.packageName, R.layout.notif_countdown_big).apply {
            lead(snap, tones, near, time)
            setTextViewText(R.id.n_label, title.uppercase(Locale.getDefault()))
            setTextColor(R.id.n_label, tones.primary)
            // The big text already shows the time when not counting down; don't repeat it.
            setTextViewText(R.id.n_target, time)
            setViewVisibility(R.id.n_target, if (near) View.VISIBLE else View.GONE)
            setTextViewText(R.id.n_sub, snap.place)
            setViewVisibility(R.id.n_sub, if (snap.place.isBlank()) View.GONE else View.VISIBLE)
            setProgressBar(R.id.n_progress, PROGRESS_MAX, (snap.progress * PROGRESS_MAX).toInt(), false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorStateList(R.id.n_progress, "setProgressTintList", ColorStateList.valueOf(tones.primary))
            }
            fillTimes(context, TimeCellIds.NOTIFICATION, snap, tones, s.use24h)
        }

    companion object {
        const val NOTIFICATION_ID = 1
        const val DIGIT_WINDOW_MIN = 59
        private const val MINUTE_MS = 60_000L
        private const val HIDE_REQUEST = 200
        private const val PROGRESS_MAX = 1000
        private const val TIMEOUT_GRACE_MS = 90_000L
    }
}
