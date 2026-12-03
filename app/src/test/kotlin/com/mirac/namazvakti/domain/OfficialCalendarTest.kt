package com.mirac.namazvakti.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

/**
 * Acceptance check: Diyanet method vs. the official calendar, ±3 minutes.
 *
 * Reference rows live in src/test/resources/diyanet_reference.csv and must be copied by hand
 * from namazvakitleri.diyanet.gov.tr (the build machine has no internet by design, and the
 * values must not be guessed). Every deviation is printed so it can be reported even on pass.
 */
class OfficialCalendarTest {

    @Test
    fun `within three minutes of official calendar`() {
        val rows = javaClass.getResource("/diyanet_reference.csv")!!.readText().lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        assumeTrue(rows.isNotEmpty(), "diyanet_reference.csv has no rows yet; see docs/TESTING.md")
        val failures = mutableListOf<String>()
        for (row in rows) {
            val cols = row.split(',').map { it.trim() }
            val place = when (cols[0]) {
                "IST" -> TestPlaces.ISTANBUL
                "ERZ" -> TestPlaces.ERZURUM
                "BER" -> TestPlaces.BERLIN
                "ANK_GOLBASI" -> TestPlaces.ANKARA_GOLBASI
                else -> error("unknown city ${cols[0]}")
            }
            val date = LocalDate.parse(cols[1])
            // The official İkindi column is asr-ı evvel, so compare with that, not the Hanafi default.
            val config = CalculationConfig(asrSchool = AsrSchool.STANDARD)
            val day = PrayerTimesCalculator.calculate(place.first, date, place.second, config)
            Prayer.entries.forEachIndexed { i, p ->
                val official = LocalTime.parse(cols[2 + i])
                val ours = day[p].toLocalDateTime(place.second).time
                val diff = (ours.toSecondOfDay() - official.toSecondOfDay()) / 60
                println("DEVIATION ${cols[0]} $date $p ours=$ours official=$official diff=${diff}min")
                if (kotlin.math.abs(diff) > 3) failures += "${cols[0]} $date $p: $diff min"
            }
        }
        assertTrue(failures.isEmpty(), "Over 3 min: $failures")
    }
}
