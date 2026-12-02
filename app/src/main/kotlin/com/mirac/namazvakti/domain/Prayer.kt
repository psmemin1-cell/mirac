package com.mirac.namazvakti.domain

/**
 * The six daily times shown on screen. [FAJR] (İmsak) opens and [SUNRISE] (Güneş) closes the
 * Sabah prayer window; both are shown separately and each can have its own reminder.
 */
enum class Prayer {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;

    /** Every time can remind; Güneş does so to warn that the Sabah window is closing. */
    val hasReminder: Boolean get() = true

    /** Stable key used in DataStore and channel ids; never derived from [name] refactors. */
    val key: String
        get() = when (this) {
            FAJR -> "fajr"
            SUNRISE -> "sunrise"
            DHUHR -> "dhuhr"
            ASR -> "asr"
            MAGHRIB -> "maghrib"
            ISHA -> "isha"
        }

    companion object {
        val reminderPrayers: List<Prayer> = entries.filter { it.hasReminder }
    }
}
