package com.mirac.namazvakti.data

import com.mirac.namazvakti.domain.AsrSchool
import com.mirac.namazvakti.domain.CalcMethod
import com.mirac.namazvakti.domain.Prayer
import com.mirac.namazvakti.tempSettings
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SettingsRepositoryTest {
    @Test
    fun `defaults`() = runBlocking {
        val s = tempSettings().current()
        assertEquals(CalcMethod.DIYANET, s.calculation.method)
        assertEquals(AsrSchool.STANDARD, s.calculation.asrSchool)
        assertEquals(0, s.preMinutes(Prayer.SUNRISE))
        assertEquals(false, s.reminder(Prayer.SUNRISE).atTimeEnabled)
        assertEquals(15, s.preMinutes(Prayer.DHUHR))
        assertEquals(true, s.countdownEnabled)
        assertEquals(CountdownStyle.LARGE, s.countdownStyle)
        assertEquals(null, s.location)
    }

    @Test
    fun `round trip`() = runBlocking {
        val repo = tempSettings()
        val loc = SavedLocation(LocationMode.MANUAL, "Erzurum", 39.9, 41.27, "Europe/Istanbul")
        repo.update {
            it.copy(
                location = loc,
                calculation = it.calculation.copy(method = CalcMethod.MWL, adjustments = mapOf(Prayer.ISHA to -4)),
                defaultPreMinutes = 20,
                reminders = mapOf(Prayer.ASR to ReminderConfig(preEnabled = true, atTimeEnabled = false, preMinutesOverride = 0)),
                use24h = false,
                theme = ThemeMode.DARK,
                countdownStyle = CountdownStyle.LIVE,
            )
        }
        val s = repo.current()
        assertEquals(loc, s.location)
        assertEquals(CountdownStyle.LIVE, s.countdownStyle)
        assertEquals(CalcMethod.MWL, s.calculation.method)
        assertEquals(-4, s.calculation.adjustment(Prayer.ISHA))
        assertEquals(0, s.preMinutes(Prayer.ASR))
        assertEquals(20, s.preMinutes(Prayer.MAGHRIB))
        assertEquals(false, s.reminder(Prayer.ASR).atTimeEnabled)
        assertEquals(ThemeMode.DARK, s.theme)
    }
}
