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
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

data class TimeRow(
    val prayer: Prayer,
    val at: Instant,
    val isNext: Boolean,
    val isPast: Boolean,
    /** null for Güneş, which has no reminder. */
    val reminderOn: Boolean?,
)

data class HomeState(
    val rows: List<TimeRow>,
    val next: Prayer,
    val minutesLeft: Int,
    val locationLabel: String,
    val hijri: HijriDate,
    val zone: TimeZone,
    val use24h: Boolean,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val state: StateFlow<HomeState?> = combine(container.settings.settings, minuteTicks(container.clock)) { s, now ->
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
        val today = schedule.day(schedule.localDate(now))
        val next = schedule.next(now)
        val rows = Prayer.entries.map { p ->
            val at = today[p]
            TimeRow(
                prayer = p,
                at = at,
                isNext = p == next.prayer && at == next.at,
                isPast = at <= now,
                reminderOn = if (p.hasReminder) s.reminder(p).isOn() else null,
            )
        }
        return HomeState(
            rows = rows,
            next = next.prayer,
            minutesLeft = next.minutesLeft(now),
            locationLabel = location.label,
            hijri = HijriDate.from(today.date),
            zone = schedule.zone,
            use24h = s.use24h,
        )
    }

    private fun ReminderConfig.isOn() = preEnabled || atTimeEnabled

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MINUTE_MS = 60_000L

        /**
         * Emits now, then at each wall-clock minute boundary. coroutine delay() runs on uptime,
         * which stops while the device sleeps, so the flow is restarted on every resume
         * (WhileSubscribed) to resync instead of trusting a long delay.
         */
        fun minuteTicks(clock: Clock): Flow<Instant> = flow {
            while (true) {
                val now = clock.now()
                emit(now)
                delay(MINUTE_MS - now.toEpochMilliseconds() % MINUTE_MS + 50)
            }
        }
    }
}
