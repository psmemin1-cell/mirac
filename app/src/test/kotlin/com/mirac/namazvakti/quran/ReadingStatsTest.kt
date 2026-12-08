package com.mirac.namazvakti.quran

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

class ReadingStatsTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private fun at(date: String, hour: Int, secs: Int, pages: Int = 1, hatim: Long? = null): ReadingSession {
        val start = LocalDate.parse(date).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return ReadingSession(start, start + secs * 1000L, secs, hatim, 1, pages, pages)
    }

    private val log = listOf(
        at("2026-12-01", 21, 600, 3),
        at("2026-12-07", 6, 300),
        at("2026-12-08", 5, 900, 5, hatim = 1),
        at("2026-12-08", 22, 60),
    )
    private val today = LocalDate.parse("2026-12-08")

    @Test
    fun `totals by range`() {
        assertEquals(Totals(1860, 10, 4), ReadingStats.total(log))
        assertEquals(960L, ReadingStats.between(log, zone, today, today).seconds)
        assertEquals(1260L, ReadingStats.between(log, zone, today.minusDays(6), today).seconds)
    }

    @Test
    fun `days newest first and chart oldest first`() {
        val days = ReadingStats.byDay(log, zone)
        assertEquals(LocalDate.parse("2026-12-08"), days.first().first)
        assertEquals(22, java.time.Instant.ofEpochMilli(days.first().second.first().start).atZone(zone).hour)
        val chart = ReadingStats.lastDays(log, zone, today, 14)
        assertEquals(14, chart.size)
        assertEquals(960L, chart.last().second)
        assertEquals(600L, chart.first { it.first == LocalDate.parse("2026-12-01") }.second)
    }

    @Test
    fun `streak counts back from today or yesterday`() {
        assertEquals(2, ReadingStats.streak(log, zone, today))
        assertEquals(2, ReadingStats.streak(log, zone, today.plusDays(1)))
        assertEquals(0, ReadingStats.streak(log, zone, today.plusDays(2)))
    }
}
