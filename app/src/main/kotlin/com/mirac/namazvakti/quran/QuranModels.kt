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
    val theme: ReaderTheme = ReaderTheme.AUTO,
    val font: QuranFontChoice = QuranFontChoice.AMIRI,
    val spacing: LineSpacing = LineSpacing.NORMAL,
    /** Mushaf view: each page is sized to fill the screen exactly, like a printed page. */
    val fitPage: Boolean = true,
) {
    companion object {
        const val DEFAULT_TEXT_SIZE = 26
        const val MIN_TEXT_SIZE = 18
        const val MAX_TEXT_SIZE = 44
        const val TEXT_SIZE_STEP = 2
    }
}

/** The reader's page color scheme. [AUTO] follows the app's light/dark theme. */
enum class ReaderTheme(val key: String) {
    AUTO("auto"), WHITE("white"), CREAM("cream"), SEPIA("sepia"), GREEN("green"), NIGHT("night"), BLACK("black");

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

/**
 * Arabic typefaces for the mushaf text. The first three are bundled under SIL OFL 1.1.
 * [HAMDULLAH] (Shaikh Hamdullah Mushaf, Turkish mushaf calligraphy) is proprietary, so it is
 * never committed: it is offered only when a personal build ships assets/fonts/hamdullah.ttf.
 */
enum class QuranFontChoice(val key: String) {
    AMIRI("amiri"), SCHEHERAZADE("scheherazade"), NOTO_NASKH("noto_naskh"), HAMDULLAH("hamdullah");

    /**
     * The text as this typeface expects it. Hamdullah follows Turkish mushaf spelling and lacks
     * the QuranEnc Uthmani code points for hamzat al-wasl and the open tanween, so those are
     * rewritten to their plain forms (ٱ → ا, ٗ ٖ ٞ → ً ٍ ٌ) and the imala dot is dropped.
     */
    fun spell(text: String): String {
        if (this != HAMDULLAH) return text
        return buildString(text.length) {
            for (c in text) {
                when (c) {
                    '\u0671' -> append('\u0627')
                    '\u0657' -> append('\u064B')
                    '\u0656' -> append('\u064D')
                    '\u065E' -> append('\u064C')
                    '\u065C' -> Unit
                    else -> append(c)
                }
            }
        }
    }

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: AMIRI
    }
}

/** Line height of the mushaf text, in ems. */
enum class LineSpacing(val key: String, val em: Float) {
    TIGHT("tight", 1.8f), NORMAL("normal", 2.1f), WIDE("wide", 2.5f);

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class QuranData(
    val hatims: List<Hatim> = emptyList(),
    val sessions: List<ReadingSession> = emptyList(),
    val prefs: QuranPrefs = QuranPrefs(),
) {
    fun hatim(id: Long?): Hatim? = hatims.firstOrNull { it.id == id }
}
