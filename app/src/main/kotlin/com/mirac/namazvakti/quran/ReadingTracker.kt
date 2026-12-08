package com.mirac.namazvakti.quran

/**
 * Measures one reading stretch while the reader is in the foreground. Pure (time is passed in)
 * so the rules are unit-testable:
 * - a page counts as read only after [MIN_PAGE_MS] on it, so flipping past pages doesn't count;
 * - at most [MAX_PAGE_MS] is credited per page visit, so a screen left open isn't "reading";
 * - stretches shorter than [MIN_SESSION_MS] are dropped as accidental opens.
 */
class ReadingTracker(private val hatimId: Long?) {
    private var startedAt = -1L
    private var page = 0
    private var pageSince = 0L
    private var activeMs = 0L
    private val read = sortedSetOf<Int>()

    val isRunning: Boolean get() = startedAt >= 0

    fun start(page: Int, now: Long) {
        if (isRunning) return
        startedAt = now
        this.page = page
        pageSince = now
        activeMs = 0
        read.clear()
    }

    fun turnTo(page: Int, now: Long) {
        if (!isRunning || page == this.page) return
        closePage(now)
        this.page = page
        pageSince = now
    }

    /** Active seconds so far, for the live timer in the reader. */
    fun elapsedSeconds(now: Long): Int =
        if (isRunning) ((activeMs + (now - pageSince).coerceIn(0, MAX_PAGE_MS)) / MS).toInt() else 0

    /** Ends the stretch; returns it unless it was too short to be real reading. */
    fun stop(now: Long): ReadingSession? {
        if (!isRunning) return null
        closePage(now)
        val session = if (activeMs >= MIN_SESSION_MS) {
            ReadingSession(
                start = startedAt,
                end = now,
                seconds = (activeMs / MS).toInt(),
                hatimId = hatimId,
                fromPage = read.firstOrNull() ?: page,
                toPage = read.lastOrNull() ?: page,
                pages = read.size,
            )
        } else {
            null
        }
        startedAt = -1
        return session
    }

    private fun closePage(now: Long) {
        val dwell = now - pageSince
        activeMs += dwell.coerceIn(0, MAX_PAGE_MS)
        if (dwell >= MIN_PAGE_MS) read += page
    }

    companion object {
        private const val MS = 1000L
        const val MIN_PAGE_MS = 10_000L
        const val MAX_PAGE_MS = 15 * 60_000L
        const val MIN_SESSION_MS = 15_000L
    }
}
