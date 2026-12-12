package com.gasstation.feature.settings

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveChoice
import com.gasstation.core.designsystem.component.driveEdge

internal const val SETTINGS_SELECTED_CHECK_TAG = "settings-selected-check"
internal const val SETTINGS_OPTIONS_GROUP_TAG = "settings-options-group"
internal const val SETTINGS_BRAND_LOGO_TAG_PREFIX = "settings-brand-logo-"
internal const val SETTINGS_OPTION_TAG_PREFIX = "settings-option-"

internal fun settingsOptionTestTag(enumName: String): String = "$SETTINGS_OPTION_TAG_PREFIX$enumName"

@Composable
fun SettingsDetailScreen(
    section: SettingsSection,
    options: List<SettingOptionUiModel>,
    isSaving: Boolean,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBackClick: () -> Unit,
    onOptionClick: (SettingOptionUiModel) -> Unit,
) {
    BlockBackWhileSaving(enabled = isSaving)
    SettingsStateScaffold(
        section = section,
        onBackClick = onBackClick,
        backEnabled = !isSaving,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(snackbarData = data, shape = RoundedCornerShape(15.dp))
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(SETTINGS_OPTIONS_GROUP_TAG).selectableGroup(),
            contentPadding = PaddingValues(start = driveEdge(), end = driveEdge(), top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Text(
                    text = stringResource(section.subtitleResId),
                    style = GasStationTheme.typography.body.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
            items(options, key = SettingOptionUiModel::key) { option ->
                val saving = isSaving && option.isSelected
                DriveChoice(
                    label = option.label.resolve(LocalContext.current),
                    selected = option.isSelected,
                    onClick = { onOptionClick(option) },
                    modifier = Modifier.testTag(settingsOptionTestTag(option.key)).semantics {
                        if (saving) liveRegion = LiveRegionMode.Polite
                    },
                    brand = option.brandIconBrand,
                    enabled = !isSaving,
                    saving = saving,
                    savingLabel = if (saving) stringResource(R.string.settings_saving) else null,
                    logoModifier = Modifier.testTag("$SETTINGS_BRAND_LOGO_TAG_PREFIX${option.key}"),
                    checkModifier = Modifier.testTag(SETTINGS_SELECTED_CHECK_TAG),
                )
            }
        }
    }
}

@Composable
private fun BlockBackWhileSaving(enabled: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val dispatcherOwner = remember(context) { context.findOnBackPressedDispatcherOwner() }
    val callback = remember {
        object : OnBackPressedCallback(enabled) {
            override fun handleOnBackPressed() = Unit
        }
    }

    SideEffect {
        callback.isEnabled = enabled
    }
    DisposableEffect(dispatcherOwner, lifecycleOwner) {
        dispatcherOwner?.onBackPressedDispatcher?.addCallback(lifecycleOwner, callback)
        onDispose(callback::remove)
    }
}

private tailrec fun Context.findOnBackPressedDispatcherOwner(): OnBackPressedDispatcherOwner? = when (this) {
    is OnBackPressedDispatcherOwner -> this
    is ContextWrapper -> baseContext.findOnBackPressedDispatcherOwner()
    else -> null
}
