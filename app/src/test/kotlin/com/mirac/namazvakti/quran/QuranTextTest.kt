package com.mirac.namazvakti.quran

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.test.core.app.ApplicationProvider

/** Reads the shipped assets and checks them against well-known mushaf facts. */
@RunWith(RobolectricTestRunner::class)
class QuranTextTest {
    private val text = runBlocking {
        QuranRepository(ApplicationProvider.getApplicationContext<android.content.Context>().assets).text()
    }

    @Test
    fun `whole text with 114 surahs and 604 pages`() {
        assertEquals(6236, text.ayahCount)
        assertEquals(114, text.surahs.size)
        assertEquals(286, text.surahs[1].ayahCount)
        assertEquals("Bakara", text.surahs[1].name)
        assertEquals(6236, (1..QuranText.PAGES).sumOf { text.page(it).size })
    }

    @Test
    fun `Medina mushaf landmarks`() {
        assertEquals(7, text.page(1).size)
        assertEquals(2, text.surahs[1].startPage)
        // Ayat al-Kursi is on page 42; Ya-Sin starts on 440; the last page holds three surahs.
        assertEquals(42, text.pageOf(text.globalIndex(2, 255)))
        assertEquals(440, text.surahs[35].startPage)
        assertEquals(listOf(112, 113, 114), text.surahsOnPage(604).map { it.number })
        assertEquals(1, text.juzOfPage(1))
        assertEquals(2, text.juzOfPage(22))
        assertEquals(30, text.juzOfPage(604))
    }

    @Test
    fun `ayah lookup round trips`() {
        val a = text.ayah(text.globalIndex(2, 255))
        assertEquals(2, a.surah)
        assertEquals(255, a.number)
        assertTrue(a.meal.startsWith("Allah"))
        val last = text.ayah(6236)
        assertEquals(114 to 6, last.surah to last.number)
    }
}
