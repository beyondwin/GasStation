package com.gasstation

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.VectorDrawable
import android.os.Build
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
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
    fun `splash uses a static drop and wordmark within the system mask`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawable = context.getDrawable(R.drawable.ic_splash_foreground)

        require(drawable is LayerDrawable)
        assertEquals(2, drawable.numberOfLayers)
        val density = context.resources.displayMetrics.density
        assertEquals(288f, drawable.intrinsicWidth / density, 1f)
        assertEquals(288f, drawable.intrinsicHeight / density, 1f)
        drawable.setBounds(0, 0, drawable.intrinsicWidth, drawable.intrinsicHeight)
        val drop = drawable.getDrawable(0)
        val wordmark = drawable.getDrawable(1)
        assertTrue(drop is VectorDrawable)
        assertTrue(wordmark is VectorDrawable)
        assertTrue(drop.bounds.bottom < wordmark.bounds.top)
        val halfWidth = wordmark.bounds.width() / density / 2
        val bottom = wordmark.bounds.bottom / density - 144
        assertTrue(halfWidth * halfWidth + bottom * bottom < 96 * 96)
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
