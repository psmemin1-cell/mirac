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

    @Test
    fun `hizb quarters and Hanafi sajda ayahs`() {
        // 240 quarters; 2:26 opens the second quarter, 2:142 (juz 2) opens hizb 3.
        assertEquals(0, text.quarterOf(1))
        assertEquals(239, text.quarterOf(6236))
        assertEquals(1, text.quarterStartingAt(text.globalIndex(2, 26)))
        assertEquals(8, text.quarterStartingAt(text.globalIndex(2, 142)))
        assertEquals(null, text.quarterStartingAt(1))
        assertEquals(239, (2..6236).count { text.quarterStartingAt(it) != null })

        val sajdas = (1..6236).filter(text::isSajda).map { text.ayah(it).let { a -> a.surah to a.number } }
        assertEquals(14, sajdas.size)
        assertTrue((7 to 206) in sajdas && (38 to 24) in sajdas && (96 to 19) in sajdas)
        assertTrue((22 to 77) !in sajdas)
    }

    @Test
    fun `inline hizb and sajda signs are left to the reader`() {
        assertTrue((1..6236).none { text.ayah(it).arabic.contains('\u06DE') || text.ayah(it).arabic.contains('\u06E9') })
    }
}
