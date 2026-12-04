package com.mirac.namazvakti.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mirac.namazvakti.App
import com.mirac.namazvakti.domain.Prayer
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Receives every alarm the scheduler arms, plus the countdown's "Hide today" action. Whatever
 * fired, it ends with rescheduleAll() so the next alarm in the chain is always re-armed.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val container = App.container(context)
        val pending = goAsync()
        container.scope.launch {
            try {
                when (intent.action) {
                    ACTION_ALARM -> handleAlarm(context, intent.getIntExtra(EXTRA_CODE, -1))
                    ACTION_HIDE_TODAY -> hideToday(context)
                }
                container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    /** "Hide today" lasts until the next İmsak, i.e. the start of the next prayer day. */
    private suspend fun hideToday(context: Context) {
        val container = App.container(context)
        val s = container.settings.current()
        val location = s.location ?: return
        val until = container.scheduler.scheduleFor(s, location).nextOccurrence(Prayer.FAJR, container.clock.now())
        container.settings.update { it.copy(countdownHiddenUntil = until.toEpochMilliseconds()) }
    }

    private suspend fun handleAlarm(context: Context, code: Int) {
        if (code < 0 || code == AlarmIds.REFRESH_CODE || code == AlarmIds.WIDGET_CODE) return
        val prayer = Prayer.entries.getOrNull(code / 10) ?: return
        val container = App.container(context)
        val settings = container.settings.current()
        val location = settings.location ?: return
        val now = container.clock.now()
        val schedule = container.scheduler.scheduleFor(settings, location)
        val type = code % 10
        val offset = if (type == AlarmIds.TYPE_PRE) settings.preMinutes(prayer).minutes else Duration.ZERO
        if (type != AlarmIds.TYPE_PRE && type != AlarmIds.TYPE_AT) return // TICK: reschedule redraws it.
        // An alarm delivered long after its time (device was off, Doze deferred it, the user
        // changed a setting meanwhile) is dropped: a "15 minutes left" note 40 minutes late misleads.
        val due = schedule.closestOccurrence(prayer, now, offset)
        if (now - due > LATE_TOLERANCE || due - now > EARLY_TOLERANCE) return
        when (type) {
            AlarmIds.TYPE_PRE -> container.notifier.preReminder(prayer, due + offset)
            else -> container.notifier.atTime(prayer, due)
        }
    }

    companion object {
        const val ACTION_ALARM = "com.mirac.namazvakti.action.ALARM"
        const val ACTION_HIDE_TODAY = "com.mirac.namazvakti.action.HIDE_TODAY"
        const val EXTRA_CODE = "code"
        private val LATE_TOLERANCE = 15.minutes
        private val EARLY_TOLERANCE = 2.minutes
    }
}
