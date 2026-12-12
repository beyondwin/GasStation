package com.gasstation.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import com.gasstation.core.model.Coordinates

// Only the nearby feature requests access. Navigation checks it before reusing a saved route.
internal fun Context.locationGrant(): String? = when {
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED -> Manifest.permission.ACCESS_FINE_LOCATION

    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED -> Manifest.permission.ACCESS_COARSE_LOCATION

    else -> null
}

@Composable
internal fun rememberLocationGrant(originGrant: String?): String? {
    if (originGrant == null) return null
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var grant by remember(context, originGrant) { mutableStateOf(context.locationGrant()) }
    DisposableEffect(context, lifecycle, originGrant) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) grant = context.locationGrant()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return grant
}

internal fun validWatchlistOrigin(latitude: Double?, longitude: Double?, originGrant: String?, currentGrant: String?): Coordinates? {
    if (originGrant == null || currentGrant != originGrant || latitude == null || longitude == null) return null
    return Coordinates.ofOrNull(latitude, longitude)
}

internal fun discardWatchlistRoute(navController: NavHostController, lastWatchlistRoute: String?) {
    if (navController.currentDestination?.route == GasStationDestination.Watchlist.route) {
        navController.popBackStack()
    }
    if (lastWatchlistRoute != null) navController.clearBackStack(lastWatchlistRoute)
}
