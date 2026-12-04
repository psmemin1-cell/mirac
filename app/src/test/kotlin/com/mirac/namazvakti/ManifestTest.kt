package com.mirac.namazvakti

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    @Test
    fun `permission set is exactly the allowed six`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
        val system = info.requestedPermissions.orEmpty().filter { it.startsWith("android.permission.") }.toSet()
        assertEquals(
            setOf(
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.SCHEDULE_EXACT_ALARM",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.VIBRATE",
                "android.permission.POST_PROMOTED_NOTIFICATIONS",
            ),
            system,
        )
    }
}
