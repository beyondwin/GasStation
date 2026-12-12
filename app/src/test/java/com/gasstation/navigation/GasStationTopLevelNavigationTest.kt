package com.gasstation.navigation

import android.Manifest
import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.navArgument
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import com.gasstation.analytics.LogcatStationEventLogger
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.station.model.MapLaunchOutcome
import com.gasstation.domain.station.model.StationEvent
import com.gasstation.feature.settings.SettingsSection
import com.gasstation.feature.stationlist.StationListCommandPayload
import com.gasstation.feature.watchlist.WatchlistItemUiModel
import com.gasstation.map.ExternalMapLaunchResult
import com.gasstation.map.ExternalMapLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import timber.log.Timber

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class GasStationTopLevelNavigationTest {

    @Test
    fun `watchlist directions keep the destination but only share an authorized origin`() {
        val station = WatchlistItemUiModel(
            id = "saved",
            name = "Saved station",
            brandLabel = "GS",
            priceWon = null,
            priceLabel = null,
            priceNumberLabel = null,
            priceUnitLabel = null,
            distanceLabel = null,
            distanceNumberLabel = null,
            distanceUnitLabel = null,
            priceDeltaWon = null,
            lastSeenAt = null,
            lastSeenLabel = "",
            latitude = 37.51,
            longitude = 127.04,
        )
        val origin = Coordinates(37.49, 127.02)
        val destinationOnly = StationListCommandPayload.OpenExternalMap(
            "saved",
            MapProvider.TMAP,
            "Saved station",
            null,
            null,
            37.51,
            127.04,
        )
        assertEquals(destinationOnly, station.mapCommand(MapProvider.TMAP, null, true))
        assertEquals(destinationOnly, station.mapCommand(MapProvider.TMAP, origin, false))
        assertEquals(
            destinationOnly.copy(originLatitude = origin.latitude, originLongitude = origin.longitude),
            station.mapCommand(MapProvider.TMAP, origin, true),
        )
        assertEquals(GasStationDestination.Watchlist.WITHOUT_ORIGIN, GasStationDestination.Watchlist.createRoute(null))
    }

    @Test
    fun `map analytics only record provider and completion outcome`() {
        val messages = mutableListOf<String>()
        val sink = object : Timber.Tree() {
            override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
                if (tag == "StationEvent") messages += message
            }
        }
        Timber.plant(sink)
        try {
            val logger = LogcatStationEventLogger()
            logger.log(StationEvent.ExternalMapRequested("private-id", MapProvider.TMAP))
            for (outcome in MapLaunchOutcome.entries) logger.log(StationEvent.ExternalMapFinished(MapProvider.TMAP, outcome))
            assertEquals(
                listOf("external_map_requested provider=TMAP") +
                    MapLaunchOutcome.entries.map { "external_map_finished provider=TMAP outcome=${it.name}" },
                messages,
            )
        } finally {
            Timber.uproot(sink)
        }
    }

    @Test
    fun `external map command forwards every payload field unchanged`() {
        val calls = mutableListOf<List<Any?>>()
        val launcher = object : ExternalMapLauncher {
            override fun open(
                provider: MapProvider,
                stationName: String,
                originLatitude: Double?,
                originLongitude: Double?,
                latitude: Double,
                longitude: Double,
            ): ExternalMapLaunchResult {
                calls += listOf(provider, stationName, originLatitude, originLongitude, latitude, longitude)
                return ExternalMapLaunchResult.StoreOpened
            }
        }
        val command = StationListCommandPayload.OpenExternalMap(
            stationId = "station-1",
            provider = MapProvider.KAKAO_MAP,
            stationName = "테스트 주유소",
            originLatitude = null,
            originLongitude = null,
            latitude = 37.5123,
            longitude = 127.0456,
        )

        val handled = openExternalMapCommand(launcher, command)

        assertEquals(MapLaunchOutcome.StoreOpened, handled)
        for (id in listOf("DEMO-RTO-001", "DEMO-ETC-001")) {
            val sample = command.copy(stationId = id)
            assertEquals(MapLaunchOutcome.DemoNotice, openExternalMapCommand(launcher, sample, demo = true))
        }
        assertEquals(
            listOf(
                listOf(
                    MapProvider.KAKAO_MAP,
                    "테스트 주유소",
                    null,
                    null,
                    37.5123,
                    127.0456,
                ),
            ),
            calls,
        )
    }

    @Test
    fun `prod always forwards a destination to the map launcher`() {
        val launcher = object : ExternalMapLauncher {
            override fun open(
                provider: MapProvider,
                stationName: String,
                originLatitude: Double?,
                originLongitude: Double?,
                latitude: Double,
                longitude: Double,
            ) = ExternalMapLaunchResult.Opened
        }
        val sample = StationListCommandPayload.OpenExternalMap("DEMO-ETC-001", MapProvider.TMAP, "Test", null, null, 37.5, 127.0)
        assertEquals(MapLaunchOutcome.Opened, openExternalMapCommand(launcher, sample, demo = false))
    }

    @Test
    fun `external map command reports an unavailable launcher as unhandled`() {
        val launcher = object : ExternalMapLauncher {
            override fun open(
                provider: MapProvider,
                stationName: String,
                originLatitude: Double?,
                originLongitude: Double?,
                latitude: Double,
                longitude: Double,
            ): ExternalMapLaunchResult = ExternalMapLaunchResult.Failed
        }

        val handled = openExternalMapCommand(
            launcher,
            StationListCommandPayload.OpenExternalMap(
                stationId = "station-1",
                provider = MapProvider.KAKAO_MAP,
                stationName = "테스트 주유소",
                originLatitude = null,
                originLongitude = null,
                latitude = 37.5123,
                longitude = 127.0456,
            ),
        )

        assertEquals(MapLaunchOutcome.Failed, handled)
    }

    @Test
    fun `bottom bar is visible only on top level routes`() {
        assertTrue(shouldShowBottomBar(GasStationDestination.StationList.route))
        assertTrue(shouldShowBottomBar(GasStationDestination.Settings.route))
        assertTrue(shouldShowBottomBar(GasStationDestination.Watchlist.route))
        assertFalse(shouldShowBottomBar(GasStationDestination.SettingsDetail.route))
        assertFalse(shouldShowBottomBar(null))
    }

    @Test
    fun `watchlist destination accepts missing coordinates`() {
        assertTrue(TopLevelNavigationState(origin = null).watchlistEnabled)
        assertTrue(TopLevelNavigationState(Coordinates(37.49, 127.02)).watchlistEnabled)
    }

    @Test
    fun `settings detail selects no top level item`() {
        assertNull(selectedTopLevelDestination(GasStationDestination.SettingsDetail.route))
    }

    @Test
    fun `watchlist selection uses the declared route pattern`() {
        assertEquals(
            TopLevelDestination.Watchlist,
            selectedTopLevelDestination(GasStationDestination.Watchlist.route),
        )
        assertNull(
            selectedTopLevelDestination(
                GasStationDestination.Watchlist.createRoute(Coordinates(37.49, 127.02)),
            ),
        )
    }

    @Test
    fun `top level navigation preserves destination state and avoids duplicate entries`() {
        val navController = createNavController()

        var lastWatchlistRoute = navController.navigateTopLevel(
            route = GasStationDestination.Settings.route,
            lastWatchlistRoute = null,
        )
        navController.currentBackStackEntry!!.savedStateHandle["scroll"] = 31

        lastWatchlistRoute = navController.navigateTopLevel(
            route = GasStationDestination.Settings.route,
            lastWatchlistRoute = lastWatchlistRoute,
        )

        assertEquals(GasStationDestination.Settings.route, navController.currentDestination?.route)
        assertEquals(31, navController.currentBackStackEntry!!.savedStateHandle["scroll"])
        assertNull(lastWatchlistRoute)
        assertTrue(navController.popBackStack())
        assertEquals(GasStationDestination.StationList.route, navController.currentDestination?.route)

        val watchlistRoute = GasStationDestination.Watchlist.createRoute(FIRST_ORIGIN)
        lastWatchlistRoute = navController.navigateTopLevel(watchlistRoute, lastWatchlistRoute)
        navController.currentBackStackEntry!!.savedStateHandle["scroll"] = 47
        lastWatchlistRoute = navController.navigateTopLevel(watchlistRoute, lastWatchlistRoute)
        assertEquals(GasStationDestination.Watchlist.route, navController.currentDestination?.route)
        assertEquals(47, navController.currentBackStackEntry!!.savedStateHandle["scroll"])
        assertEquals(watchlistRoute, lastWatchlistRoute)
        assertTrue(navController.popBackStack())
        assertEquals(GasStationDestination.StationList.route, navController.currentDestination?.route)
    }

    @Test
    fun `switching nearby settings watchlist and settings restores each top level state`() {
        val navController = createNavController()
        val watchlistRoute = GasStationDestination.Watchlist.createRoute(FIRST_ORIGIN)
        navController.currentBackStackEntry!!.savedStateHandle["screen-state"] = "nearby-state"

        var lastWatchlistRoute = navController.navigateTopLevel(
            route = GasStationDestination.Settings.route,
            lastWatchlistRoute = null,
        )
        navController.currentBackStackEntry!!.savedStateHandle["screen-state"] = "settings-state"
        lastWatchlistRoute = navController.navigateTopLevel(
            route = watchlistRoute,
            lastWatchlistRoute = lastWatchlistRoute,
        )
        navController.currentBackStackEntry!!.savedStateHandle["screen-state"] = "watchlist-state"

        lastWatchlistRoute = navController.navigateTopLevel(
            route = GasStationDestination.Settings.route,
            lastWatchlistRoute = lastWatchlistRoute,
        )

        assertEquals(GasStationDestination.Settings.route, navController.currentDestination?.route)
        assertEquals("settings-state", navController.currentBackStackEntry!!.savedStateHandle["screen-state"])
        lastWatchlistRoute = navController.navigateTopLevel(
            route = watchlistRoute,
            lastWatchlistRoute = lastWatchlistRoute,
        )
        assertEquals(GasStationDestination.Watchlist.route, navController.currentDestination?.route)
        assertEquals("watchlist-state", navController.currentBackStackEntry!!.savedStateHandle["screen-state"])
        lastWatchlistRoute = navController.navigateTopLevel(
            route = GasStationDestination.StationList.route,
            lastWatchlistRoute = lastWatchlistRoute,
        )
        assertEquals(GasStationDestination.StationList.route, navController.currentDestination?.route)
        assertEquals("nearby-state", navController.currentBackStackEntry!!.savedStateHandle["screen-state"])
        assertEquals(watchlistRoute, lastWatchlistRoute)
    }

    @Test
    fun `changed watchlist coordinates discard the old saved entry and use latest arguments`() {
        val navController = createNavController()
        val firstRoute = GasStationDestination.Watchlist.createRoute(FIRST_ORIGIN)
        val latestRoute = GasStationDestination.Watchlist.createRoute(LATEST_ORIGIN)

        var lastWatchlistRoute = navController.navigateTopLevel(firstRoute, lastWatchlistRoute = null)
        navController.currentBackStackEntry!!.savedStateHandle["screen-state"] = "old-origin-state"
        lastWatchlistRoute = navController.navigateTopLevel(
            GasStationDestination.Settings.route,
            lastWatchlistRoute,
        )
        lastWatchlistRoute = navController.navigateTopLevel(latestRoute, lastWatchlistRoute)

        assertEquals(GasStationDestination.Watchlist.route, navController.currentDestination?.route)
        assertEquals(LATEST_ORIGIN.latitude.toString(), navController.currentBackStackEntry!!.arguments?.getString("latitude"))
        assertEquals(LATEST_ORIGIN.longitude.toString(), navController.currentBackStackEntry!!.arguments?.getString("longitude"))
        assertNull(navController.currentBackStackEntry!!.savedStateHandle.get<String>("screen-state"))
        assertEquals(latestRoute, lastWatchlistRoute)

        lastWatchlistRoute = navController.navigateTopLevel(
            GasStationDestination.Settings.route,
            lastWatchlistRoute,
        )
        lastWatchlistRoute = navController.navigateTopLevel(firstRoute, lastWatchlistRoute)
        assertEquals(FIRST_ORIGIN.latitude.toString(), navController.currentBackStackEntry!!.arguments?.getString("latitude"))
        assertNull(navController.currentBackStackEntry!!.savedStateHandle.get<String>("screen-state"))
        assertEquals(firstRoute, lastWatchlistRoute)
    }

    @Test
    fun `an origin is restored only under the same nonempty grant`() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        fun restored(saved: String?, current: String?) = validWatchlistOrigin(FIRST_ORIGIN.latitude, FIRST_ORIGIN.longitude, saved, current)

        assertEquals(FIRST_ORIGIN, restored(fine, fine))
        assertEquals(FIRST_ORIGIN, restored(coarse, coarse))
        assertNull(restored(fine, coarse))
        assertNull(restored(coarse, fine))
        assertNull(restored(coarse, null))
        assertNull(restored(fine, null))
        assertNull(restored(null, null))
        assertNull(restored(null, fine))
        assertNull(validWatchlistOrigin(null, FIRST_ORIGIN.longitude, fine, fine))
        assertNull(validWatchlistOrigin(FIRST_ORIGIN.latitude, null, fine, fine))
    }

    @Test
    fun `discard before a saved route exists leaves the active destination untouched`() {
        val controller = createNavController()
        val nearby = controller.currentBackStackEntry!!.id
        discardWatchlistRoute(controller, null)
        assertEquals(nearby, controller.currentBackStackEntry!!.id)
    }

    @Test
    fun `invalidating the active watchlist returns to nearby without saving the former entry`() {
        val controller = createNavController()
        val route = GasStationDestination.Watchlist.createRoute(FIRST_ORIGIN)
        controller.navigateTopLevel(route, null)
        controller.currentBackStackEntry!!.savedStateHandle["scroll"] = 12

        discardWatchlistRoute(controller, route)

        assertEquals(GasStationDestination.StationList.route, controller.currentDestination?.route)
        controller.navigateTopLevel(route, null)
        assertNull(controller.currentBackStackEntry!!.savedStateHandle.get<Int>("scroll"))
    }

    @Test
    fun `invalidating a saved watchlist leaves the active settings entry intact`() {
        val controller = createNavController()
        val route = GasStationDestination.Watchlist.createRoute(FIRST_ORIGIN)
        controller.navigateTopLevel(route, null)
        controller.currentBackStackEntry!!.savedStateHandle["scroll"] = 12
        controller.navigateTopLevel(GasStationDestination.Settings.route, route)
        val settings = controller.currentBackStackEntry!!.id

        discardWatchlistRoute(controller, route)

        assertEquals(settings, controller.currentBackStackEntry!!.id)
        controller.navigateTopLevel(route, null)
        assertNull(controller.currentBackStackEntry!!.savedStateHandle.get<Int>("scroll"))
    }

    @Test
    fun `settings detail hides bottom bar and keeps settings as its view model owner`() {
        val navController = createNavController()
        navController.navigateTopLevel(GasStationDestination.Settings.route, lastWatchlistRoute = null)
        val settingsOwner = navController.getBackStackEntry(GasStationDestination.Settings.route)

        navController.navigate(
            GasStationDestination.SettingsDetail.createRoute(
                SettingsSection.FuelType,
            ),
        )

        assertFalse(shouldShowBottomBar(navController.currentDestination?.route))
        assertEquals(settingsOwner.id, navController.getBackStackEntry(GasStationDestination.Settings.route).id)
        assertTrue(navController.popBackStack())
        assertEquals(GasStationDestination.Settings.route, navController.currentDestination?.route)
        assertTrue(shouldShowBottomBar(navController.currentDestination?.route))
    }

    private fun createNavController(): TestNavHostController = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        setViewModelStore(ViewModelStore())
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = GasStationDestination.StationList.route) {
            composable(GasStationDestination.StationList.route) {}
            composable(GasStationDestination.Settings.route) {}
            composable(
                route = GasStationDestination.SettingsDetail.route,
                arguments = listOf(
                    navArgument(GasStationDestination.SettingsDetail.SECTION_ARG) {
                        type = NavType.StringType
                    },
                ),
            ) {}
            composable(
                route = GasStationDestination.Watchlist.route,
                arguments = listOf(
                    navArgument("latitude") { type = NavType.StringType },
                    navArgument("longitude") { type = NavType.StringType },
                ),
            ) {}
        }
    }

    private fun NavHostController.navigateTopLevel(route: String, lastWatchlistRoute: String?): String? = navigateTopLevelDestination(
        navController = this,
        route = route,
        lastWatchlistRoute = lastWatchlistRoute,
    )

    private companion object {
        val FIRST_ORIGIN = Coordinates(37.49, 127.02)
        val LATEST_ORIGIN = Coordinates(37.51, 127.04)
    }
}
