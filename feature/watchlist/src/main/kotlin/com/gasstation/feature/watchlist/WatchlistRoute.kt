package com.gasstation.feature.watchlist

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.station.model.MapLaunchOutcome
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

@Composable
fun WatchlistRoute(
    onNavigateNearby: () -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel(),
    demo: Boolean = false,
    onOpenMap: (WatchlistItemUiModel, MapProvider, Coordinates?) -> MapLaunchOutcome = { _, _, _ -> MapLaunchOutcome.Failed },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val failureMessage = stringResource(
        if (uiState.restoreFailed) R.string.watchlist_restore_failed else R.string.watchlist_remove_failed,
    )
    val failureId = uiState.pendingRemovalFailureId

    LaunchedEffect(lifecycle, viewModel, failureId, failureMessage) {
        if (failureId == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snackbarHostState.showSnackbar(failureMessage)
            currentCoroutineContext().ensureActive()
            viewModel.onAction(WatchlistAction.RemovalFailureHandled(failureId))
        }
    }

    val scope = rememberCoroutineScope()
    val notice = stringResource(R.string.watchlist_demo_map)
    val failed = stringResource(R.string.watchlist_map_failed)
    val removed = stringResource(R.string.watchlist_removed)
    val undo = stringResource(R.string.watchlist_undo)
    val undoId = uiState.pendingUndoId
    LaunchedEffect(undoId) {
        if (undoId == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(removed, actionLabel = undo, duration = SnackbarDuration.Long)
        viewModel.onAction(
            if (result == SnackbarResult.ActionPerformed) WatchlistAction.UndoRemoval(undoId) else WatchlistAction.UndoDismissed(undoId),
        )
    }
    WatchlistScreen(
        uiState = uiState.copy(demo = demo),
        onDirections = { station ->
            val result = viewModel.launchMap(station) { onOpenMap(station, uiState.mapProvider, viewModel.origin) }
            when (result) {
                MapLaunchOutcome.DemoNotice -> scope.launch { snackbarHostState.showSnackbar(notice) }
                MapLaunchOutcome.Failed -> scope.launch { snackbarHostState.showSnackbar(failed) }
                else -> Unit
            }
        },
        onAction = viewModel::onAction,
        onNavigateNearby = onNavigateNearby,
        snackbarHostState = snackbarHostState,
    )
}
