package com.gasstation

import android.app.Application
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class SystemBarRecreationTest {
    @Test
    @Config(qualifiers = "notnight")
    fun `day content replaces an inherited dark splash appearance`() {
        assertRestoredAppearance(darkIcons = true)
    }

    @Test
    @Config(qualifiers = "night")
    fun `night content replaces an inherited light splash appearance`() {
        assertRestoredAppearance(darkIcons = false)
    }

    @Suppress("DEPRECATION")
    private fun assertRestoredAppearance(darkIcons: Boolean) {
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            val window = activity.window
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.isAppearanceLightStatusBars = !darkIcons
            bars.isAppearanceLightNavigationBars = !darkIcons
            window.statusBarColor = Color.YELLOW
            window.navigationBarColor = Color.YELLOW

            activity.applySystemBars()

            assertEquals(darkIcons, bars.isAppearanceLightStatusBars)
            assertEquals(darkIcons, bars.isAppearanceLightNavigationBars)
            assertEquals(Color.TRANSPARENT, window.statusBarColor)
            assertEquals(Color.TRANSPARENT, window.navigationBarColor)
        }
    }
}
