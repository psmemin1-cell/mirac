package com.mirac.namazvakti.schedule

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mirac.namazvakti.FakeClock
import com.mirac.namazvakti.RecordingAlarms
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.CountdownStyle
import com.mirac.namazvakti.data.LocationMode
import com.mirac.namazvakti.data.SavedLocation
import com.mirac.namazvakti.data.SettingsRepository
import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.domain.TestPlaces
import com.mirac.namazvakti.notify.CountdownIconFactory
import com.mirac.namazvakti.notify.NotificationChannels
import com.mirac.namazvakti.notify.OngoingCountdown
import com.mirac.namazvakti.tempSettings
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class PrayerSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val istanbul = SavedLocation(
        LocationMode.MANUAL, "İstanbul", TestPlaces.ISTANBUL.first.latitude, TestPlaces.ISTANBUL.first.longitude,
        "Europe/Istanbul",
    )
    private val day = PrayerSchedule(TestPlaces.ISTANBUL.first, TestPlaces.ISTANBUL.second, CalculationConfig())
        .day(LocalDate(2026, 1, 15))
    private lateinit var settings: SettingsRepository
    private lateinit var clock: FakeClock
    private lateinit var alarms: RecordingAlarms
    private lateinit var scheduler: PrayerScheduler
    private val nm get() = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() = runBlocking {
        NotificationChannels.ensure(context)
        shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        settings = tempSettings()
        settings.update { it.copy(location = istanbul) }
        clock = FakeClock(day[Prayer.DHUHR] - 3.hours)
        alarms = RecordingAlarms()
        val countdown = OngoingCountdown(context, CountdownIconFactory(context.resources.displayMetrics.density))
        scheduler = PrayerScheduler(context, settings, clock, countdown, alarms)
    }

    private fun reschedule() = runBlocking { scheduler.rescheduleAll() }

    @Test
    fun `arms pre and at alarms for every prayer with deterministic codes`() {
        reschedule()
        for (p in Prayer.reminderPrayers - Prayer.SUNRISE) {
            assertTrue(AlarmIds.code(p, AlarmIds.TYPE_AT) in alarms.armed)
            assertTrue(AlarmIds.code(p, AlarmIds.TYPE_PRE) in alarms.armed)
        }
        assertFalse(AlarmIds.code(Prayer.SUNRISE, AlarmIds.TYPE_AT) in alarms.armed)
        assertEquals(day[Prayer.DHUHR], alarms.armed[AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_AT)])
        assertEquals(day[Prayer.DHUHR] - 15.minutes, alarms.armed[AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_PRE)])
        // Fajr already passed today -> tomorrow's, still inside the 48 h horizon.
        val fajr = alarms.armed.getValue(AlarmIds.code(Prayer.FAJR, AlarmIds.TYPE_AT))
        assertTrue(fajr > clock.now() && fajr - clock.now() < 48.hours)
        assertTrue(alarms.armed.values.all { it > clock.now() })
        assertTrue(AlarmIds.REFRESH_CODE in alarms.armed)
    }

    @Test
    fun `sunrise reminder is opt in`() = runBlocking {
        reschedule()
        assertFalse(AlarmIds.code(Prayer.SUNRISE, AlarmIds.TYPE_PRE) in alarms.armed)
        settings.update { s ->
            s.copy(reminders = s.reminders + (Prayer.SUNRISE to s.reminder(Prayer.SUNRISE).copy(preEnabled = true, atTimeEnabled = true)))
        }
        reschedule()
        val sunrise = PrayerSchedule(istanbul.point, TestPlaces.ISTANBUL.second, CalculationConfig())
            .nextOccurrence(Prayer.SUNRISE, clock.now())
        assertEquals(sunrise, alarms.armed[AlarmIds.code(Prayer.SUNRISE, AlarmIds.TYPE_AT)])
        assertEquals(sunrise - 15.minutes, alarms.armed[AlarmIds.code(Prayer.SUNRISE, AlarmIds.TYPE_PRE)])
    }

    @Test
    fun `rescheduleAll is idempotent`() {
        reschedule()
        val first = alarms.armed.toMap()
        reschedule()
        reschedule()
        assertEquals(first, alarms.armed.toMap())
    }

    @Test
    fun `zero pre minutes arms no pre reminder, toggles are independent`() = runBlocking {
        settings.update { s ->
            s.copy(
                reminders = s.reminders +
                    (Prayer.FAJR to s.reminder(Prayer.FAJR).copy(preMinutesOverride = 30, atTimeEnabled = false)) +
                    (Prayer.DHUHR to s.reminder(Prayer.DHUHR).copy(preMinutesOverride = 0)),
            )
        }
        reschedule()
        assertFalse(AlarmIds.code(Prayer.FAJR, AlarmIds.TYPE_AT) in alarms.armed)
        val fajrPre = alarms.armed.getValue(AlarmIds.code(Prayer.FAJR, AlarmIds.TYPE_PRE))
        val nextFajr = PrayerSchedule(istanbul.point, TestPlaces.ISTANBUL.second, CalculationConfig())
            .nextOccurrence(Prayer.FAJR, clock.now())
        assertEquals(nextFajr - 30.minutes, fajrPre)
        assertFalse(AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_PRE) in alarms.armed)
        assertTrue(AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_AT) in alarms.armed)
    }

    @Test
    fun `adjustment reaches the alarms`() = runBlocking {
        settings.update { it.copy(calculation = it.calculation.copy(adjustments = mapOf(Prayer.DHUHR to 2))) }
        reschedule()
        assertEquals(day[Prayer.DHUHR] + 2.minutes, alarms.armed[AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_AT)])
    }

    @Test
    fun `59 minutes before shows digit and chains to the next minute`() {
        clock.current = day[Prayer.DHUHR] - 59.minutes
        val plan = reschedule()
        assertEquals(59, plan.countdownMinutes)
        val tick = alarms.armed.getValue(AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_TICK))
        assertEquals(clock.now() + 1.minutes, tick)
        assertTrue(shadowOf(nm).allNotifications.isNotEmpty())
    }

    @Test
    fun `61 minutes before shows no digit and arms only the chain start`() {
        clock.current = day[Prayer.DHUHR] - 61.minutes
        val plan = reschedule()
        assertNull(plan.countdownMinutes)
        assertEquals(
            day[Prayer.DHUHR] - 59.minutes,
            alarms.armed[AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_TICK)],
        )
    }

    @Test
    fun `tick lands on minute boundary even when fired late`() {
        clock.current = day[Prayer.DHUHR] - 30.minutes + 7.seconds
        reschedule()
        val tick = alarms.armed.getValue(AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_TICK))
        assertEquals(0L, tick.toEpochMilliseconds() % 60_000)
    }

    @Test
    fun `countdown off removes notification and its alarms`() = runBlocking {
        clock.current = day[Prayer.DHUHR] - 10.minutes
        reschedule()
        assertTrue(shadowOf(nm).allNotifications.isNotEmpty())
        settings.update { it.copy(countdownEnabled = false) }
        val plan = reschedule()
        assertNull(plan.countdownMinutes)
        assertTrue(Prayer.entries.none { AlarmIds.code(it, AlarmIds.TYPE_TICK) in alarms.armed })
        assertTrue(shadowOf(nm).allNotifications.none { it.channelId == NotificationChannels.COUNTDOWN })
    }

    @Test
    fun `countdown leads with a large chronometer and live style drops the custom views`() = runBlocking {
        clock.current = day[Prayer.DHUHR] - 10.minutes
        reschedule()
        val large = shadowOf(nm).allNotifications.single { it.channelId == NotificationChannels.COUNTDOWN }
        // Both layouts inflate (catches RemoteViews calls a view does not support).
        val parent = android.widget.FrameLayout(context)
        large.contentView.apply(context, parent)
        large.bigContentView.apply(context, parent)
        assertFalse(large.extras.getBoolean(android.app.Notification.EXTRA_SHOW_CHRONOMETER))

        settings.update { it.copy(countdownStyle = CountdownStyle.LIVE) }
        reschedule()
        val live = shadowOf(nm).allNotifications.single { it.channelId == NotificationChannels.COUNTDOWN }
        // Robolectric runs SDK 36 (Android 16): promoted, system template, no ProgressStyle.
        assertNull(live.contentView)
        assertTrue(live.extras.getBoolean(android.app.Notification.EXTRA_SHOW_CHRONOMETER))
        assertNull(live.extras.getString(android.app.Notification.EXTRA_TEMPLATE))
    }

    @Test
    fun `more than an hour ahead names the prayer time instead of counting, then counts down`() = runBlocking {
        clock.current = day[Prayer.DHUHR] - 2.hours
        val far = reschedule()
        assertNull(far.countdownMinutes)
        val n = shadowOf(nm).allNotifications.single { it.channelId == NotificationChannels.COUNTDOWN }
        val parent = android.widget.FrameLayout(context)
        val view = n.contentView.apply(context, parent)
        assertEquals(android.view.View.GONE, view.findViewById<android.view.View>(R.id.n_chrono).visibility)
        val time = view.findViewById<android.widget.TextView>(R.id.n_time)
        assertEquals(android.view.View.VISIBLE, time.visibility)
        assertTrue(time.text.isNotBlank())
        assertEquals(0L, n.timeoutAfter)
        // Woken when 59 minutes remain, the moment the countdown takes over.
        assertEquals(day[Prayer.DHUHR] - 59.minutes, alarms.armed[AlarmIds.code(Prayer.DHUHR, AlarmIds.TYPE_TICK)])

        clock.current = day[Prayer.DHUHR] - 30.minutes
        assertEquals(30, reschedule().countdownMinutes)
        val near = shadowOf(nm).allNotifications.single { it.channelId == NotificationChannels.COUNTDOWN }
        val nearView = near.contentView.apply(context, parent)
        assertEquals(android.view.View.VISIBLE, nearView.findViewById<android.view.View>(R.id.n_chrono).visibility)
        assertEquals(android.view.View.GONE, nearView.findViewById<android.view.View>(R.id.n_time).visibility)
        // Never counts upward past the prayer if a wake-up is withheld.
        assertTrue("timeout=${near.timeoutAfter}", near.timeoutAfter in 1..(32 * 60_000L))
    }

    @Test
    fun `hide today suppresses until hidden time then wakes`() = runBlocking {
        clock.current = day[Prayer.DHUHR] - 10.minutes
        val until = day[Prayer.DHUHR] + 12.hours
        settings.update { it.copy(countdownHiddenUntil = until.toEpochMilliseconds()) }
        reschedule()
        assertTrue(shadowOf(nm).allNotifications.none { it.channelId == NotificationChannels.COUNTDOWN })
        assertEquals(until, alarms.armed[AlarmIds.code(Prayer.FAJR, AlarmIds.TYPE_TICK)])
    }

    @Test
    fun `no location means nothing is armed`() = runBlocking {
        settings.update { it.copy(location = null) }
        reschedule()
        assertTrue(alarms.armed.isEmpty())
    }

    @Test
    fun `codes never collide`() {
        assertEquals(AlarmIds.allCodes.size, AlarmIds.allCodes.toSet().size)
    }

    @Suppress("unused")
    private fun at(ms: Long) = Instant.fromEpochMilliseconds(ms)
}
