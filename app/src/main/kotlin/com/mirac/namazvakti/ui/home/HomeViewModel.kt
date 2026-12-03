package com.mirac.namazvakti.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mirac.namazvakti.AppContainer
import com.mirac.namazvakti.data.ReminderConfig
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.HijriDate
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

data class TimeRow(
    val prayer: Prayer,
    val at: Instant,
    /** The period we are in now (e.g. Güneş between sunrise and dhuhr). */
    val isCurrent: Boolean,
    val isPast: Boolean,
    val reminderOn: Boolean,
)

data class HomeState(
    val now: Instant,
    val date: LocalDate,
    val rows: List<TimeRow>,
    val next: Prayer,
    val nextAt: Instant,
    val locationLabel: String,
    val hijri: HijriDate,
    val zone: TimeZone,
    val use24h: Boolean,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val state: StateFlow<HomeState?> = combine(container.settings.settings, secondTicks(container.clock)) { s, now ->
        build(s, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Bell on a row: if anything is on for that prayer turn both off, otherwise both on. */
    fun toggleReminder(prayer: Prayer) {
        viewModelScope.launch {
            container.settings.update { s ->
                val r = s.reminder(prayer)
                val on = !(r.preEnabled || r.atTimeEnabled)
                s.copy(reminders = s.reminders + (prayer to r.copy(preEnabled = on, atTimeEnabled = on)))
            }
        }
    }

    private fun build(s: Settings, now: Instant): HomeState? {
        val location = s.location ?: return null
        val schedule: PrayerSchedule = container.scheduler.scheduleFor(s, location)
        val date = schedule.localDate(now)
        val today = schedule.day(date)
        val next = schedule.next(now)
        // Before today's İmsak we are still in last night's Yatsı period.
        val current = Prayer.entries.lastOrNull { today[it] <= now } ?: Prayer.ISHA
        val rows = Prayer.entries.map { p ->
            TimeRow(
                prayer = p,
                at = today[p],
                isCurrent = p == current,
                isPast = today[p] <= now && p != current,
                reminderOn = s.reminder(p).isOn(),
            )
        }
        return HomeState(
            now = now,
            date = date,
            rows = rows,
            next = next.prayer,
            nextAt = next.at,
            locationLabel = location.label,
            hijri = HijriDate.from(date),
            zone = schedule.zone,
            use24h = s.use24h,
        )
    }

    private fun ReminderConfig.isOn() = preEnabled || atTimeEnabled

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SECOND_MS = 1_000L

        /**
         * Emits now, then on each wall-clock second while the screen is visible (the countdown
         * shows seconds). delay() runs on uptime, which stops in deep sleep, so the flow is
         * restarted on every resume (WhileSubscribed) to resync instead of trusting it.
         */
        fun secondTicks(clock: Clock): Flow<Instant> = flow {
            while (true) {
                val now = clock.now()
                emit(now)
                delay(SECOND_MS - now.toEpochMilliseconds() % SECOND_MS + 10)
            }
        }
    }
}
