package com.mirac.namazvakti.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * Pure function from (place, local date, zone, config) to [PrayerDay]. Deliberately free of
 * Android types and of any cache: computing a day takes microseconds, while a cache could only
 * ever serve stale data after a DST, zone or settings change.
 */
object PrayerTimesCalculator {

    fun calculate(point: GeoPoint, date: LocalDate, zone: TimeZone, config: CalculationConfig): PrayerDay {
        val coordinates = Coordinates(point.latitude, point.longitude)
        val params = parameters(config, coordinates)
        // adhan works on the civil date; times come back as absolute instants, so the zone is only
        // needed later to display them and to decide which civil date "today" is.
        val pt = PrayerTimes(coordinates, DateComponents(date.year, date.month.ordinal + 1, date.day), params)
        val times = mapOf(
            Prayer.FAJR to pt.fajr,
            Prayer.SUNRISE to pt.sunrise,
            Prayer.DHUHR to pt.dhuhr,
            Prayer.ASR to pt.asr,
            Prayer.MAGHRIB to pt.maghrib,
            Prayer.ISHA to pt.isha,
        )
        return PrayerDay(date, zone, times)
    }

    internal fun parameters(config: CalculationConfig, coordinates: Coordinates): CalculationParameters {
        val base = when (config.method) {
            CalcMethod.DIYANET -> CalculationMethod.TURKEY
            CalcMethod.MWL -> CalculationMethod.MUSLIM_WORLD_LEAGUE
            CalcMethod.ISNA -> CalculationMethod.NORTH_AMERICA
            CalcMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
            CalcMethod.EGYPT -> CalculationMethod.EGYPTIAN
            CalcMethod.KARACHI -> CalculationMethod.KARACHI
        }.parameters
        val rule = when (config.highLatitude) {
            HighLatitude.AUTO -> HighLatitudeRule.recommendedFor(coordinates)
            HighLatitude.MIDDLE_OF_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitude.SEVENTH_OF_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
        }
        return base.copy(
            madhab = if (config.asrSchool == AsrSchool.HANAFI) Madhab.HANAFI else Madhab.SHAFI,
            highLatitudeRule = rule,
            prayerAdjustments = PrayerAdjustments(
                fajr = config.adjustment(Prayer.FAJR),
                sunrise = config.adjustment(Prayer.SUNRISE),
                dhuhr = config.adjustment(Prayer.DHUHR),
                asr = config.adjustment(Prayer.ASR),
                maghrib = config.adjustment(Prayer.MAGHRIB),
                isha = config.adjustment(Prayer.ISHA),
            ),
        )
    }
}
