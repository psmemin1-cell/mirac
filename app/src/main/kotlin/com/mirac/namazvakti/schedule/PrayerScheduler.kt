package com.mirac.namazvakti.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mirac.namazvakti.data.LocationMode
import com.mirac.namazvakti.data.SavedLocation
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.data.SettingsRepository
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.notify.OngoingCountdown
import com.mirac.namazvakti.wear.WearSync
import com.mirac.namazvakti.widget.PrayerWidgets
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** What rescheduleAll() decided; returned for tests and logging, never persisted. */
data class SchedulePlan(val alarms: Map<Int, Instant>, val countdownMinutes: Int?)

/**
 * The only class that talks to [AlarmManager]. [rescheduleAll] is idempotent: it cancels every
 * code in [AlarmIds.allCodes] and re-arms from scratch, so calling it from every trigger (app
 * start, boot, time change, any alarm, any settings change) can never accumulate stale alarms.
 */
class PrayerScheduler(
    private val context: Context,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val countdown: OngoingCountdown,
    private val alarms: AlarmSink = PlatformAlarmSink(context),
    private val mirrors: Mirrors = Mirrors(),
) {
    private val widgets = mirrors.widgets
    private val wear = mirrors.wear
    private val mutex = Mutex()

    suspend fun rescheduleAll(): SchedulePlan = mutex.withLock {
        val s = settings.current()
        val now = clock.now()
        AlarmIds.allCodes.forEach(alarms::cancel)

        val location = s.location
        if (location == null) {
            countdown.cancel()
            widgets?.update(s, null, now)
            wear?.push(null, null, now)
            return SchedulePlan(emptyMap(), null)
        }
        val plan = plan(s, location, now)
        plan.alarms.forEach { (code, at) -> alarms.set(code, at) }
        wear?.push(location.label, scheduleFor(s, location), now)
        plan
    }

    fun scheduleFor(s: Settings, location: SavedLocation): PrayerSchedule =
        PrayerSchedule(location.point, zoneFor(location), s.calculation)

    /**
     * Computes every alarm to arm. Only side effect: the countdown notification is posted or
     * removed, since what it shows decides the next tick.
     */
    internal fun plan(s: Settings, location: SavedLocation, now: Instant): SchedulePlan {
        val schedule = scheduleFor(s, location)
        val armed = linkedMapOf<Int, Instant>()

        for (prayer in Prayer.reminderPrayers) {
            val r = s.reminder(prayer)
            if (r.atTimeEnabled) {
                armed[AlarmIds.code(prayer, AlarmIds.TYPE_AT)] = schedule.nextOccurrence(prayer, now)
            }
            val pre = s.preMinutes(prayer)
            if (pre > 0) {
                armed[AlarmIds.code(prayer, AlarmIds.TYPE_PRE)] = schedule.nextOccurrence(prayer, now, pre.minutes)
            }
        }

        // 00:01 rather than 00:00 so the local date has unambiguously rolled over.
        val tomorrow = schedule.localDate(now).plus(DatePeriod(days = 1))
        armed[AlarmIds.REFRESH_CODE] = tomorrow.atTime(LocalTime(0, 1)).toInstant(schedule.zone)

        if (widgets?.update(s, schedule, now) == true) {
            // Switch the widget's highlighted time and countdown target exactly on time.
            armed[AlarmIds.WIDGET_CODE] = schedule.next(now).at
        }

        val tick = countdown.update(s, schedule, now)
        if (tick != null) armed[AlarmIds.code(tick.prayer, AlarmIds.TYPE_TICK)] = tick.at
        return SchedulePlan(armed, tick?.minutesShown)
    }

    private fun zoneFor(location: SavedLocation): TimeZone =
        if (location.mode == LocationMode.AUTO) {
            // A GPS fix belongs to wherever the device is now; follow the device zone.
            TimeZone.currentSystemDefault()
        } else {
            runCatching { TimeZone.of(location.zoneId) }.getOrElse { TimeZone.currentSystemDefault() }
        }
}

/** Places outside the app that show the times: home-screen widgets and a paired watch. */
class Mirrors(val widgets: PrayerWidgets? = null, val wear: WearSync? = null)

/** Seam over AlarmManager so the scheduler's decisions can be asserted in unit tests. */
interface AlarmSink {
    fun set(code: Int, at: Instant)
    fun cancel(code: Int)
    fun canScheduleExact(): Boolean
}

class PlatformAlarmSink(private val context: Context) : AlarmSink {
    private val manager = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    override fun set(code: Int, at: Instant) {
        val pi = pendingIntent(code, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val millis = at.toEpochMilliseconds()
        try {
            if (canScheduleExact()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                // Without the exact-alarm grant the system may batch this by minutes; the
                // reliability screen tells the user how to fix it.
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    override fun cancel(code: Int) {
        pendingIntent(code, PendingIntent.FLAG_NO_CREATE)?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun pendingIntent(code: Int, flag: Int): PendingIntent? {
        // Extras don't take part in PendingIntent identity, so the request code alone selects it.
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_ALARM)
            .putExtra(AlarmReceiver.EXTRA_CODE, code)
        return PendingIntent.getBroadcast(context, code, intent, flag or PendingIntent.FLAG_IMMUTABLE)
    }
}
