package com.mirac.namazvakti.wear

import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.domain.PrayerSchedule
import com.mirac.namazvakti.domain.TestPlaces
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours

class WearSyncTest {
    private val schedule = PrayerSchedule(TestPlaces.ISTANBUL.first, TestPlaces.ISTANBUL.second, CalculationConfig())

    @Test
    fun `pushes six ascending times a day starting yesterday`() {
        val today = schedule.day(LocalDate(2026, 1, 15))
        val now = today[Prayer.DHUHR] + 1.hours
        val times = WearSync.times(schedule, now)

        assertEquals(WearSync.DAYS * Prayer.entries.size, times.size)
        assertTrue(times.toList().zipWithNext().all { (a, b) -> a < b })
        val yesterday = schedule.day(LocalDate(2026, 1, 14))
        assertEquals(yesterday[Prayer.FAJR].toEpochMilliseconds(), times[0])
        assertEquals(today[Prayer.ISHA].toEpochMilliseconds(), times[2 * Prayer.entries.size - 1])
    }
}
