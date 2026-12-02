package com.mirac.namazvakti.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class PrayerScheduleTest {
    private val zone = TestPlaces.ISTANBUL.second
    private val schedule = PrayerSchedule(TestPlaces.ISTANBUL.first, zone, CalculationConfig())
    private val date = LocalDate(2026, 1, 15)
    private val day = schedule.day(date)

    @Test
    fun `next after isha is tomorrow's fajr`() {
        val now = day[Prayer.ISHA] + 1.minutes
        val next = schedule.next(now)
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(schedule.day(LocalDate(2026, 1, 16))[Prayer.FAJR], next.at)
    }

    @Test
    fun `crossing midnight switches the local day`() {
        val justBefore = date.atTime(LocalTime(23, 59, 30)).toInstant(zone)
        val justAfter = justBefore + 60.seconds
        assertEquals(date, schedule.localDate(justBefore))
        assertEquals(LocalDate(2026, 1, 16), schedule.localDate(justAfter))
        // Next prayer is the same absolute instant on both sides of midnight.
        assertEquals(schedule.next(justBefore).at, schedule.next(justAfter).at)
    }

    @Test
    fun `minutes left rounds up`() {
        val next = NextPrayer(Prayer.DHUHR, day[Prayer.DHUHR])
        assertEquals(59, next.minutesLeft(day[Prayer.DHUHR] - 59.minutes))
        assertEquals(60, next.minutesLeft(day[Prayer.DHUHR] - 59.minutes - 1.seconds))
        assertEquals(1, next.minutesLeft(day[Prayer.DHUHR] - 1.seconds))
    }

    @Test
    fun `next occurrence skips a passed time`() {
        val now = day[Prayer.ASR] + 1.minutes
        assertEquals(schedule.day(LocalDate(2026, 1, 16))[Prayer.ASR], schedule.nextOccurrence(Prayer.ASR, now))
        assertEquals(day[Prayer.ISHA], schedule.nextOccurrence(Prayer.ISHA, now))
        // Pre-reminder 15 min before maghrib, asked 10 min before maghrib: tomorrow's.
        val late = day[Prayer.MAGHRIB] - 10.minutes
        val pre = schedule.nextOccurrence(Prayer.MAGHRIB, late, 15.minutes)
        assertTrue(pre > late)
        assertEquals(schedule.day(LocalDate(2026, 1, 16))[Prayer.MAGHRIB] - 15.minutes, pre)
    }

    @Test
    fun `closest occurrence finds the one that just fired`() {
        val now = day[Prayer.DHUHR] + 30.seconds
        assertEquals(day[Prayer.DHUHR], schedule.closestOccurrence(Prayer.DHUHR, now))
    }

    @Test
    fun `hijri date`() {
        // 1 Ramadan 1447 AH ≈ 18-19 Feb 2026 (Umm al-Qura: 18 Feb).
        val h = HijriDate.from(LocalDate(2026, 2, 18))
        assertEquals(1447, h.year)
        assertEquals(9, h.month)
        assertEquals(1, h.day)
    }
}
