package com.mirac.namazvakti.domain

/**
 * The six daily times shown on screen. [FAJR] is labelled "İmsak" on the time list and "Sabah"
 * as a prayer; [SUNRISE] is shown but never gets a reminder.
 */
enum class Prayer {
    FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA;

    val hasReminder: Boolean get() = this != SUNRISE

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
