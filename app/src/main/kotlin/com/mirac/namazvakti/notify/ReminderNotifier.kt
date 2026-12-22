package com.mirac.namazvakti.notify

import android.content.Context
import androidx.core.app.NotificationCompat
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.schedule.AlarmIds
import com.mirac.namazvakti.ui.common.prayerLabel
import kotlin.time.Instant

class ReminderNotifier(private val context: Context) {

    fun preReminder(prayer: Prayer, prayerAt: Instant) {
        val name = context.getString(prayer.prayerLabel())
        val builder = base(NotificationChannels.reminder(prayer), prayerAt)
            .setContentTitle(
                if (prayer == Prayer.SUNRISE) {
                    context.getString(R.string.notif_sunrise_pre_title)
                } else {
                    context.getString(R.string.notif_pre_title, name)
                },
            )
            .setContentText(
                context.getString(if (prayer == Prayer.SUNRISE) R.string.notif_sunrise_pre_text else R.string.notif_pre_text),
            )
            // Chronometer keeps the "x minutes left" honest even if the user reads it late.
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter((prayerAt.toEpochMilliseconds() - System.currentTimeMillis()).coerceAtLeast(60_000L))
        context.postSafely(notificationId(prayer, AlarmIds.TYPE_PRE), builder)
    }

    fun atTime(prayer: Prayer, at: Instant) {
        val name = context.getString(prayer.prayerLabel())
        val builder = base(NotificationChannels.adhan(prayer), at)
            .setContentTitle(
                if (prayer == Prayer.SUNRISE) {
                    context.getString(R.string.notif_sunrise_at_title)
                } else {
                    context.getString(R.string.notif_at_title, name)
                },
            )
            .setContentText(
                context.getString(if (prayer == Prayer.SUNRISE) R.string.notif_sunrise_at_text else R.string.notif_at_text),
            )
        // The pre-reminder for the same prayer is obsolete once the time has come.
        android.app.NotificationManager::class.java.let {
            context.getSystemService(it).cancel(notificationId(prayer, AlarmIds.TYPE_PRE))
        }
        context.postSafely(notificationId(prayer, AlarmIds.TYPE_AT), builder)
    }

    private fun base(channel: String, whenAt: Instant) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_crescent)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setWhen(whenAt.toEpochMilliseconds())
        .setShowWhen(true)
        .setAutoCancel(true)
        // Not local-only: the reminder is mirrored to a paired watch (Galaxy Watch, Wear OS).
        .setContentIntent(context.openAppIntent())

    private fun notificationId(prayer: Prayer, type: Int) = NOTIFICATION_BASE + AlarmIds.code(prayer, type)

    private companion object {
        const val NOTIFICATION_BASE = 1000
    }
}
