package com.mirac.namazvakti.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

data class NextPrayer(val prayer: Prayer, val at: Instant) {
    fun remaining(now: Instant): Duration = at - now

    /** Whole minutes left, rounded up: 59 min 1 s shows as 60, exactly 59 min as 59. */
    fun minutesLeft(now: Instant): Int {
        val ms = remaining(now).inWholeMilliseconds
        return if (ms <= 0) 0 else ((ms + MS_PER_MIN - 1) / MS_PER_MIN).toInt()
    }

    private companion object {
        const val MS_PER_MIN = 60_000L
    }
}

/** Ties place + config together so callers can ask for "today" and "what's next" from one spot. */
class PrayerSchedule(
    private val point: GeoPoint,
    val zone: TimeZone,
    private val config: CalculationConfig,
) {
    fun localDate(now: Instant): LocalDate = now.toLocalDateTime(zone).date

    fun day(date: LocalDate): PrayerDay = PrayerTimesCalculator.calculate(point, date, zone, config)

    /** Days starting with the local "today" of [now]; enough to always find a future time. */
    fun days(now: Instant, count: Int): List<PrayerDay> {
        val today = localDate(now)
        return (0 until count).map { day(today.plus(DatePeriod(days = it))) }
    }

    /** The first displayed time (sunrise included) strictly after [now]. */
    fun next(now: Instant): NextPrayer = days(now, 2).firstNotNullOf { day ->
        Prayer.entries.firstOrNull { day[it] > now }?.let { NextPrayer(it, day[it]) }
    }

    /** The latest displayed time at or before [now]: where the current period started. */
    fun previous(now: Instant): NextPrayer {
        val today = localDate(now)
        return listOf(day(today.minus(DatePeriod(days = 1))), day(today))
            .flatMap { d -> Prayer.entries.map { NextPrayer(it, d[it]) } }
            .last { it.at <= now }
    }

    /** Of yesterday's, today's and tomorrow's [prayer] (minus [offset]), the one nearest [now]. */
    fun closestOccurrence(prayer: Prayer, now: Instant, offset: Duration = Duration.ZERO): Instant {
        val yesterday = localDate(now).minus(DatePeriod(days = 1))
        return (0..2).map { day(yesterday.plus(DatePeriod(days = it)))[prayer] - offset }
            .minBy { (it - now).absoluteValue }
    }

    /** The next occurrence of [prayer] after [now] (today's if still ahead, else tomorrow's). */
    fun nextOccurrence(prayer: Prayer, now: Instant, offset: Duration = Duration.ZERO): Instant =
        days(now, 3).map { it[prayer] - offset }.first { it > now }
}
