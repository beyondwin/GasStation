package com.gasstation.feature.stationlist

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gasstation.core.model.Coordinates
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
class StationListLocationTransitionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `downgrading to approximate location immediately discards the precise address`() {
        assertAddressRemovedOnNextFrame { it.forPermission(LocationPermissionState.ApproximateGranted) }
    }

    @Test
    fun `revoking permission immediately discards the previous address`() {
        assertAddressRemovedOnNextFrame { it.forPermission(LocationPermissionState.Denied) }
    }

    @Test
    fun `disabling GPS immediately hides results even when coordinates are retained for recovery`() {
        assertAddressRemovedOnNextFrame { it.copy(isGpsEnabled = false) }
    }

    private fun assertAddressRemovedOnNextFrame(change: (StationListUiState) -> StationListUiState) {
        val address = "서울 강남구 역삼동"
        var state by mutableStateOf(
            StationListUiState(
                currentCoordinates = Coordinates(37.498, 127.027),
                currentAddressLabel = address,
                permissionState = LocationPermissionState.PreciseGranted,
                isAvailabilityKnown = true,
                hasCachedSnapshot = true,
                preferences = UserPreferences.default(),
            ),
        )
        val snackbarHostState = SnackbarHostState()
        composeRule.setContent {
            StationListScreen(
                uiState = state,
                snackbarHostState = snackbarHostState,
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }
        composeRule.onNodeWithText(address).assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle {
            state = change(state)
            Snapshot.sendApplyNotifications()
        }
        // Dispatch the snapshot and measure the Scaffold subcomposition before the 140 ms exit finishes.
        composeRule.mainClock.advanceTimeBy(32)
        composeRule.onNodeWithText(address, useUnmergedTree = true).assertDoesNotExist()
    }
}
