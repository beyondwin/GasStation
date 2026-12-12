package com.gasstation.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
class SettingsDetailLifecycleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var viewModel: SettingsViewModel
    private var navigations = 0

    @Test
    fun `failure while stopped survives another stop during display and clears after dismissal`() {
        val write = startSavingAndStop()
        composeRule.runOnUiThread { write.release.completeExceptionally(IllegalStateException("store unavailable")) }
        val expected = SettingsEffect.SaveFailed(SettingsSection.FuelType, 1)
        composeRule.waitUntil { viewModel.pendingEffect.value == expected }

        moveTo(Lifecycle.State.RESUMED)
        val message = composeRule.activity.getString(R.string.settings_save_failed)
        composeRule.onNodeWithText(message).assertIsDisplayed()
        moveTo(Lifecycle.State.CREATED)
        assertEquals(expected, viewModel.pendingEffect.value)
        moveTo(Lifecycle.State.RESUMED)
        composeRule.onNodeWithText(message).assertIsDisplayed()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss) { dismiss -> dismiss() }
        composeRule.waitUntil { viewModel.pendingEffect.value == null }
        assertEquals(0, navigations)
    }

    @Test
    fun `save while stopped navigates only on start and only once`() {
        val write = startSavingAndStop()
        composeRule.runOnUiThread { write.release.complete(Unit) }
        composeRule.waitUntil { viewModel.pendingEffect.value is SettingsEffect.SelectionSaved }
        assertEquals(0, navigations)
        moveTo(Lifecycle.State.RESUMED)
        assertEquals(1, navigations)
        assertNull(viewModel.pendingEffect.value)
        moveTo(Lifecycle.State.CREATED)
        moveTo(Lifecycle.State.RESUMED)
        assertEquals(1, navigations)
    }

    private fun startSavingAndStop(): SuspendedSettingsWrite {
        val repository = ControllableSettingsRepository(UserPreferences.default())
        val write = repository.suspendWrites()
        val owner = composeRule.activity
        composeRule.runOnUiThread {
            val factory = viewModelFactory { initializer { settingsViewModel(repository) } }
            viewModel = ViewModelProvider.create(owner, factory)[SettingsViewModel::class]
        }
        composeRule.setContent {
            GasStationTheme {
                SettingsDetailRoute(SettingsSection.FuelType, { navigations++ }, owner, viewModel)
            }
        }
        composeRule.onNodeWithTag(settingsOptionTestTag("DIESEL")).performClick()
        composeRule.waitUntil { write.started.isCompleted }
        moveTo(Lifecycle.State.CREATED)
        return write
    }

    private fun moveTo(state: Lifecycle.State) {
        composeRule.activityRule.scenario.moveToState(state)
        shadowOf(composeRule.activity.mainLooper).idle()
        composeRule.waitForIdle()
    }
}
