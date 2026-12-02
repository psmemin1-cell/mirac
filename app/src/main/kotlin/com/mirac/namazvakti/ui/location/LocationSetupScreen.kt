package com.mirac.namazvakti.ui.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.AppContainer
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.ui.common.BackTopBar
import kotlinx.coroutines.launch

/**
 * First-run and "change location" screen: two equally weighted choices. Choosing a city never
 * asks for any permission, and a denied location request is never repeated.
 */
@Composable
fun LocationSetupScreen(
    container: AppContainer,
    settings: Settings,
    onBack: (() -> Unit)?,
    onPickCity: () -> Unit,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun locate() {
        busy = true
        failed = false
        scope.launch {
            val saved = container.location.locateAndSave()
            busy = false
            if (saved != null) onDone() else failed = true
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { container.settings.update { it.copy(locationPermissionAsked = true) } }
        if (granted) locate() else onPickCity()
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (onBack != null) BackTopBar(stringResource(R.string.location_title), onBack)
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.location_heading), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.location_explain),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            settings.location?.let {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.location_current, it.label), style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(32.dp))
            // Identical style on purpose: picking a city is not a lesser option.
            FilledTonalButton(
                onClick = {
                    when {
                        container.location.hasPermission() -> locate()
                        settings.locationPermissionAsked -> onPickCity()
                        else -> launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.location_use_mine)) }
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onPickCity, enabled = !busy, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.location_pick_city))
            }
            Spacer(Modifier.height(24.dp))
            if (busy) CircularProgressIndicator()
            if (failed) {
                Text(
                    stringResource(R.string.location_failed),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
