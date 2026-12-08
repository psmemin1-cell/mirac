package com.mirac.namazvakti.quran

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReadingTrackerTest {
    private val min = 60_000L

    @Test
    fun `counts dwelled pages and active time`() {
        val t = ReadingTracker(hatimId = 7)
        t.start(page = 10, now = 0)
        t.turnTo(11, 2 * min)
        t.turnTo(12, 2 * min + 3_000) // flipped past 11 in 3 s
        t.turnTo(13, 5 * min)
        val s = t.stop(6 * min)!!
        assertEquals(360, s.seconds)
        assertEquals(3, s.pages) // 10, 12, 13
        assertEquals(10, s.fromPage)
        assertEquals(13, s.toPage)
        assertEquals(7L, s.hatimId)
    }

    @Test
    fun `screen left open is capped per page`() {
        val t = ReadingTracker(null)
        t.start(1, 0)
        val s = t.stop(120 * min)!!
        assertEquals((ReadingTracker.MAX_PAGE_MS / 1000).toInt(), s.seconds)
    }

    @Test
    fun `short opens are dropped and stop is idempotent`() {
        val t = ReadingTracker(null)
        t.start(1, 0)
        assertNull(t.stop(5_000))
        assertNull(t.stop(10_000))
        assertEquals(0, t.elapsedSeconds(10_000))
    }
}
