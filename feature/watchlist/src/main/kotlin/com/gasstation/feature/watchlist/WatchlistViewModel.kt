package com.gasstation.feature.watchlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gasstation.core.model.Coordinates
import com.gasstation.domain.settings.model.UserPreferences
import com.gasstation.domain.settings.usecase.ObserveUserPreferencesUseCase
import com.gasstation.domain.station.StationEventLogger
import com.gasstation.domain.station.logSafely
import com.gasstation.domain.station.model.MapLaunchOutcome
import com.gasstation.domain.station.model.StationEvent
import com.gasstation.domain.station.model.WatchMutationResult
import com.gasstation.domain.station.model.WatchedStationSummary
import com.gasstation.domain.station.model.WatchlistQuery
import com.gasstation.domain.station.usecase.ObserveWatchlistUseCase
import com.gasstation.domain.station.usecase.RemoveWatchedStationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistViewModel @Inject constructor(
    private val observeWatchlist: ObserveWatchlistUseCase,
    private val observeUserPreferences: ObserveUserPreferencesUseCase,
    private val removeWatchedStation: RemoveWatchedStationUseCase,
    savedStateHandle: SavedStateHandle,
    private val stationEventLogger: StationEventLogger,
) : ViewModel() {
    internal val origin = savedStateHandle.originOrNull()
    private var saved = emptyList<WatchedStationSummary>()
    private var removed: WatchedStationSummary? = null
    private var restoring: WatchedStationSummary? = null
    private var mutationId = 0L
    private val mutableUiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = mutableUiState.asStateFlow()

    private var hasLoggedCompareViewed = false
    private var observationJob: Job? = null
    private var nextRemovalFailureId = 0L

    init {
        observe()
    }

    private fun observe() {
        observationJob?.cancel()
        mutableUiState.update { it.copy(isLoading = true, loadFailed = false) }
        observationJob = observeUserPreferences()
            .map { preferences: UserPreferences -> preferences.fuelType to preferences.mapProvider }
            .distinctUntilChanged()
            .flatMapLatest { (fuelType, provider) ->
                observeWatchlist(WatchlistQuery(origin, fuelType))
                    .map { summaries -> Triple(fuelType, provider, summaries) }
            }
            .onEach { (fuelType, provider, summaries) ->
                saved = summaries
                if (summaries.any { it.id == restoring?.id }) restoring = null
                val items = orderedRows(mutableUiState.value.sortByPrice)
                mutableUiState.value = mutableUiState.value.copy(
                    mapProvider = provider,
                    isLoading = false,
                    fuelType = fuelType,
                    stations = items,
                    summary = WatchlistSummaryUiModel.from(items),
                    pendingRemovalFailureId = mutableUiState.value.pendingRemovalFailureId,
                )
                if (!hasLoggedCompareViewed) {
                    hasLoggedCompareViewed = true
                    stationEventLogger.logSafely(
                        StationEvent.CompareViewed(count = items.size),
                    )
                }
            }
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                mutableUiState.value = WatchlistUiState(
                    isLoading = false,
                    loadFailed = true,
                    restoreFailed = mutableUiState.value.restoreFailed,
                    pendingRemovalFailureId = mutableUiState.value.pendingRemovalFailureId,
                )
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: WatchlistAction) {
        when (action) {
            WatchlistAction.RetryLoad -> observe()

            is WatchlistAction.RemovalFailureHandled -> mutableUiState.update { state ->
                if (state.pendingRemovalFailureId == action.id) state.copy(pendingRemovalFailureId = null, restoreFailed = false) else state
            }

            WatchlistAction.ToggleSort -> mutableUiState.update { state ->
                state.copy(sortByPrice = !state.sortByPrice, stations = orderedRows(!state.sortByPrice))
            }

            is WatchlistAction.RemoveClicked -> {
                val station = saved.firstOrNull { it.id == action.stationId }
                    ?: restoring?.takeIf { it.id == action.stationId }
                    ?: return
                mutate(station, restore = false)
            }

            is WatchlistAction.UndoRemoval -> {
                if (uiState.value.pendingUndoId != action.id) return
                mutate(removed ?: return, restore = true)
            }

            is WatchlistAction.UndoDismissed -> {
                if (uiState.value.pendingUndoId == action.id) clearUndo()
            }
        }
    }

    private fun orderedRows(byPrice: Boolean): List<WatchlistItemUiModel> {
        val rows = if (byPrice) saved.sortedWith(compareBy({ it.price == null }, { it.price?.value })) else saved
        return rows.map(::WatchlistItemUiModel)
    }

    private fun clearUndo() {
        removed = null
        mutableUiState.update { it.copy(pendingUndoId = null) }
    }

    private fun mutate(station: WatchedStationSummary, restore: Boolean) {
        clearUndo()
        restoring = station.takeIf { restore }
        val id = ++mutationId
        viewModelScope.launch {
            try {
                val result = if (restore) removeWatchedStation.undo(station) else removeWatchedStation(station.id)
                if (result == WatchMutationResult.Committed) {
                    stationEventLogger.logSafely(StationEvent.WatchToggled(station.id, restore))
                    if (!restore && mutationId == id) {
                        removed = station
                        mutableUiState.update { it.copy(pendingUndoId = id) }
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (mutationId != id) return@launch
                restoring = null
                val failureId = nextRemovalFailureId++
                mutableUiState.update { it.copy(pendingRemovalFailureId = failureId, restoreFailed = restore) }
            }
        }
    }

    internal fun launchMap(station: WatchlistItemUiModel, open: () -> MapLaunchOutcome): MapLaunchOutcome {
        val provider = uiState.value.mapProvider
        stationEventLogger.logSafely(StationEvent.ExternalMapRequested(station.id, provider))
        return open().also { stationEventLogger.logSafely(StationEvent.ExternalMapFinished(provider, it)) }
    }
}

private fun SavedStateHandle.originOrNull(): Coordinates? {
    val latitude = get<Any>("latitude")?.toString()?.toDoubleOrNull() ?: return null
    val longitude = get<Any>("longitude")?.toString()?.toDoubleOrNull() ?: return null
    return Coordinates.ofOrNull(latitude, longitude)
}
