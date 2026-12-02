package com.mirac.namazvakti.ui.common

import androidx.annotation.StringRes
import com.mirac.namazvakti.R
import com.mirac.namazvakti.domain.Prayer

/** Label in the six-row time list: İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı. */
@StringRes
fun Prayer.timeLabel(): Int = when (this) {
    Prayer.FAJR -> R.string.time_fajr
    Prayer.SUNRISE -> R.string.time_sunrise
    Prayer.DHUHR -> R.string.time_dhuhr
    Prayer.ASR -> R.string.time_asr
    Prayer.MAGHRIB -> R.string.time_maghrib
    Prayer.ISHA -> R.string.time_isha
}

/** Label used for reminders: Sabah (İmsak), Güneş doğuşu, Öğle, İkindi, Akşam, Yatsı. */
@StringRes
fun Prayer.prayerLabel(): Int = when (this) {
    Prayer.FAJR -> R.string.prayer_fajr
    Prayer.SUNRISE -> R.string.prayer_sunrise
    else -> timeLabel()
}
