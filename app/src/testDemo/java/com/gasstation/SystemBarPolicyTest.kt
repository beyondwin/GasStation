package com.gasstation

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import com.gasstation.core.designsystem.ColorBlack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
class SystemBarPolicyTest {
    @Test
    @Config(qualifiers = "notnight")
    fun `light screens use dark icons over the visible content`() {
        assertBarAppearance(darkIcons = true)
    }

    @Test
    @Config(qualifiers = "night")
    fun `night screens use light icons over the visible content`() {
        assertBarAppearance(darkIcons = false)
    }

    @Test
    @Config(sdk = [24], qualifiers = "notnight")
    fun `android 7 keeps white navigation buttons on a dark background`() {
        assertBarAppearance(darkIcons = true, darkNavigationIcons = false, navigationScrim = ColorBlack.toArgb())
    }

    @Suppress("DEPRECATION")
    private fun assertBarAppearance(
        darkIcons: Boolean,
        darkNavigationIcons: Boolean = darkIcons,
        navigationScrim: Int = Color.TRANSPARENT,
    ) {
        Robolectric.buildActivity(ComponentActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.applySystemBars()
            val window = activity.window
            val insets = WindowCompat.getInsetsController(window, window.decorView)
            assertEquals(darkIcons, insets.isAppearanceLightStatusBars)
            assertEquals(darkNavigationIcons, insets.isAppearanceLightNavigationBars)
            assertEquals(Color.TRANSPARENT, window.statusBarColor)
            assertEquals(navigationScrim, window.navigationBarColor)
        }
    }

    @Test
    fun `only the app activity sets up system bars`() {
        val activity = projectFile("app/src/main/java/com/gasstation/MainActivity.kt").readText()
        val theme = projectFile("core/designsystem/src/main/kotlin/com/gasstation/core/designsystem/Theme.kt").readText()

        assertTrue(activity.contains("applySystemBars()\n        super.onCreate"))
        assertFalse(theme.contains("statusBarColor"))
        assertFalse(theme.contains("enableEdgeToEdge("))
    }

    private fun projectFile(path: String): File {
        val workingDirectory = File(requireNotNull(System.getProperty("user.dir"))).absoluteFile
        return generateSequence(workingDirectory) { it.parentFile }
            .map { File(it, path) }
            .firstOrNull(File::exists)
            ?: error("Could not find project file: $path from $workingDirectory")
    }
}
