package com.mirac.namazvakti.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat

/** Read from the installed package, so it always matches what the user actually runs. */
data class AppVersion(val name: String, val code: Long)

fun appVersion(context: Context): AppVersion {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    return AppVersion(info.versionName.orEmpty(), PackageInfoCompat.getLongVersionCode(info))
}
