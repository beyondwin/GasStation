package com.gasstation.feature.stationlist

import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationListRoutePolicyTest {
    private val coordinates = Coordinates(37.497927, 127.027583)

    @Test
    fun `permission sync never flashes a denial or the previous precise result`() {
        val initial = StationListUiState().forPermission(LocationPermissionState.PreciseGranted)
        assertEquals(StationListBodyState.InitialLoading, initial.toBodyState())
        val ready = initial.copy(currentCoordinates = coordinates, currentAddressLabel = "역삼동", hasCachedSnapshot = true)
        val reduced = ready.forPermission(LocationPermissionState.ApproximateGranted)
        assertNull(reduced.watchlistCoordinatesOrNull())
        assertNull(reduced.currentAddressLabel)
        assertFalse(reduced.hasCachedSnapshot)
        assertEquals(StationListBodyState.PermissionRequired, ready.forPermission(LocationPermissionState.Denied).toBodyState())
    }

    @Test
    fun `permission action requests initially and opens settings after repeated terminal denial`() {
        assertEquals(
            PermissionAction.Request,
            permissionAction(deniedRequestCount = 0, shouldShowRationale = false),
        )
        assertEquals(
            PermissionAction.Request,
            permissionAction(deniedRequestCount = 1, shouldShowRationale = false),
        )
        assertEquals(
            PermissionAction.Request,
            permissionAction(deniedRequestCount = 2, shouldShowRationale = true),
        )
        assertEquals(
            PermissionAction.OpenAppSettings,
            permissionAction(deniedRequestCount = 2, shouldShowRationale = false),
        )
    }

    @Test
    fun `empty permission result is cancellation and not a terminal denial`() {
        assertFalse(isTerminalDeniedPermissionResult(emptyMap()))
        assertTrue(
            isTerminalDeniedPermissionResult(
                mapOf(
                    "coarse" to false,
                    "fine" to false,
                ),
            ),
        )
        assertFalse(
            isTerminalDeniedPermissionResult(
                mapOf(
                    "coarse" to true,
                    "fine" to false,
                ),
            ),
        )
    }

    @Test
    fun `auto refresh waits until availability is known`() {
        assertFalse(StationListUiState(isAvailabilityKnown = false).shouldAutoRefreshOnRoute())
    }

    @Test
    fun `auto refresh waits while gps is disabled`() {
        assertFalse(
            StationListUiState(
                isAvailabilityKnown = true,
                isGpsEnabled = false,
            ).shouldAutoRefreshOnRoute(),
        )
    }

    @Test
    fun `auto refresh runs when no coordinates are available`() {
        assertTrue(
            StationListUiState(
                preferences = UserPreferences.default(),
                isAvailabilityKnown = true,
                isGpsEnabled = true,
                permissionState = LocationPermissionState.PreciseGranted,
                currentCoordinates = null,
            ).shouldAutoRefreshOnRoute(),
        )
    }

    @Test
    fun `auto refresh is skipped while permission is denied`() {
        assertFalse(
            StationListUiState(
                preferences = UserPreferences.default(),
                isAvailabilityKnown = true,
                isGpsEnabled = true,
                permissionState = LocationPermissionState.Denied,
                currentCoordinates = null,
            ).shouldAutoRefreshOnRoute(),
        )
    }

    @Test
    fun `auto refresh runs for recovery refresh`() {
        assertTrue(
            StationListUiState(
                preferences = UserPreferences.default(),
                isAvailabilityKnown = true,
                isGpsEnabled = true,
                permissionState = LocationPermissionState.PreciseGranted,
                currentCoordinates = coordinates,
                needsRecoveryRefresh = true,
            ).shouldAutoRefreshOnRoute(),
        )
    }

    @Test
    fun `auto refresh is skipped for stable usable coordinates`() {
        assertFalse(
            StationListUiState(
                preferences = UserPreferences.default(),
                isAvailabilityKnown = true,
                isGpsEnabled = true,
                permissionState = LocationPermissionState.PreciseGranted,
                currentCoordinates = coordinates,
            ).shouldAutoRefreshOnRoute(),
        )
    }

    @Test
    fun `watchlist coordinates are hidden whenever permission is denied`() {
        assertNull(
            StationListUiState(
                preferences = UserPreferences.default(),
                currentCoordinates = coordinates,
                isGpsEnabled = true,
                permissionState = LocationPermissionState.Denied,
            ).watchlistCoordinatesOrNull(),
        )
    }

    @Test
    fun `a queued map command preserves its destination but drops an invalidated origin`() {
        val ready = StationListUiState(
            currentCoordinates = coordinates,
            permissionState = LocationPermissionState.PreciseGranted,
            isAvailabilityKnown = true,
        )
        val command = StationListCommandPayload.OpenExternalMap(
            stationId = "station-1",
            provider = MapProvider.KAKAO_MAP,
            stationName = "테스트 주유소",
            originLatitude = coordinates.latitude,
            originLongitude = coordinates.longitude,
            latitude = 37.498095,
            longitude = 127.02761,
        )
        val destinationOnly = command.copy(originLatitude = null, originLongitude = null)

        assertEquals(command, ready.mapCommandForCurrentLocation(command))
        assertEquals(destinationOnly, ready.mapCommandForCurrentLocation(destinationOnly))
        listOf(
            ready.forPermission(LocationPermissionState.ApproximateGranted),
            ready.copy(permissionState = LocationPermissionState.Denied),
            ready.copy(isGpsEnabled = false),
            ready.copy(isAvailabilityKnown = false),
            ready.copy(needsRecoveryRefresh = true),
            ready.copy(currentCoordinates = coordinates.copy(latitude = 37.5)),
            ready.copy(currentCoordinates = coordinates.copy(longitude = 127.1)),
        ).forEach { state ->
            assertEquals(destinationOnly, state.mapCommandForCurrentLocation(command))
        }
    }

    @Test
    fun `first content waits while permission is required`() {
        assertFalse(
            StationListUiState(
                permissionState = LocationPermissionState.Denied,
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content waits while gps is disabled`() {
        assertFalse(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isGpsEnabled = false,
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content waits during initial loading without cached stations`() {
        assertFalse(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isLoading = true,
                stations = emptyList(),
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content is ready when a station card is visible`() {
        assertTrue(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isLoading = true,
                stations = listOf(testStationUiModel()),
                preferences = UserPreferences.default(),
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content is ready for a settled successful empty result`() {
        assertTrue(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isLoading = false,
                isRefreshing = false,
                hasCachedSnapshot = true,
                stations = emptyList(),
                preferences = UserPreferences.default(),
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content waits for no-cache results while refresh is still active`() {
        assertFalse(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isRefreshing = true,
                preferences = UserPreferences.default(),
                stations = emptyList(),
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content is ready for blocking failure guidance`() {
        assertTrue(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                blockingFailure = StationListFailureReason.RefreshFailed,
                stations = emptyList(),
                preferences = UserPreferences.default(),
            ).hasFirstUsableContent(),
        )
    }

    @Test
    fun `first content is ready for stale cache with visible stations`() {
        assertTrue(
            StationListUiState(
                permissionState = LocationPermissionState.ApproximateGranted,
                isStale = true,
                isRefreshing = true,
                stations = listOf(testStationUiModel()),
                preferences = UserPreferences.default(),
            ).hasFirstUsableContent(),
        )
    }
}

private fun testStationUiModel() = StationListItemUiModel(
    id = "station-1",
    name = "테스트 주유소",
    brand = com.gasstation.core.model.Brand.GSC,
    brandLabel = "GS칼텍스",
    priceWon = 1_689,
    priceLabel = "1,689원",
    distanceLabel = "0.3km",
    priceNumberLabel = "1,689",
    priceUnitLabel = "원",
    distanceNumberLabel = "0.3",
    distanceUnitLabel = "km",
    priceHistory = StationListPriceHistoryUiModel.Unavailable,
    isWatched = false,
    latitude = 37.498095,
    longitude = 127.02761,
)
