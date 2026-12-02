package com.mirac.namazvakti.domain

enum class CalcMethod { DIYANET, MWL, ISNA, UMM_AL_QURA, EGYPT, KARACHI }

/**
 * [HANAFI] is asr-ı sani (shadow = 2× object + noon shadow) and the default by product decision.
 * [STANDARD] is asr-ı evvel (1×), the value Diyanet prints as "İkindi"; ~30–45 min earlier.
 */
enum class AsrSchool { STANDARD, HANAFI }

enum class HighLatitude { AUTO, MIDDLE_OF_NIGHT, SEVENTH_OF_NIGHT }

/** Everything that influences the computed times, apart from place and date. */
data class CalculationConfig(
    val method: CalcMethod = CalcMethod.DIYANET,
    val asrSchool: AsrSchool = AsrSchool.HANAFI,
    val highLatitude: HighLatitude = HighLatitude.AUTO,
    /** Per-time manual correction in minutes, clamped to [MIN_ADJUST]..[MAX_ADJUST]. */
    val adjustments: Map<Prayer, Int> = emptyMap(),
) {
    fun adjustment(prayer: Prayer): Int = (adjustments[prayer] ?: 0).coerceIn(MIN_ADJUST, MAX_ADJUST)

    companion object {
        const val MIN_ADJUST = -30
        const val MAX_ADJUST = 30
    }
}

data class GeoPoint(val latitude: Double, val longitude: Double)
