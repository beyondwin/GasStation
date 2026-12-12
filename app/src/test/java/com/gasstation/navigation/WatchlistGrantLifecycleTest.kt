package com.gasstation.navigation

import android.Manifest
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class WatchlistGrantLifecycleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the active tab rechecks location after system settings without requesting access`() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        val application = shadowOf(composeRule.activity.application)
        application.grantPermissions(fine, coarse)
        var currentGrant: String? = null
        composeRule.setContent {
            currentGrant = rememberLocationGrant(originGrant = fine)
        }
        composeRule.runOnIdle { assertEquals(fine, currentGrant) }

        val scenario = composeRule.activityRule.scenario
        scenario.moveToState(Lifecycle.State.CREATED)
        application.denyPermissions(fine)
        scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.runOnIdle { assertEquals(coarse, currentGrant) }

        scenario.moveToState(Lifecycle.State.CREATED)
        application.denyPermissions(coarse)
        scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.runOnIdle { assertNull(currentGrant) }
    }
}
