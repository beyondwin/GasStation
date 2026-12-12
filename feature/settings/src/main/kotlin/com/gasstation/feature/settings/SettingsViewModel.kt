package com.gasstation.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasstation.domain.settings.model.UserPreferences
import com.gasstation.domain.settings.usecase.ObserveUserPreferencesUseCase
import com.gasstation.domain.settings.usecase.UpdateBrandFilterUseCase
import com.gasstation.domain.settings.usecase.UpdateFuelTypeUseCase
import com.gasstation.domain.settings.usecase.UpdateMapProviderUseCase
import com.gasstation.domain.settings.usecase.UpdatePreferredSortOrderUseCase
import com.gasstation.domain.settings.usecase.UpdateSearchRadiusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val updatePreferredSortOrder: UpdatePreferredSortOrderUseCase,
    private val updateFuelType: UpdateFuelTypeUseCase,
    private val updateSearchRadius: UpdateSearchRadiusUseCase,
    private val updateBrandFilter: UpdateBrandFilterUseCase,
    private val updateMapProvider: UpdateMapProviderUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val uiState: StateFlow<SettingsUiState> = mutableUiState.asStateFlow()

    private val mutablePendingEffect = MutableStateFlow<SettingsEffect?>(null)
    internal val pendingEffect = mutablePendingEffect.asStateFlow()
    private var nextEffectId = 0L

    internal fun effectHandled(effect: SettingsEffect) {
        mutablePendingEffect.compareAndSet(effect, null)
    }

    private var observationJob: Job? = null

    init {
        observePreferences()
    }

    private fun observePreferences() {
        observationJob?.cancel()
        if (mutableUiState.value is SettingsUiState.LoadFailed) mutableUiState.value = SettingsUiState.Loading
        observationJob = observeUserPreferences()
            .catch { error ->
                if (error is CancellationException) throw error
                if ((mutableUiState.value as? SettingsUiState.Ready)?.pendingSelection == null) {
                    mutableUiState.value = SettingsUiState.LoadFailed
                }
            }
            .onEach { preferences ->
                val pending = (mutableUiState.value as? SettingsUiState.Ready)?.pendingSelection
                mutableUiState.value = SettingsUiState.Ready(
                    preferences = preferences,
                    pendingSelection = pending,
                )
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.RetryLoad -> if (mutableUiState.value is SettingsUiState.LoadFailed) observePreferences()
            is SettingsAction.Selection -> saveSelection(action)
        }
    }

    private fun saveSelection(action: SettingsAction.Selection) {
        val ready = mutableUiState.value as? SettingsUiState.Ready ?: return
        if (ready.pendingSelection != null) return
        if (!mutableUiState.compareAndSet(ready, ready.copy(pendingSelection = action))) return
        mutablePendingEffect.value = null

        viewModelScope.launch {
            try {
                val committed = when (action) {
                    is SettingsAction.SortOrderSelected -> updatePreferredSortOrder(action.sortOrder)
                    is SettingsAction.FuelTypeSelected -> updateFuelType(action.fuelType)
                    is SettingsAction.SearchRadiusSelected -> updateSearchRadius(action.radius)
                    is SettingsAction.BrandFilterSelected -> updateBrandFilter(action.brandFilter)
                    is SettingsAction.MapProviderSelected -> updateMapProvider(action.mapProvider)
                }
                mutableUiState.value = SettingsUiState.Ready(committed)
                mutablePendingEffect.value = SettingsEffect.SelectionSaved(action.section, ++nextEffectId)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                val latest = mutableUiState.value as? SettingsUiState.Ready ?: ready
                mutableUiState.value = latest.copy(pendingSelection = null)
                mutablePendingEffect.value = SettingsEffect.SaveFailed(action.section, ++nextEffectId)
            } finally {
                // A failed observer must not unlock the detail screen during an outstanding write.
                if (observationJob?.isCompleted == true) observePreferences()
            }
        }
    }
}
