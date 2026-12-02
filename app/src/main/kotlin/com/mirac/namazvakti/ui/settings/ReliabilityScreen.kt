package com.mirac.namazvakti.ui.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mirac.namazvakti.R
import com.mirac.namazvakti.notify.NotificationChannels
import com.mirac.namazvakti.notify.canPostNotifications
import com.mirac.namazvakti.schedule.PlatformAlarmSink

/** One system setting that can make reminders silently fail, with how to fix it. */
data class ReliabilityCheck(val title: Int, val ok: Boolean, val detail: Int, val fix: (Context) -> Unit)

object Reliability {
    fun checks(context: Context): List<ReliabilityCheck> {
        val nm = context.getSystemService(NotificationManager::class.java)
        val pm = context.getSystemService(PowerManager::class.java)
        return listOf(
            ReliabilityCheck(
                R.string.rel_notifications,
                context.canPostNotifications(),
                R.string.rel_notifications_detail,
                ::openAppNotificationSettings,
            ),
            ReliabilityCheck(
                R.string.rel_channels,
                NotificationChannels.blocked(context).isEmpty(),
                R.string.rel_channels_detail,
                ::openAppNotificationSettings,
            ),
            ReliabilityCheck(
                R.string.rel_exact_alarm,
                PlatformAlarmSink(context).canScheduleExact(),
                R.string.rel_exact_alarm_detail,
                ::requestExactAlarm,
            ),
            ReliabilityCheck(
                R.string.rel_battery,
                pm.isIgnoringBatteryOptimizations(context.packageName),
                R.string.rel_battery_detail,
            ) { it.startSafely(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
            ReliabilityCheck(
                R.string.rel_dnd,
                nm.currentInterruptionFilter <= NotificationManager.INTERRUPTION_FILTER_ALL,
                R.string.rel_dnd_detail,
            ) { it.startSafely(Intent(AndroidSettings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)) },
        )
    }

    fun requestExactAlarm(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.startSafely(
                Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    .setData(Uri.fromParts("package", context.packageName, null)),
            )
        }
    }

    private fun openAppNotificationSettings(context: Context) {
        context.startSafely(
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
}

/** OEM builds sometimes lack a settings screen; fall back to the app's details page. */
internal fun Context.startSafely(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.fromParts("package", packageName, null)),
        )
    }
}

@Composable
fun ReliabilityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    // Re-check whenever the user comes back from a system settings screen.
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val checks = remember(refresh) { Reliability.checks(context) }
    Scaffold(topBar = { com.mirac.namazvakti.ui.common.BackTopBar(stringResource(R.string.reliability_title), onBack) }) { p ->
        Column(Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.reliability_intro),
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            checks.forEach { c -> CheckRow(c) { c.fix(context) } }
        }
    }
}

@Composable
private fun CheckRow(check: ReliabilityCheck, onFix: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).background(if (check.ok) OK_GREEN else MaterialTheme.colorScheme.error, CircleShape))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(stringResource(check.title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(if (check.ok) R.string.rel_ok else check.detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onFix) { Text(stringResource(if (check.ok) R.string.action_open else R.string.action_fix)) }
    }
}

private val OK_GREEN = Color(0xFF2E9D57)
