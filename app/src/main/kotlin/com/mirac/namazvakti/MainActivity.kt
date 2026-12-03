package com.mirac.namazvakti

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.data.ThemeMode
import com.mirac.namazvakti.schedule.PlatformAlarmSink
import com.mirac.namazvakti.ui.home.HomeScreen
import com.mirac.namazvakti.ui.home.HomeViewModel
import com.mirac.namazvakti.ui.location.CityPickerScreen
import com.mirac.namazvakti.ui.location.LocationSetupScreen
import com.mirac.namazvakti.ui.settings.AboutScreen
import com.mirac.namazvakti.ui.settings.Reliability
import com.mirac.namazvakti.ui.settings.ReliabilityScreen
import com.mirac.namazvakti.ui.settings.SettingsScreen
import com.mirac.namazvakti.ui.settings.SettingsViewModel
import com.mirac.namazvakti.ui.theme.AppTheme
import kotlinx.coroutines.launch

private enum class Screen { HOME, SETTINGS, ADJUSTMENTS, RELIABILITY, ABOUT, LOCATION, CITY_PICKER }

class MainActivity : ComponentActivity() {

    private val container get() = App.container(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every screen starts with the dark teal bar, so status bar icons stay light.
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val s = settings
            AppTheme(s?.theme ?: ThemeMode.SYSTEM) {
                // Surface (not a plain Box) so LocalContentColor follows the theme in dark mode.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (s != null) AppRoot(container, s)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Every open recomputes times and re-arms alarms: the cheapest possible staleness fix.
        lifecycleScope.launch {
            container.location.refreshIfAuto()
            container.scheduler.rescheduleAll()
        }
    }
}

@Composable
private fun AppRoot(container: AppContainer, settings: Settings) {
    val stack = remember { mutableStateListOf(Screen.HOME) }
    fun push(s: Screen) = stack.add(s)
    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    if (settings.location == null) {
        // First run: nothing else is meaningful until there is a place.
        FirstRun(container, settings)
        return
    }
    BackHandler(enabled = stack.size > 1) { pop() }

    when (stack.last()) {
        Screen.HOME -> Home(container, settings, onNavigate = ::push)
        Screen.SETTINGS, Screen.ADJUSTMENTS -> {
            val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(container) } })
            SettingsScreen(
                vm,
                settings,
                scrollToAdjustments = stack.last() == Screen.ADJUSTMENTS,
                onBack = ::pop,
                onOpenLocation = { push(Screen.LOCATION) },
                onOpenReliability = { push(Screen.RELIABILITY) },
                onOpenAbout = { push(Screen.ABOUT) },
            )
        }
        Screen.RELIABILITY -> ReliabilityScreen(onBack = ::pop)
        Screen.ABOUT -> AboutScreen(settings, onBack = ::pop)
        Screen.LOCATION -> LocationSetupScreen(
            container,
            settings,
            onBack = ::pop,
            onPickCity = { push(Screen.CITY_PICKER) },
            onDone = ::pop,
        )
        Screen.CITY_PICKER -> CityPickerScreen(container, onBack = ::pop) {
            // Back to wherever the location flow was opened from.
            while (stack.size > 1 && stack.last() in setOf(Screen.CITY_PICKER, Screen.LOCATION)) pop()
        }
    }
}

@Composable
private fun FirstRun(container: AppContainer, settings: Settings) {
    var picking by remember { mutableIntStateOf(0) }
    BackHandler(enabled = picking == 1) { picking = 0 }
    if (picking == 1) {
        CityPickerScreen(container, onBack = { picking = 0 }, onDone = { picking = 0 })
    } else {
        LocationSetupScreen(container, settings, onBack = null, onPickCity = { picking = 1 }, onDone = {})
    }
}

@Composable
private fun Home(container: AppContainer, settings: Settings, onNavigate: (Screen) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val dark = com.mirac.namazvakti.ui.theme.isDark(settings.theme)
    var exactMissing by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        exactMissing = !PlatformAlarmSink(context).canScheduleExact()
        onPauseOrDispose { }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        scope.launch { container.scheduler.rescheduleAll() }
    }
    LaunchedEffect(Unit) {
        // Asked once; afterwards the reliability screen shows the state and links to settings.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !settings.notificationPermissionAsked) {
            container.settings.update { it.copy(notificationPermissionAsked = true) }
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    HomeScreen(
        state = state,
        exactAlarmMissing = exactMissing,
        onToggleReminder = vm::toggleReminder,
        onToggleTheme = {
            val next = if (dark) ThemeMode.LIGHT else ThemeMode.DARK
            scope.launch { container.settings.update { it.copy(theme = next) } }
        },
        onOpenReliability = { onNavigate(Screen.RELIABILITY) },
        onOpenSettings = { onNavigate(Screen.SETTINGS) },
        onOpenLocation = { onNavigate(Screen.LOCATION) },
        onFixExactAlarm = { Reliability.requestExactAlarm(context) },
        onOpenAdjustments = { onNavigate(Screen.ADJUSTMENTS) },
    )
}
