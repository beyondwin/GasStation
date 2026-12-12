package com.gasstation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gasstation.BuildConfig
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.station.model.MapLaunchOutcome
import com.gasstation.feature.settings.SettingsDetailRoute
import com.gasstation.feature.settings.SettingsRoute
import com.gasstation.feature.settings.SettingsSection
import com.gasstation.feature.stationlist.StationListCommandPayload
import com.gasstation.feature.stationlist.StationListRoute
import com.gasstation.feature.watchlist.WatchlistItemUiModel
import com.gasstation.feature.watchlist.WatchlistRoute
import com.gasstation.map.ExternalMapLaunchResult
import com.gasstation.map.ExternalMapLauncher

@Composable
fun GasStationNavHost(externalMapLauncher: ExternalMapLauncher, onStationListFirstContentDrawn: () -> Unit = {}) {
    val navController = rememberNavController()
    GasStationNavigationRoot(navController) { canShowWatchlist, onCoordinatesAvailable, onNavigateTopLevel ->
        gasStationDestinations(
            navController = navController,
            externalMapLauncher = externalMapLauncher,
            canShowWatchlist = canShowWatchlist,
            onCoordinatesAvailable = onCoordinatesAvailable,
            onNavigateTopLevel = onNavigateTopLevel,
            onStationListFirstContentDrawn = onStationListFirstContentDrawn,
        )
    }
}

@Composable
internal fun GasStationNavigationRoot(
    navController: NavHostController,
    destinations: NavGraphBuilder.(
        canShowWatchlist: () -> Boolean,
        onCoordinatesAvailable: (Coordinates?) -> Unit,
        onNavigateTopLevel: (String) -> Unit,
    ) -> Unit,
) {
    var originLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var originLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var lastWatchlistRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var originGrant by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val currentGrant = rememberLocationGrant(originGrant)
    val navigationState = TopLevelNavigationState(
        origin = validWatchlistOrigin(originLatitude, originLongitude, originGrant, currentGrant),
    )
    val hasInvalidOrigin = originLatitude != null && navigationState.origin == null
    val canShowSaved by rememberUpdatedState(!hasInvalidOrigin)
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    // Wait for the restored graph before removing an active or saved watchlist entry.
    if (currentRoute != null && hasInvalidOrigin) {
        LaunchedEffect(currentRoute, originGrant, currentGrant) {
            discardWatchlistRoute(navController, lastWatchlistRoute)
            originLatitude = null
            originLongitude = null
            originGrant = null
            lastWatchlistRoute = null
            if (currentRoute == GasStationDestination.Watchlist.route) {
                lastWatchlistRoute = navigateTopLevelDestination(
                    navController,
                    GasStationDestination.Watchlist.WITHOUT_ORIGIN,
                    null,
                )
            }
        }
    }
    val navigateTopLevel: (String) -> Unit = { route ->
        lastWatchlistRoute = navigateTopLevelDestination(
            navController = navController,
            route = route,
            lastWatchlistRoute = lastWatchlistRoute,
        )
    }

    GasStationRootScaffold(
        bottomBar = {
            if (shouldShowBottomBar(currentRoute)) {
                GasStationBottomNavigation(
                    selected = selectedTopLevelDestination(currentRoute),
                    watchlistEnabled = navigationState.watchlistEnabled,
                    onNearby = {
                        navigateTopLevel(GasStationDestination.StationList.route)
                    },
                    onWatchlist = {
                        navigateTopLevel(GasStationDestination.Watchlist.createRoute(navigationState.origin))
                    },
                    onSettings = {
                        navigateTopLevel(GasStationDestination.Settings.route)
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = GasStationDestination.StationList.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            destinations(
                { canShowSaved },
                { coordinates ->
                    if (coordinates != null) originGrant = context.locationGrant()
                    originLatitude = coordinates?.latitude
                    originLongitude = coordinates?.longitude
                },
                navigateTopLevel,
            )
        }
    }
}

@Composable
internal fun GasStationRootScaffold(bottomBar: @Composable () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = bottomBar,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
        ) {
            content(innerPadding)
        }
    }
}

private fun NavGraphBuilder.gasStationDestinations(
    navController: NavHostController,
    externalMapLauncher: ExternalMapLauncher,
    canShowWatchlist: () -> Boolean,
    onCoordinatesAvailable: (Coordinates?) -> Unit,
    onNavigateTopLevel: (String) -> Unit,
    onStationListFirstContentDrawn: () -> Unit,
) {
    composable(
        route = GasStationDestination.StationList.route,
        enterTransition = { forwardEnterTransition() },
        exitTransition = { forwardExitTransition() },
        popEnterTransition = { backwardEnterTransition() },
        popExitTransition = { backwardExitTransition() },
    ) {
        StationListRoute(
            onCoordinatesAvailable = onCoordinatesAvailable,
            demo = BuildConfig.DEMO_MODE,
            onOpenExternalMap = { command -> openExternalMapCommand(externalMapLauncher, command) },
            onFirstContentDrawn = onStationListFirstContentDrawn,
        )
    }
    composable(
        route = GasStationDestination.Settings.route,
        enterTransition = { forwardEnterTransition() },
        exitTransition = { forwardExitTransition() },
        popEnterTransition = { backwardEnterTransition() },
        popExitTransition = { backwardExitTransition() },
    ) {
        SettingsRoute(
            onSectionClick = { section ->
                navController.navigate(GasStationDestination.SettingsDetail.createRoute(section))
            },
        )
    }
    composable(
        route = GasStationDestination.SettingsDetail.route,
        arguments = listOf(
            navArgument(GasStationDestination.SettingsDetail.SECTION_ARG) {
                type = NavType.StringType
            },
        ),
        enterTransition = { forwardEnterTransition() },
        exitTransition = { forwardExitTransition() },
        popEnterTransition = { backwardEnterTransition() },
        popExitTransition = { backwardExitTransition() },
    ) { backStackEntry ->
        val routeSegment = requireNotNull(
            backStackEntry.arguments?.getString(GasStationDestination.SettingsDetail.SECTION_ARG),
        )
        val settingsBackStackEntry = remember(backStackEntry) {
            navController.getBackStackEntry(GasStationDestination.Settings.route)
        }

        SettingsDetailRoute(
            section = SettingsSection.requireFromRouteSegment(routeSegment),
            onBackClick = navController::popBackStack,
            viewModelStoreOwner = settingsBackStackEntry,
        )
    }
    composable(
        route = GasStationDestination.Watchlist.route,
        enterTransition = { forwardEnterTransition() },
        exitTransition = { forwardExitTransition() },
        popEnterTransition = { backwardEnterTransition() },
        popExitTransition = { backwardExitTransition() },
    ) {
        if (canShowWatchlist()) {
            WatchlistRoute(
                demo = BuildConfig.DEMO_MODE,
                onOpenMap = { station, provider, origin ->
                    openExternalMapCommand(externalMapLauncher, station.mapCommand(provider, origin, canShowWatchlist()))
                },
                onNavigateNearby = {
                    onNavigateTopLevel(GasStationDestination.StationList.route)
                },
            )
        }
    }
}

internal fun WatchlistItemUiModel.mapCommand(
    provider: MapProvider,
    origin: Coordinates?,
    originAllowed: Boolean,
): StationListCommandPayload.OpenExternalMap {
    val start = origin?.takeIf { originAllowed }
    return StationListCommandPayload.OpenExternalMap(
        stationId = id,
        provider = provider,
        stationName = name,
        originLatitude = start?.latitude,
        originLongitude = start?.longitude,
        latitude = latitude,
        longitude = longitude,
    )
}

internal fun openExternalMapCommand(
    externalMapLauncher: ExternalMapLauncher,
    command: StationListCommandPayload.OpenExternalMap,
    demo: Boolean = BuildConfig.DEMO_MODE,
): MapLaunchOutcome {
    if (demo && (command.stationId == "DEMO-RTO-001" || command.stationId == "DEMO-ETC-001")) {
        return MapLaunchOutcome.DemoNotice
    }
    return when (
        externalMapLauncher.open(
            provider = command.provider,
            stationName = command.stationName,
            originLatitude = command.originLatitude,
            originLongitude = command.originLongitude,
            latitude = command.latitude,
            longitude = command.longitude,
        )
    ) {
        ExternalMapLaunchResult.Opened -> MapLaunchOutcome.Opened
        ExternalMapLaunchResult.StoreOpened -> MapLaunchOutcome.StoreOpened
        ExternalMapLaunchResult.Failed -> MapLaunchOutcome.Failed
    }
}

internal fun navigateTopLevelDestination(navController: NavHostController, route: String, lastWatchlistRoute: String?): String? {
    val nextWatchlistRoute = route.takeIf { it.isConcreteWatchlistRoute() }
    if (nextWatchlistRoute != null && lastWatchlistRoute != null && nextWatchlistRoute != lastWatchlistRoute) {
        navController.clearBackStack(lastWatchlistRoute)
    }

    navController.navigate(route) {
        launchSingleTop = TOP_LEVEL_NAVIGATION_POLICY.launchSingleTop
        restoreState = TOP_LEVEL_NAVIGATION_POLICY.restoreState && (nextWatchlistRoute == null || nextWatchlistRoute == lastWatchlistRoute)
        popUpTo(navController.graph.startDestinationId) {
            saveState = TOP_LEVEL_NAVIGATION_POLICY.saveState
        }
    }

    return nextWatchlistRoute ?: lastWatchlistRoute
}

private fun String.isConcreteWatchlistRoute(): Boolean = startsWith("watchlist/") && this != GasStationDestination.Watchlist.route

private fun forwardEnterTransition(): EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 180),
) + slideInHorizontally(
    animationSpec = tween(durationMillis = 220),
    initialOffsetX = { fullWidth -> fullWidth / 10 },
)

private fun forwardExitTransition(): ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 140),
) + slideOutHorizontally(
    animationSpec = tween(durationMillis = 180),
    targetOffsetX = { fullWidth -> -fullWidth / 20 },
)

private fun backwardEnterTransition(): EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 180),
) + slideInHorizontally(
    animationSpec = tween(durationMillis = 220),
    initialOffsetX = { fullWidth -> -fullWidth / 10 },
)

private fun backwardExitTransition(): ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 140),
) + slideOutHorizontally(
    animationSpec = tween(durationMillis = 180),
    targetOffsetX = { fullWidth -> fullWidth / 20 },
)
