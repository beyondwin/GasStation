package com.gasstation

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.VectorDrawable
import android.os.Build
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.core.splashscreen.R as SplashScreenR

@RunWith(RobolectricTestRunner::class)
class SplashThemeResourceTest {
    @Test
    @Config(sdk = [24], application = android.app.Application::class)
    @Suppress("DEPRECATION")
    fun `legacy splash keeps white navigation buttons on ink`() {
        assertThemeResource(
            launcherThemedContext(),
            android.R.attr.navigationBarColor,
            R.color.ic_launcher_foreground_fill,
        )
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.O_MR1)
    @Config(sdk = [30, 31], application = android.app.Application::class)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `splash uses dark system icons over yellow`() {
        val theme = launcherThemedContext().theme
        for (attribute in listOf(android.R.attr.windowLightStatusBar, android.R.attr.windowLightNavigationBar)) {
            val value = TypedValue()
            assertTrue(theme.resolveAttribute(attribute, value, true))
            assertTrue(value.data != 0)
        }
    }

    @Test
    @Config(sdk = [30, 31], application = android.app.Application::class)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `splash uses a static drop and wordmark within the system mask`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawable = context.getDrawable(R.drawable.ic_splash_foreground)

        require(drawable is VectorDrawable)
        val density = context.resources.displayMetrics.density
        assertEquals(192f, drawable.intrinsicWidth / density, 1f)
        assertEquals(192f, drawable.intrinsicHeight / density, 1f)
        for (size in listOf(144, 192, 288)) {
            val bitmap = createBitmap(size, size)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(bitmap))
            var dropPixels = 0
            var letteringPixels = 0
            for (y in 0 until size) {
                for (x in 0 until size) {
                    if (Color.alpha(bitmap[x, y]) == 0) continue
                    val dx = x - size / 2
                    val dy = y - size / 2
                    assertTrue(dx * dx + dy * dy < size * size / 9)
                    if (y < size * 5 / 8) dropPixels++ else letteringPixels++
                }
            }
            assertTrue(dropPixels > size)
            assertTrue(letteringPixels > size)
        }
    }

    @Test
    @Config(sdk = [30], application = android.app.Application::class)
    fun `pre android 12 launcher resolves branded compat splash and post theme`() {
        val themedContext = launcherThemedContext()

        assertThemeResource(
            themedContext,
            SplashScreenR.attr.windowSplashScreenBackground,
            R.color.ic_launcher_background,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.windowSplashScreenAnimatedIcon,
            R.drawable.ic_splash_foreground,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.postSplashScreenTheme,
            R.style.Theme_GasStation,
        )
    }

    @Test
    @Config(
        sdk = [30],
        qualifiers = "night",
        application = android.app.Application::class,
    )
    fun `pre android 12 night mode keeps brand constant splash colors`() {
        val themedContext = launcherThemedContext()

        assertThemeResource(
            themedContext,
            SplashScreenR.attr.windowSplashScreenBackground,
            R.color.ic_launcher_background,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.windowSplashScreenAnimatedIcon,
            R.drawable.ic_splash_foreground,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.postSplashScreenTheme,
            R.style.Theme_GasStation,
        )
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.S)
    @Config(sdk = [31], application = android.app.Application::class)
    fun `android 12 launcher resolves framework splash and post theme`() {
        val themedContext = launcherThemedContext()

        assertThemeResource(
            themedContext,
            android.R.attr.windowSplashScreenBackground,
            R.color.ic_launcher_background,
        )
        assertThemeResource(
            themedContext,
            android.R.attr.windowSplashScreenAnimatedIcon,
            R.drawable.ic_splash_foreground,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.postSplashScreenTheme,
            R.style.Theme_GasStation,
        )
    }

    @Test
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.S)
    @Config(
        sdk = [31],
        qualifiers = "night",
        application = android.app.Application::class,
    )
    fun `android 12 night mode keeps brand constant splash resources`() {
        val themedContext = launcherThemedContext()

        assertThemeResource(
            themedContext,
            android.R.attr.windowSplashScreenBackground,
            R.color.ic_launcher_background,
        )
        assertThemeResource(
            themedContext,
            android.R.attr.windowSplashScreenAnimatedIcon,
            R.drawable.ic_splash_foreground,
        )
        assertThemeResource(
            themedContext,
            SplashScreenR.attr.postSplashScreenTheme,
            R.style.Theme_GasStation,
        )
    }

    private fun launcherThemedContext(): ContextThemeWrapper {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activityInfo = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getActivityInfo(
                ComponentName(context, MainActivity::class.java),
                PackageManager.ComponentInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getActivityInfo(
                ComponentName(context, MainActivity::class.java),
                0,
            )
        }
        return ContextThemeWrapper(context, activityInfo.themeResource)
    }

    private fun assertThemeResource(themedContext: ContextThemeWrapper, attribute: Int, expectedResource: Int) {
        val value = TypedValue()
        assertTrue(themedContext.theme.resolveAttribute(attribute, value, true))
        assertEquals(expectedResource, value.resourceId)
    }
}
