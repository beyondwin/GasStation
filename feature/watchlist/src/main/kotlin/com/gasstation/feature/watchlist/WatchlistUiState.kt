package com.gasstation.feature.watchlist

import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MapProvider

data class WatchlistUiState(
    val sortByPrice: Boolean = false,
    val pendingUndoId: Long? = null,
    val mapProvider: MapProvider = MapProvider.TMAP,
    val demo: Boolean = false,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val restoreFailed: Boolean = false,
    val pendingRemovalFailureId: Long? = null,
    val fuelType: FuelType? = null,
    val stations: List<WatchlistItemUiModel> = emptyList(),
    val summary: WatchlistSummaryUiModel = WatchlistSummaryUiModel(),
)
