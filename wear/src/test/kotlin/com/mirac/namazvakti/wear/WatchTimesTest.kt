package com.mirac.namazvakti.wear

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.ZoneId

class WatchTimesTest {
    // Two days, one time every hour from 0 to 11 (as epoch millis, hours * 1000 for brevity).
    private val t = WatchTimes("Ankara", ZoneId.of("Europe/Istanbul"), LongArray(12) { it * 1000L })

    @Test
    fun `next is the first time strictly after now`() {
        assertEquals(0, t.nextIndex(-1))
        assertEquals(3, t.nextIndex(2000))
        assertEquals(-1, t.nextIndex(11_000))
    }

    @Test
    fun `day and prayer follow the six-per-day layout`() {
        assertEquals(1, t.prayerOf(7))
        assertArrayEquals(longArrayOf(6000, 7000, 8000, 9000, 10_000, 11_000), t.dayOf(7))
        assertArrayEquals(longArrayOf(0, 1000, 2000, 3000, 4000, 5000), t.dayOf(5))
    }
}
