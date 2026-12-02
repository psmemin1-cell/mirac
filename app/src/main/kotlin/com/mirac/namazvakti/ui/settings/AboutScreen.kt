package com.mirac.namazvakti.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mirac.namazvakti.R
import com.mirac.namazvakti.data.Settings
import com.mirac.namazvakti.domain.AsrSchool
import com.mirac.namazvakti.domain.CalcMethod
import com.mirac.namazvakti.ui.common.BackTopBar
import com.mirac.namazvakti.ui.common.SectionHeader

@Composable
fun AboutScreen(settings: Settings, onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember { appVersion(context) }
    Scaffold(topBar = { BackTopBar(stringResource(R.string.about_title), onBack) }) { p ->
        Column(Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Adaptive icons can't go through painterResource; draw its two layers instead.
                Image(
                    painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colorResource(R.color.launcher_background)),
                )
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.about_version, version.name, version.code),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.about_tagline),
                    Modifier.padding(horizontal = 32.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SectionHeader(stringResource(R.string.about_features))
            stringArrayResource(R.array.about_feature_list).forEach { Bullet(it) }

            SectionHeader(stringResource(R.string.about_current_calc))
            InfoRow(stringResource(R.string.calc_method), methodLabel(settings.calculation.method))
            InfoRow(
                stringResource(R.string.calc_asr),
                stringResource(
                    if (settings.calculation.asrSchool == AsrSchool.HANAFI) R.string.asr_hanafi else R.string.asr_shafi,
                ),
            )
            Body(stringResource(R.string.about_calc_note))

            SectionHeader(stringResource(R.string.about_privacy))
            Body(stringResource(R.string.about_privacy_text))

            SectionHeader(stringResource(R.string.about_sources))
            Body(stringResource(R.string.about_sources_text))

            SectionHeader(stringResource(R.string.about_device))
            InfoRow(stringResource(R.string.about_android), "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            InfoRow(stringResource(R.string.about_device_model), "${Build.MANUFACTURER} ${Build.MODEL}")
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun methodLabel(m: CalcMethod): String = stringResource(
    when (m) {
        CalcMethod.DIYANET -> R.string.method_diyanet
        CalcMethod.MWL -> R.string.method_mwl
        CalcMethod.ISNA -> R.string.method_isna
        CalcMethod.UMM_AL_QURA -> R.string.method_umm_al_qura
        CalcMethod.EGYPT -> R.string.method_egypt
        CalcMethod.KARACHI -> R.string.method_karachi
    },
)

@Composable
private fun Bullet(text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Body(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
