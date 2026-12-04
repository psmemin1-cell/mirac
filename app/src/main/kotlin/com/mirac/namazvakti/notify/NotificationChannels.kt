package com.mirac.namazvakti.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.ui.common.prayerLabel

/**
 * One channel per prayer and kind, so sound/vibration/DND are managed per prayer in system
 * settings and the app needs no sound picker. Channel ids are permanent: deleting and
 * re-creating a channel wipes the user's choices. To change a channel's behaviour, add a new
 * id with a `_v2` suffix instead of editing these.
 */
object NotificationChannels {
    /** v2: default importance and public on the lock screen (v1 was low importance). */
    const val COUNTDOWN = "ongoing_countdown_v2"
    private const val COUNTDOWN_V1 = "ongoing_countdown"

    fun reminder(prayer: Prayer) = "reminder_${prayer.key}"
    fun adhan(prayer: Prayer) = "adhan_${prayer.key}"

    val allIds: List<String> =
        Prayer.reminderPrayers.flatMap { listOf(reminder(it), adhan(it)) } + COUNTDOWN

    /** Safe to call on every start: createNotificationChannel only updates name/description. */
    fun ensure(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channels = buildList {
            for (p in Prayer.reminderPrayers) {
                val name = context.getString(p.prayerLabel())
                add(
                    NotificationChannel(
                        reminder(p),
                        context.getString(R.string.channel_reminder, name),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        group = GROUP_REMINDER
                        description = context.getString(R.string.channel_reminder_desc, name)
                    },
                )
                add(
                    NotificationChannel(
                        adhan(p),
                        context.getString(R.string.channel_adhan, name),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        group = GROUP_ADHAN
                        description = context.getString(R.string.channel_adhan_desc, name)
                    },
                )
            }
            add(
                NotificationChannel(
                    COUNTDOWN,
                    context.getString(R.string.channel_countdown),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.channel_countdown_desc)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                },
            )
        }
        nm.createNotificationChannelGroups(
            listOf(
                android.app.NotificationChannelGroup(GROUP_REMINDER, context.getString(R.string.group_reminder)),
                android.app.NotificationChannelGroup(GROUP_ADHAN, context.getString(R.string.group_adhan)),
            ),
        )
        nm.createNotificationChannels(channels)
        nm.deleteNotificationChannel(COUNTDOWN_V1)
    }

    /** Channels the user switched off in system settings. */
    fun blocked(context: Context): List<String> {
        val nm = context.getSystemService(NotificationManager::class.java)
        return allIds.filter { nm.getNotificationChannel(it)?.importance == NotificationManager.IMPORTANCE_NONE }
    }

    private const val GROUP_REMINDER = "group_reminder"
    private const val GROUP_ADHAN = "group_adhan"
}
