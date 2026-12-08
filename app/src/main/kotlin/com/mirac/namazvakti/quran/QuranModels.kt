package com.mirac.namazvakti.quran

/**
 * A khatm being tracked. The bookmark is where the reader stopped: a whole [page] (the ribbon at
 * the page's top-right) or, when [ayah] is non-zero, the end of that ayah (global index).
 */
data class Hatim(
    val id: Long,
    val name: String,
    /** Index into [HatimColors]. */
    val color: Int,
    /** Optional free-text tag such as "Ramazan" or "Annem için". */
    val label: String = "",
    val page: Int = 1,
    val ayah: Int = 0,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val completedAt: Long? = null,
) {
    val completed: Boolean get() = completedAt != null

    /** Pages finished, counting the bookmarked page as read once marked past its start. */
    val progress: Float get() = if (completed) 1f else (page - 1).coerceAtLeast(0) / QuranText.PAGES.toFloat()
}

/** One stretch of reading. Times are epoch milliseconds. */
data class ReadingSession(
    val start: Long,
    val end: Long,
    /** Active reading seconds (time in the background or idle on a page is not counted). */
    val seconds: Int,
    val hatimId: Long?,
    val fromPage: Int,
    val toPage: Int,
    /** Distinct pages actually read (dwelled on long enough), not just flipped past. */
    val pages: Int,
)

data class QuranPrefs(
    /** 0 = prayer times, 1 = Qur'an. */
    val tab: Int = 0,
    val showMeal: Boolean = false,
    val textSize: Int = DEFAULT_TEXT_SIZE,
    /** Last page open in the reader without a hatim, for "continue". */
    val lastPage: Int = 1,
    val lastHatimId: Long? = null,
) {
    companion object {
        const val DEFAULT_TEXT_SIZE = 26
        val TEXT_SIZES = listOf(22, 26, 30, 34)
    }
}

data class QuranData(
    val hatims: List<Hatim> = emptyList(),
    val sessions: List<ReadingSession> = emptyList(),
    val prefs: QuranPrefs = QuranPrefs(),
) {
    fun hatim(id: Long?): Hatim? = hatims.firstOrNull { it.id == id }
}
