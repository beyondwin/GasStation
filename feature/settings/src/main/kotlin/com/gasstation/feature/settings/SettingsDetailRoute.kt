package com.gasstation.feature.settings

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SettingsDetailRoute(
    section: SettingsSection,
    onBackClick: () -> Unit,
    viewModelStoreOwner: ViewModelStoreOwner,
    viewModel: SettingsViewModel = hiltViewModel(viewModelStoreOwner = viewModelStoreOwner),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val saveFailedMessage = stringResource(R.string.settings_save_failed)

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnBackClick by rememberUpdatedState(onBackClick)
    LaunchedEffect(lifecycle, viewModel, section, saveFailedMessage) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            collectSettingsDetailEffects(
                effects = viewModel.pendingEffect,
                section = section,
                snackbarHostState = snackbarHostState,
                saveFailedMessage = saveFailedMessage,
                onBackClick = { currentOnBackClick() },
                onHandled = viewModel::effectHandled,
            )
        }
    }

    when (val state = uiState) {
        SettingsUiState.Loading -> SettingsLoadingScreen(section, onBackClick)

        SettingsUiState.LoadFailed -> SettingsLoadFailureScreen(
            section = section,
            onBackClick = onBackClick,
            onRetry = { viewModel.onAction(SettingsAction.RetryLoad) },
        )

        is SettingsUiState.Ready -> SettingsDetailScreen(
            section = section,
            options = state.optionsFor(section),
            isSaving = state.savingSection == section,
            snackbarHostState = snackbarHostState,
            onBackClick = onBackClick,
            onOptionClick = { option ->
                viewModel.onAction(option.action)
            },
        )
    }
}

internal suspend fun collectSettingsDetailEffects(
    effects: Flow<SettingsEffect?>,
    section: SettingsSection,
    snackbarHostState: SnackbarHostState,
    saveFailedMessage: String,
    onBackClick: () -> Unit,
    onHandled: (SettingsEffect) -> Unit,
) {
    effects.collectLatest { effect ->
        if (effect == null || effect.section != section) return@collectLatest
        when (effect) {
            is SettingsEffect.SelectionSaved -> onBackClick()

            is SettingsEffect.SaveFailed -> {
                snackbarHostState.showSnackbar(
                    saveFailedMessage,
                    withDismissAction = true,
                    duration = SnackbarDuration.Short,
                )
                currentCoroutineContext().ensureActive()
            }
        }
        onHandled(effect)
    }
}
