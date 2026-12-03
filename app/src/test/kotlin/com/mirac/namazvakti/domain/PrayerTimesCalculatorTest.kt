package com.mirac.namazvakti.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.time.Duration.Companion.minutes

class PrayerTimesCalculatorTest {

    /** Diyanet calendar settings: asr-ı evvel, as printed in the official İkindi column. */
    private val diyanetCalendar = CalculationConfig(asrSchool = AsrSchool.STANDARD)

    private fun hhmm(place: Pair<GeoPoint, TimeZone>, date: LocalDate, config: CalculationConfig = diyanetCalendar) =
        PrayerTimesCalculator.calculate(place.first, date, place.second, config).let { day ->
            Prayer.entries.joinToString(" ") {
                val t = day[it].toLocalDateTime(place.second).time
                "%02d:%02d".format(t.hour, t.minute)
            }
        }

    private fun place(code: String) = when (code) {
        "IST" -> TestPlaces.ISTANBUL
        "ERZ" -> TestPlaces.ERZURUM
        else -> TestPlaces.BERLIN
    }

    /**
     * Regression lock for 3 cities x 4 dates (winter, EU spring DST day, solstice, EU autumn DST
     * day) with the Diyanet method and asr-ı evvel. These are this engine's outputs, not official values;
     * comparison with the official calendar lives in [OfficialCalendarTest].
     */
    @ParameterizedTest(name = "{0} {1}")
    @CsvSource(
        "IST, 2026-01-15, 06:50 08:20 13:18 15:46 18:07 19:32",
        "IST, 2026-03-29, 05:19 06:46 13:14 16:46 19:33 20:54",
        "IST, 2026-06-21, 03:24 05:25 13:11 17:11 20:47 22:38",
        "IST, 2026-10-25, 05:54 07:20 12:53 15:47 18:16 19:36",
        "ERZ, 2026-01-15, 05:59 07:28 12:29 14:59 17:21 18:44",
        "ERZ, 2026-03-29, 04:32 05:57 12:25 15:57 18:43 20:03",
        "ERZ, 2026-06-21, 02:43 04:39 12:22 16:19 19:54 21:41",
        "ERZ, 2026-10-25, 05:05 06:29 12:04 15:00 17:29 18:47",
        "BER, 2026-01-15, 06:06 08:03 12:21 14:08 16:29 18:19",
        "BER, 2026-03-29, 05:12 06:41 13:16 16:45 19:42 21:11",
        "BER, 2026-06-21, 03:42 04:36 13:13 17:37 21:40 22:35",
        "BER, 2026-10-25, 04:55 06:43 11:55 14:22 16:57 18:38",
    )
    fun `diyanet defaults are stable`(city: String, date: String, expected: String) {
        assertEquals(expected, hhmm(place(city), LocalDate.parse(date)))
    }

    @Test
    fun `times are strictly ordered within the day`() {
        for (place in listOf(TestPlaces.ISTANBUL, TestPlaces.ERZURUM, TestPlaces.BERLIN)) {
            var d = LocalDate(2026, 1, 1)
            repeat(365) {
                val day = PrayerTimesCalculator.calculate(place.first, d, place.second, CalculationConfig())
                val list = Prayer.entries.map { day[it] }
                assertEquals(list.sorted(), list, "order on $d")
                d = LocalDate.fromEpochDays(d.toEpochDays() + 1)
            }
        }
    }

    @Test
    fun `DST switch moves wall clock by one hour but not the sun`() {
        val (point, zone) = TestPlaces.BERLIN
        for ((before, after) in listOf(
            LocalDate(2026, 3, 28) to LocalDate(2026, 3, 29),
            LocalDate(2026, 10, 24) to LocalDate(2026, 10, 25),
        )) {
            val a = PrayerTimesCalculator.calculate(point, before, zone, CalculationConfig())
            val b = PrayerTimesCalculator.calculate(point, after, zone, CalculationConfig())
            // Absolute instants move by ~1 day (solar), never by an extra hour.
            val drift = (b[Prayer.DHUHR] - a[Prayer.DHUHR]) - (24 * 60).minutes
            assertTrue(drift.absoluteValue < 2.minutes, "solar drift $drift around $after")
            // Local dhuhr jumps by exactly the DST offset change (±60 min, within a minute).
            val la = a[Prayer.DHUHR].toLocalDateTime(zone).time.toSecondOfDay()
            val lb = b[Prayer.DHUHR].toLocalDateTime(zone).time.toSecondOfDay()
            val jumpMin = (lb - la) / 60
            assertTrue(kotlin.math.abs(kotlin.math.abs(jumpMin) - 60) <= 1, "local jump $jumpMin min on $after")
        }
    }

    @Test
    fun `manual adjustment shifts exactly that time`() {
        val (point, zone) = TestPlaces.ISTANBUL
        val date = LocalDate(2026, 5, 10)
        val base = PrayerTimesCalculator.calculate(point, date, zone, CalculationConfig())
        val adj = PrayerTimesCalculator.calculate(
            point, date, zone,
            CalculationConfig(adjustments = mapOf(Prayer.MAGHRIB to 3, Prayer.FAJR to -2)),
        )
        assertEquals(base[Prayer.MAGHRIB] + 3.minutes, adj[Prayer.MAGHRIB])
        assertEquals(base[Prayer.FAJR] - 2.minutes, adj[Prayer.FAJR])
        assertEquals(base[Prayer.DHUHR], adj[Prayer.DHUHR])
    }

    @Test
    fun `adjustments are clamped to plus minus 30`() {
        val c = CalculationConfig(adjustments = mapOf(Prayer.ISHA to 90, Prayer.ASR to -45))
        assertEquals(30, c.adjustment(Prayer.ISHA))
        assertEquals(-30, c.adjustment(Prayer.ASR))
    }

    @Test
    fun `hanafi asr is later than standard`() {
        val (point, zone) = TestPlaces.ISTANBUL
        val date = LocalDate(2026, 1, 15)
        val std = PrayerTimesCalculator.calculate(point, date, zone, diyanetCalendar)[Prayer.ASR]
        val han = PrayerTimesCalculator.calculate(point, date, zone, CalculationConfig(asrSchool = AsrSchool.HANAFI))[Prayer.ASR]
        assertTrue(han - std > 20.minutes)
    }

    @Test
    fun `default matches the Diyanet calendar and hanafi only moves asr`() {
        assertEquals(diyanetCalendar, CalculationConfig())
        val (point, zone) = TestPlaces.ISTANBUL
        val date = LocalDate(2026, 1, 15)
        val han = PrayerTimesCalculator.calculate(point, date, zone, CalculationConfig(asrSchool = AsrSchool.HANAFI))
        val std = PrayerTimesCalculator.calculate(point, date, zone, diyanetCalendar)
        assertEquals("16:24", han[Prayer.ASR].toLocalDateTime(zone).time.let { "%02d:%02d".format(it.hour, it.minute) })
        for (p in Prayer.entries - Prayer.ASR) assertEquals(std[p], han[p], p.name)
    }

    @Test
    fun `every method yields a valid day`() {
        for (m in CalcMethod.entries) for (h in HighLatitude.entries) {
            val day = PrayerTimesCalculator.calculate(
                TestPlaces.BERLIN.first, LocalDate(2026, 6, 21), TestPlaces.BERLIN.second,
                CalculationConfig(method = m, highLatitude = h),
            )
            val list = Prayer.entries.map { day[it] }
            assertEquals(list.sorted(), list, "$m/$h")
        }
    }
}
