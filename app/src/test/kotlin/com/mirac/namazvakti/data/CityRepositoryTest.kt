package com.mirac.namazvakti.data

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Robolectric because org.json is only a stub on the plain JVM. Reads the shipped asset. */
@RunWith(RobolectricTestRunner::class)
class CityRepositoryTest {
    private val repo = CityRepository(ApplicationProvider.getApplicationContext<android.content.Context>().assets)

    @Test
    fun `has all 81 provinces and world cities`() {
        val provinces = repo.all.filter { it.countryCode == "TR" && it.name == it.province }
        assertEquals(81, provinces.size)
        assertTrue(repo.all.any { it.name == "Berlin" && it.zoneId == "Europe/Berlin" })
        assertTrue(repo.all.filter { it.countryCode == "TR" }.all { it.zoneId == "Europe/Istanbul" })
    }

    @Test
    fun `search ignores case and Turkish diacritics`() {
        for (q in listOf("istanbul", "İSTANBUL", "Istanbul")) {
            assertEquals(q, "İstanbul", repo.search(q).first().name)
        }
        assertTrue(repo.search("kadikoy").any { it.name == "Kadıköy" && it.province == "İstanbul" })
        assertTrue(repo.search("erzurum").first().name == "Erzurum")
    }

    @Test
    fun `nearest picks the closest place`() {
        val c = repo.nearest(39.9086, 41.2769)!!
        assertEquals("Erzurum", c.province)
    }

    @Test
    fun `empty query lists provinces`() {
        assertEquals(81, repo.search("").size)
    }
}
