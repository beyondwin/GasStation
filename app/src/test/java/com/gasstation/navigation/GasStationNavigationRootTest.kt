package com.gasstation.navigation

import android.Manifest
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.model.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
class GasStationNavigationRootTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController
    private lateinit var coordinatesAvailable: (Coordinates?) -> Unit
    private val firstOrigin = Coordinates(37.49, 127.02)
    private val coarseOrigin = Coordinates(37.51, 127.04)
    private val fine = Manifest.permission.ACCESS_FINE_LOCATION
    private val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

    @Test
    fun `watchlist works without location and attaches a fresh permitted origin`() {
        render()
        watchlist().assertIsEnabled()
        reportOrigin(firstOrigin)
        watchlist().assertIsEnabled()

        shadowOf(composeRule.activity.application).grantPermissions(coarse)
        reportOrigin(coarseOrigin)
        watchlist().assertIsEnabled().performClick()
        watchlist().assertIsSelected()
        assertOrigin(coarseOrigin)

        nearby().performClick()
        nearby().assertIsSelected()
        reportOrigin(null)
        watchlist().assertIsEnabled()
    }

    @Test
    fun `resuming with reduced precision keeps saved stations without the old origin`() {
        render(fine, coarse)
        reportOrigin(firstOrigin)
        watchlist().performClick()
        watchlist().assertIsSelected()
        assertOrigin(firstOrigin)
        changePermissionWhileStopped(fine)

        watchlist().assertIsSelected()
        composeRule.onNodeWithText("Saved stations").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals("none", controller.currentBackStackEntry?.arguments?.getString("latitude")) }
        nearby().performClick()
        nearby().assertIsSelected()
        reportOrigin(coarseOrigin)
        watchlist().assertIsEnabled().performClick()
        assertOrigin(coarseOrigin)
    }

    @Test
    fun `settings survives permission loss and an old watchlist cannot restore after regrant`() {
        render(fine, coarse)
        reportOrigin(firstOrigin)
        watchlist().performClick()
        watchlist().assertIsSelected()
        composeRule.runOnIdle { controller.currentBackStackEntry!!.savedStateHandle["scroll"] = 12 }
        settings().performClick()
        settings().assertIsSelected()

        watchlist().performClick()
        watchlist().assertIsSelected()
        composeRule.runOnIdle { assertEquals(12, controller.currentBackStackEntry!!.savedStateHandle.get<Int>("scroll")) }
        settings().performClick()
        settings().assertIsSelected()
        changePermissionWhileStopped(fine, coarse)
        settings().assertIsSelected()
        watchlist().assertIsEnabled()

        shadowOf(composeRule.activity.application).grantPermissions(fine, coarse)
        nearby().performClick()
        nearby().assertIsSelected()
        watchlist().assertIsEnabled()
        reportOrigin(firstOrigin)
        watchlist().performClick()
        assertOrigin(firstOrigin)
        composeRule.runOnIdle { assertNull(controller.currentBackStackEntry!!.savedStateHandle.get<Int>("scroll")) }
    }

    private fun render(vararg grants: String) {
        val app = shadowOf(composeRule.activity.application)
        app.denyPermissions(fine, coarse)
        if (grants.isNotEmpty()) app.grantPermissions(*grants)
        composeRule.setContent {
            GasStationTheme {
                val navController = rememberNavController()
                SideEffect { controller = navController }
                GasStationNavigationRoot(navController) { canShowWatchlist, onCoordinatesAvailable, _ ->
                    composable(GasStationDestination.StationList.route) {
                        SideEffect { coordinatesAvailable = onCoordinatesAvailable }
                        Text("Nearby stations")
                    }
                    composable(GasStationDestination.Watchlist.route) {
                        if (canShowWatchlist()) Text("Saved stations")
                    }
                    composable(GasStationDestination.Settings.route) { Text("Preferences") }
                }
            }
        }
        nearby().assertIsSelected()
    }

    private fun reportOrigin(origin: Coordinates?) {
        composeRule.runOnIdle { coordinatesAvailable(origin) }
        composeRule.waitForIdle()
    }

    private fun assertOrigin(origin: Coordinates) {
        composeRule.onNodeWithText("Saved stations").assertIsDisplayed()
        composeRule.runOnIdle {
            val arguments = controller.currentBackStackEntry!!.arguments
            assertEquals(origin.latitude.toString(), arguments?.getString("latitude"))
            assertEquals(origin.longitude.toString(), arguments?.getString("longitude"))
        }
    }

    private fun changePermissionWhileStopped(vararg permissions: String) {
        val scenario = composeRule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        shadowOf(composeRule.activity.application).denyPermissions(*permissions)
        scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun nearby() = composeRule.onNodeWithTag(BOTTOM_NAV_NEARBY_TAG)

    private fun watchlist() = composeRule.onNodeWithTag(BOTTOM_NAV_WATCHLIST_TAG)

    private fun settings() = composeRule.onNodeWithTag(BOTTOM_NAV_SETTINGS_TAG)
}
