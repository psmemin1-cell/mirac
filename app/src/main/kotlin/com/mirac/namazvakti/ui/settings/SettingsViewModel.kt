package com.mirac.namazvakti.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mirac.namazvakti.AppContainer
import com.mirac.namazvakti.data.ReminderConfig
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.CalculationConfig
import com.mirac.namazvakti.domain.Prayer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Writes go straight to [com.mirac.namazvakti.data.SettingsRepository]; the app-level collector
 * reschedules alarms on each write, so changes apply without reopening the app.
 */
class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<Settings?> =
        container.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { container.settings.update(transform) }
    }

    fun updateCalc(transform: (CalculationConfig) -> CalculationConfig) =
        update { it.copy(calculation = transform(it.calculation)) }

    fun setAdjustment(prayer: Prayer, minutes: Int) = updateCalc {
        val v = minutes.coerceIn(CalculationConfig.MIN_ADJUST, CalculationConfig.MAX_ADJUST)
        it.copy(adjustments = it.adjustments + (prayer to v))
    }

    fun updateReminder(prayer: Prayer, transform: (ReminderConfig) -> ReminderConfig) = update {
        it.copy(reminders = it.reminders + (prayer to transform(it.reminder(prayer))))
    }
}
