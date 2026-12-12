package com.gasstation.feature.settings

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsDetailRouteTest {
    @Test
    fun `failure followed immediately by retry success navigates once without stale snackbar`() = runTest {
        val effects = MutableSharedFlow<SettingsEffect>(extraBufferCapacity = 1)
        val snackbarHostState = SnackbarHostState()
        var navigationCount = 0
        val handled = mutableListOf<SettingsEffect>()
        val collectionJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            collectSettingsDetailEffects(
                effects = effects,
                section = SettingsSection.FuelType,
                snackbarHostState = snackbarHostState,
                saveFailedMessage = "저장 실패",
                onBackClick = { navigationCount += 1 },
                onHandled = handled::add,
            )
        }

        effects.emit(SettingsEffect.SaveFailed(SettingsSection.MapProvider, 1))
        effects.emit(SettingsEffect.SelectionSaved(SettingsSection.MapProvider, 1))
        runCurrent()
        assertNull(snackbarHostState.currentSnackbarData)
        assertEquals(0, navigationCount)

        effects.emit(SettingsEffect.SaveFailed(SettingsSection.FuelType, 2))
        runCurrent()
        assertEquals("저장 실패", snackbarHostState.currentSnackbarData?.visuals?.message)

        effects.emit(SettingsEffect.SelectionSaved(SettingsSection.FuelType, 3))
        runCurrent()

        assertEquals(1, navigationCount)
        assertNull(snackbarHostState.currentSnackbarData)
        assertEquals(listOf(SettingsEffect.SelectionSaved(SettingsSection.FuelType, 3)), handled)
        collectionJob.cancel()
    }
}
