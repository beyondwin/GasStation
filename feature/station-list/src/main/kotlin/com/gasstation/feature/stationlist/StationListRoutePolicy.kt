package com.gasstation.feature.stationlist

import com.gasstation.core.model.Coordinates
import com.gasstation.domain.location.LocationPermissionState

internal enum class PermissionAction {
    Request,
    OpenAppSettings,
}

internal fun permissionAction(deniedRequestCount: Int, shouldShowRationale: Boolean): PermissionAction =
    if (deniedRequestCount >= 2 && !shouldShowRationale) {
        PermissionAction.OpenAppSettings
    } else {
        PermissionAction.Request
    }

internal fun StationListUiState.shouldAutoRefreshOnRoute(): Boolean = preferences != null &&
    permissionState != LocationPermissionState.Denied &&
    isAvailabilityKnown &&
    isGpsEnabled &&
    (currentCoordinates == null || needsRecoveryRefresh)

internal fun StationListUiState.watchlistCoordinatesOrNull(): Coordinates? = currentCoordinates?.takeIf {
    permissionState != LocationPermissionState.Denied && isGpsEnabled
}

// While the OS grant changes, hide results obtained with the previous grant.
internal fun StationListUiState.forPermission(actual: LocationPermissionState): StationListUiState =
    if (permissionState == actual) this else StationListUiState(permissionState = actual, isLoading = true)

// A command may wait behind a snackbar while location access changes.
internal fun StationListUiState.mapCommandForCurrentLocation(
    command: StationListCommandPayload.OpenExternalMap,
): StationListCommandPayload.OpenExternalMap {
    val origin = watchlistCoordinatesOrNull()
    return if (
        isAvailabilityKnown && !needsRecoveryRefresh && origin != null &&
        command.originLatitude == origin.latitude && command.originLongitude == origin.longitude
    ) {
        command
    } else {
        command.copy(originLatitude = null, originLongitude = null)
    }
}
