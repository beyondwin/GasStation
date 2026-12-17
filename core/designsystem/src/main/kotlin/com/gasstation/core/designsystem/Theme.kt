package com.gasstation.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalGasStationTypography = staticCompositionLocalOf {
    GasStationThemeDefaults.typography
}
private val LocalGasStationSpacing = staticCompositionLocalOf {
    GasStationThemeDefaults.spacing
}
private val LocalGasStationCorner = staticCompositionLocalOf {
    GasStationThemeDefaults.corner
}

object GasStationTheme {
    val typography: GasStationTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalGasStationTypography.current

    val spacing: GasStationSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalGasStationSpacing.current

    val corner: GasStationCorner
        @Composable
        @ReadOnlyComposable
        get() = LocalGasStationCorner.current
}

@Composable
fun GasStationTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalGasStationTypography provides GasStationThemeDefaults.typography,
        LocalGasStationSpacing provides GasStationThemeDefaults.spacing,
        LocalGasStationCorner provides GasStationThemeDefaults.corner,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) GasStationThemeDefaults.darkColorScheme else GasStationThemeDefaults.lightColorScheme,
            typography = GasStationThemeDefaults.materialTypography,
            content = content,
        )
    }
}
