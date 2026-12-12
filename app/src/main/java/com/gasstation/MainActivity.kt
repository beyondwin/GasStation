package com.gasstation

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.map.ExternalMapLauncher
import com.gasstation.navigation.GasStationNavHost
import com.gasstation.startup.StartupDrawReporter
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var externalMapLauncher: ExternalMapLauncher

    private val startupDrawReporter = StartupDrawReporter(::reportFullyDrawn)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        applySystemBars()
        super.onCreate(savedInstanceState)
        SplashExitAnimator().install(splashScreen, this)
        setContent {
            GasStationTheme {
                GasStationNavHost(
                    externalMapLauncher = externalMapLauncher,
                    onStationListFirstContentDrawn = startupDrawReporter::reportFirstContentDrawn,
                )
            }
        }
    }
}

internal fun ComponentActivity.applySystemBars() {
    val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val style = if (night == Configuration.UI_MODE_NIGHT_YES) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        // Android 7 always draws white navigation buttons and uses the dark scrim.
        SystemBarStyle.light(scrim = Color.TRANSPARENT, darkScrim = ColorBlack.toArgb())
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}
