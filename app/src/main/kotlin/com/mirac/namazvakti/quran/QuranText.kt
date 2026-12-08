package com.mirac.namazvakti.quran

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Reader

/** One ayah. [index] is its one-based position in the whole mushaf (1..6236). */
data class Ayah(val index: Int, val surah: Int, val number: Int, val arabic: String, val meal: String)

/** [number] is one-based; [startPage] is the Medina mushaf page the surah opens on. */
data class Surah(val number: Int, val ayahCount: Int, val arabicName: String, val name: String, val startPage: Int)

/**
 * The whole Qur'an in Medina mushaf layout (604 pages), with the Diyanet meal. Built by
 * tools/build_quran.py; see that file for sources and licenses.
 */
class QuranText internal constructor(
    private val arabic: List<String>,
    private val meal: List<String>,
    /** One-based global ayah index each page starts at; [PAGES] + 1 entries, last is the sentinel. */
    private val pageStarts: IntArray,
    private val juzStarts: IntArray,
    val surahs: List<Surah>,
    /** Global index of each surah's first ayah, plus a sentinel. */
    private val surahStarts: IntArray,
) {
    val ayahCount: Int get() = arabic.size

    fun ayah(index: Int): Ayah {
        val s = surahOf(index)
        return Ayah(index, s, index - surahStarts[s - 1] + 1, arabic[index - 1], meal[index - 1])
    }

    fun page(page: Int): List<Ayah> {
        val p = page.coerceIn(1, PAGES)
        return (pageStarts[p - 1] until pageStarts[p]).map(::ayah)
    }

    fun pageOf(index: Int): Int = upperBound(pageStarts, index)

    fun juzOfPage(page: Int): Int = upperBound(juzStarts, pageStarts[page.coerceIn(1, PAGES) - 1])

    fun surahOf(index: Int): Int = upperBound(surahStarts, index)

    fun globalIndex(surah: Int, number: Int): Int = surahStarts[surah - 1] + number - 1

    /** Surahs whose text appears on [page], in order. */
    fun surahsOnPage(page: Int): List<Surah> {
        val p = page.coerceIn(1, PAGES)
        return (surahOf(pageStarts[p - 1])..surahOf(pageStarts[p] - 1)).map { surahs[it - 1] }
    }

    companion object {
        const val PAGES = 604

        /** Number of entries in [starts] that are <= [value]: the one-based bucket of [value]. */
        private fun upperBound(starts: IntArray, value: Int): Int {
            var lo = 0
            var hi = starts.size
            while (lo < hi) {
                val mid = (lo + hi) ushr 1
                if (starts[mid] <= value) lo = mid + 1 else hi = mid
            }
            return lo
        }

        fun parse(meta: Reader, arabic: Reader, meal: Reader): QuranText {
            val lines = meta.readLines()
            fun ints(prefix: String) = lines.first { it.startsWith(prefix) }
                .removePrefix(prefix).split(',').map(String::toInt).toIntArray()
            val pages = ints("pages:")
            val juz = ints("juz:")
            val rows = lines.filter { '|' in it }.map { it.split('|') }
            val surahStarts = IntArray(rows.size + 1)
            surahStarts[0] = 1
            rows.forEachIndexed { i, r -> surahStarts[i + 1] = surahStarts[i] + r[0].toInt() }
            val ar = arabic.readLines().filter(String::isNotEmpty)
            val tr = meal.readLines().filter(String::isNotEmpty)
            require(ar.size == tr.size && ar.size == surahStarts.last() - 1) { "Quran assets are inconsistent" }
            require(pages.size == PAGES + 1) { "Expected $PAGES pages" }
            val surahs = rows.mapIndexed { i, r ->
                Surah(i + 1, r[0].toInt(), r[1], r[2], upperBound(pages, surahStarts[i]))
            }
            return QuranText(ar, tr, pages, juz, surahs, surahStarts)
        }
    }
}

/** Loads the bundled text once, off the main thread; ~2 MB of assets, so only on first use. */
class QuranRepository(private val assets: AssetManager) {
    private val mutex = Mutex()
    @Volatile private var cached: QuranText? = null

    suspend fun text(): QuranText = cached ?: mutex.withLock {
        cached ?: withContext(Dispatchers.IO) {
            fun open(name: String) = assets.open("quran/$name").bufferedReader(Charsets.UTF_8)
            open("meta.txt").use { m -> open("ar.txt").use { a -> open("tr.txt").use { t -> QuranText.parse(m, a, t) } } }
        }.also { cached = it }
    }
}
