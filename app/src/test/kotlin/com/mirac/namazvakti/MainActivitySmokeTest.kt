package com.mirac.namazvakti

import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import com.mirac.namazvakti.data.LocationMode
import com.mirac.namazvakti.data.SavedLocation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

/** Boots the real App + MainActivity: catches crashes in wiring, DataStore and first composition. */
@RunWith(RobolectricTestRunner::class)
@Config(application = App::class)
class MainActivitySmokeTest {

    @Test
    fun `first run and home render without crashing`() {
        val app = ApplicationProvider.getApplicationContext<App>()
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            shadowOf(Looper.getMainLooper()).idle()
            assertNotNull(controller.get().window.decorView)
        }
        runBlocking {
            app.container.settings.update {
                it.copy(location = SavedLocation(LocationMode.MANUAL, "İstanbul", 41.0082, 28.9784, "Europe/Istanbul"))
            }
        }
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            shadowOf(Looper.getMainLooper()).idle()
            val root = controller.get().window.decorView as ViewGroup
            assertNotNull(findCompose(root))
        }
    }

    private fun findCompose(v: View): View? {
        if (v.javaClass.name.contains("ComposeView") || v.javaClass.name.contains("AndroidComposeView")) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) findCompose(v.getChildAt(i))?.let { return it }
        return null
    }
}
