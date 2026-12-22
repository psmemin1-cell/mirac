package com.mirac.namazvakti.quran

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

/** Robolectric because the store encodes with org.json. */
@RunWith(RobolectricTestRunner::class)
class QuranStoreTest {
    private val store = QuranStore(
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + SupervisorJob())) {
            File(Files.createTempDirectory("q").toFile(), "quran.preferences_pb")
        },
    )

    private suspend fun data() = store.data.first()

    @Test
    fun `hatims with color, label and bookmark survive a round trip`() = runBlocking {
        val a = store.addHatim("Ramazan hatmi", 3, "Ramazan", now = 1000)
        val b = store.addHatim("Annem için", 1, "", now = 1000)
        store.setBookmark(a, page = 42, ayah = 262, now = 2000)
        val d = data()
        assertEquals(listOf(a, b), d.hatims.map { it.id })
        val h = d.hatim(a)!!
        assertEquals(Triple(42, 262, 3), Triple(h.page, h.ayah, h.color))
        assertEquals("Ramazan", h.label)
        assertEquals(b, d.prefs.lastHatimId)
    }

    @Test
    fun `nearby sessions of one hatim merge, others stay apart`() = runBlocking {
        store.addSession(ReadingSession(0, 60_000, 60, 5, 10, 11, 2))
        store.addSession(ReadingSession(120_000, 300_000, 180, 5, 12, 14, 3))
        store.addSession(ReadingSession(310_000, 400_000, 90, null, 1, 1, 1))
        val s = data().sessions
        assertEquals(2, s.size)
        assertEquals(ReadingSession(0, 300_000, 240, 5, 10, 14, 5), s[0])
        assertNull(s[1].hatimId)
    }

    @Test
    fun `deleting a hatim keeps its sessions as free reading`() = runBlocking {
        val id = store.addHatim("X", 0, "", 1)
        store.addSession(ReadingSession(0, 60_000, 60, id, 1, 1, 1))
        store.deleteHatim(id)
        val d = data()
        assertEquals(0, d.hatims.size)
        assertNull(d.sessions.single().hatimId)
        assertNull(d.prefs.lastHatimId)
    }

    @Test
    fun `prefs persist`() = runBlocking {
        store.updatePrefs { it.copy(tab = 1, showMeal = true, textSize = 30, lastPage = 77) }
        assertEquals(QuranPrefs(1, true, 30, 77, null), data().prefs)
    }

    @Test
    fun `reader appearance persists and unknown keys fall back`() = runBlocking {
        store.updatePrefs {
            it.copy(theme = ReaderTheme.SEPIA, font = QuranFontChoice.SCHEHERAZADE, spacing = LineSpacing.WIDE, textSize = 40)
        }
        val p = data().prefs
        assertEquals(ReaderTheme.SEPIA, p.theme)
        assertEquals(QuranFontChoice.SCHEHERAZADE, p.font)
        assertEquals(LineSpacing.WIDE, p.spacing)
        assertEquals(40, p.textSize)
        assertEquals(ReaderTheme.AUTO, ReaderTheme.of("removed"))
        assertEquals(QuranFontChoice.AMIRI, QuranFontChoice.of(null))
    }

    @Test
    fun `hamdullah spelling uses plain alef and standard tanween, others keep the text`() {
        val uthmani = "\u0671\u0644\u0652 \u0647\u064F\u062F\u0657\u0649 \u0638\u064F\u0644\u064F\u0645\u064E\u0670\u062A\u0656 " +
            "\u063A\u0650\u0634\u064E\u0670\u0648\u064E\u0629\u065E \u0645\u064E\u062C\u06E1\u0631\u065C\u0649"
        val spelled = QuranFontChoice.HAMDULLAH.spell(uthmani)
        assertEquals(
            "\u0627\u0644\u0652 \u0647\u064F\u062F\u064B\u0649 \u0638\u064F\u0644\u064F\u0645\u064E\u0670\u062A\u064D " +
                "\u063A\u0650\u0634\u064E\u0670\u0648\u064E\u0629\u064C \u0645\u064E\u062C\u06E1\u0631\u0649",
            spelled,
        )
        assertEquals(uthmani, QuranFontChoice.AMIRI.spell(uthmani))
        assertEquals(QuranFontChoice.HAMDULLAH, QuranFontChoice.of("hamdullah"))
    }
}
