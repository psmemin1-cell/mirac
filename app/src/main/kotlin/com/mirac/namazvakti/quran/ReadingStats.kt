package com.mirac.namazvakti.quran

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class Totals(val seconds: Long = 0, val pages: Int = 0, val sessions: Int = 0) {
    operator fun plus(s: ReadingSession) = Totals(seconds + s.seconds, pages + s.pages, sessions + 1)
}

/** Summaries over the reading log, bucketed by the local day a session started on. */
object ReadingStats {
    fun day(s: ReadingSession, zone: ZoneId): LocalDate = Instant.ofEpochMilli(s.start).atZone(zone).toLocalDate()

    fun total(sessions: List<ReadingSession>): Totals = sessions.fold(Totals()) { t, s -> t + s }

    /** Sessions started on days in [from]..[to] (inclusive). */
    fun between(sessions: List<ReadingSession>, zone: ZoneId, from: LocalDate, to: LocalDate): Totals =
        total(sessions.filter { day(it, zone) in from..to })

    /** Newest day first; sessions within a day newest first. */
    fun byDay(sessions: List<ReadingSession>, zone: ZoneId): List<Pair<LocalDate, List<ReadingSession>>> =
        sessions.groupBy { day(it, zone) }
            .toSortedMap(compareByDescending { it })
            .map { (d, list) -> d to list.sortedByDescending { it.start } }

    /** Seconds read on each of the [days] days ending at [today], oldest first. */
    fun lastDays(sessions: List<ReadingSession>, zone: ZoneId, today: LocalDate, days: Int): List<Pair<LocalDate, Long>> {
        val perDay = sessions.groupBy { day(it, zone) }.mapValues { (_, l) -> l.sumOf { it.seconds.toLong() } }
        return (days - 1 downTo 0).map { today.minusDays(it.toLong()) }.map { it to (perDay[it] ?: 0L) }
    }

    /** Consecutive days with any reading, ending today (or yesterday, if nothing yet today). */
    fun streak(sessions: List<ReadingSession>, zone: ZoneId, today: LocalDate): Int {
        val days = sessions.mapTo(HashSet()) { day(it, zone) }
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) {
            n++
            d = d.minusDays(1)
        }
        return n
    }
}
