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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.mirac.namazvakti.quran.QuranText
import com.mirac.namazvakti.ui.quran.HistoryScreen
import com.mirac.namazvakti.ui.quran.QuranHomeActions
import com.mirac.namazvakti.ui.quran.QuranHomeScreen
import com.mirac.namazvakti.ui.quran.ReaderActions
import com.mirac.namazvakti.ui.quran.ReaderScreen
import com.mirac.namazvakti.ui.quran.SurahListScreen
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
import com.mirac.namazvakti.data.ColorPalette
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

private enum class Screen { HOME, SETTINGS, RELIABILITY, ABOUT, LOCATION, CITY_PICKER, READER, HISTORY, SURAHS }

/** Where the reader opens: for a hatim (its sessions and bookmarks) or free reading (null). */
private data class ReaderArgs(val hatimId: Long?, val page: Int)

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
            AppTheme(s?.theme ?: ThemeMode.SYSTEM, s?.palette ?: ColorPalette.TEAL) {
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
    var reader by remember { mutableStateOf(ReaderArgs(null, 1)) }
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
    val quran by container.quran.data.collectAsStateWithLifecycle(initialValue = null)
    val q = quran ?: return
    val quranText by produceState<QuranText?>(null) { value = container.quranText.text() }
    fun openReader(hatimId: Long?, page: Int) {
        reader = ReaderArgs(hatimId, page)
        container.scope.launch { container.quran.updatePrefs { it.copy(lastHatimId = hatimId) } }
        push(Screen.READER)
    }

    when (stack.last()) {
        Screen.HOME -> Tabs(container, q.prefs.tab) { tab ->
            if (tab == 0) {
                Home(container, settings, onNavigate = ::push)
            } else {
                QuranHomeScreen(q, quranText, quranActions(container, ::openReader, ::push))
            }
        }
        Screen.READER -> ReaderScreen(quranText, q, reader.hatimId, reader.page, readerActions(container, reader.hatimId, ::pop))
        Screen.HISTORY -> HistoryScreen(q, settings.use24h, onBack = ::pop) { start ->
            container.scope.launch { container.quran.deleteSession(start) }
        }
        Screen.SURAHS -> SurahListScreen(quranText, onBack = ::pop) { page ->
            pop()
            openReader(null, page)
        }
        Screen.SETTINGS -> {
            val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(container) } })
            SettingsScreen(
                vm,
                settings,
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

/** The two root tabs. The choice is saved, so the app reopens on the tab last used. */
@Composable
private fun Tabs(container: AppContainer, tab: Int, content: @Composable (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        // The bar below takes the navigation-bar inset, so the tab content must not add it again.
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) { content(tab) }
        // A slimmer bar than Material's 80 dp one, so the prayer screen keeps its countdown in view.
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .navigationBarsPadding()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(0, R.drawable.ic_clock, R.string.tab_prayer),
                Triple(1, R.drawable.ic_book, R.string.tab_quran),
            ).forEach { (i, icon, label) ->
                val selected = tab == i
                val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected, role = Role.Tab) {
                            container.scope.launch { container.quran.updatePrefs { it.copy(tab = i) } }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .padding(horizontal = 20.dp, vertical = 3.dp),
                    ) {
                        Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp), tint = color)
                    }
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = color,
                    )
                }
            }
        }
    }
}

private fun quranActions(container: AppContainer, open: (Long?, Int) -> Unit, push: (Screen) -> Unit) = object : QuranHomeActions {
    private val store = container.quran
    private fun io(block: suspend () -> Unit) {
        container.scope.launch { block() }
    }

    override fun openReader(hatimId: Long?, page: Int) = open(hatimId, page)
    override fun openHistory() {
        push(Screen.HISTORY)
    }
    override fun openSurahs() {
        push(Screen.SURAHS)
    }
    override fun addHatim(name: String, color: Int, label: String) = io {
        store.addHatim(name, color, label, System.currentTimeMillis())
    }
    override fun editHatim(id: Long, name: String, color: Int, label: String) = io {
        store.updateHatim(id) { it.copy(name = name.trim(), color = color, label = label.trim()) }
    }
    override fun setCompleted(id: Long, completed: Boolean) = io {
        store.updateHatim(id) {
            if (completed) it.copy(completedAt = System.currentTimeMillis()) else it.copy(completedAt = null, page = 1, ayah = 0)
        }
    }
    override fun deleteHatim(id: Long) = io { store.deleteHatim(id) }
}

private fun readerActions(container: AppContainer, hatimId: Long?, back: () -> Unit): ReaderActions {
    val store = container.quran
    fun io(block: suspend () -> Unit) {
        container.scope.launch { block() }
    }
    return ReaderActions(
        back = back,
        pageSettled = { page -> if (hatimId == null) io { store.updatePrefs { it.copy(lastPage = page) } } },
        bookmark = { id, page, ayah -> io { store.setBookmark(id, page, ayah, System.currentTimeMillis()) } },
        createAndBookmark = { page, ayah ->
            io {
                val now = System.currentTimeMillis()
                val name = container.appContext.getString(R.string.quran_hatim_default_name, 1)
                val id = store.addHatim(name, 0, "", now)
                store.setBookmark(id, page, ayah, now)
            }
        },
        session = { s -> io { store.addSession(s) } },
        prefs = { t -> io { store.updatePrefs(t) } },
    )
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
    )
}
