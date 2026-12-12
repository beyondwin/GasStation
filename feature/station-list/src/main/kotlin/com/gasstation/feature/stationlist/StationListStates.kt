package com.gasstation.feature.stationlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveArtwork
import com.gasstation.core.designsystem.component.DriveStatusIcon
import com.gasstation.core.designsystem.component.GasStationComparisonRow
import com.gasstation.core.designsystem.component.GasStationGuidanceCard
import com.gasstation.core.designsystem.R as DesignR

internal const val STATION_LIST_SKELETON_ROW_TAG = "station-list-skeleton-row"
internal const val STATION_LIST_PERMISSION_GUIDANCE_TAG = "station-list-permission-guidance"

@Composable
internal fun PermissionRequired(permissionAction: PermissionAction, modifier: Modifier = Modifier, onPermissionAction: () -> Unit) {
    val actionLabel = when (permissionAction) {
        PermissionAction.Request -> stringResource(R.string.station_list_permission_action)
        PermissionAction.OpenAppSettings -> stringResource(R.string.station_list_permission_settings_action)
    }
    BrandedStateContainer(
        modifier = modifier.testTag(STATION_LIST_PERMISSION_GUIDANCE_TAG),
    ) {
        GasStationGuidanceCard(
            title = stringResource(
                if (permissionAction ==
                    PermissionAction.Request
                ) {
                    R.string.station_list_permission_required_title
                } else {
                    R.string.station_list_permission_denied_title
                },
            ),
            body = stringResource(
                if (permissionAction ==
                    PermissionAction.Request
                ) {
                    R.string.station_list_permission_required_body
                } else {
                    R.string.station_list_permission_denied_body
                },
            ),
            actionLabel = actionLabel,
            onAction = onPermissionAction,
            leadingContent = { DriveArtwork(DesignR.drawable.drive_location, Modifier.size(136.dp)) },
        )
    }
}

@Composable
internal fun GpsRequired(modifier: Modifier = Modifier, onOpenLocationSettings: () -> Unit) {
    BrandedStateContainer(modifier = modifier) {
        GasStationGuidanceCard(
            title = stringResource(R.string.station_list_gps_required_title),
            body = stringResource(R.string.station_list_gps_required_body),
            actionLabel = stringResource(R.string.station_list_gps_settings_action),
            onAction = onOpenLocationSettings,
            leadingContent = { DriveArtwork(DesignR.drawable.drive_location, Modifier.size(136.dp)) },
        )
    }
}

@Composable
internal fun LoadingState(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.station_list_loading_title)
    LazyColumn(
        modifier = modifier.semantics { contentDescription = loadingLabel },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp)
                Text(loadingLabel, style = GasStationTheme.typography.chip)
            }
        }
        items(5) {
            GasStationComparisonRow(
                modifier = Modifier.testTag(STATION_LIST_SKELETON_ROW_TAG).height(96.dp),
                leading = { LoadingPlaceholder(46.dp, 46.dp) },
                primary = {
                    LoadingPlaceholder(112.dp, 26.dp)
                    LoadingPlaceholder(152.dp, 15.dp)
                },
                trailing = {},
            )
        }
    }
}

@Composable
private fun LoadingPlaceholder(width: Dp, height: Dp) {
    Box(
        Modifier
            .size(width, height)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
internal fun FailureState(reason: StationListFailureReason, onAction: (StationListAction) -> Unit, modifier: Modifier = Modifier) {
    val content = reason.toFailureCardContent()

    BrandedStateContainer(modifier = modifier) {
        GasStationGuidanceCard(
            leadingContent = {
                when (reason) {
                    StationListFailureReason.LocationFailed, StationListFailureReason.LocationTimedOut ->
                        DriveArtwork(DesignR.drawable.drive_location, Modifier.size(136.dp))

                    StationListFailureReason.RefreshTimedOut -> DriveStatusIcon(DesignR.drawable.drive_clock)

                    else -> DriveStatusIcon()
                }
            },
            title = content.title,
            body = content.body,
            actionLabel = stringResource(R.string.station_list_retry_action),
            onAction = { onAction(StationListAction.RetryClicked) },
        )
    }
}

@Composable
internal fun EmptyState(uiState: StationListUiState, onAction: (StationListAction) -> Unit, modifier: Modifier = Modifier) {
    val reset = uiState.preferences?.hasCustomSearchFilters == true
    GasStationGuidanceCard(
        modifier = modifier,
        leadingContent = { DriveStatusIcon(DesignR.drawable.drive_search) },
        title = stringResource(R.string.station_list_empty_title),
        body = stringResource(R.string.station_list_empty_body),
        actionEnabled = !uiState.pendingPreferenceWrite,
        actionLabel = stringResource(if (reset) R.string.station_list_reset else R.string.station_list_retry_action),
        onAction = { onAction(if (reset) StationListAction.ResetSearchFiltersRequested else StationListAction.RetryClicked) },
    )
}

@Composable
private fun BrandedStateContainer(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val spacing = GasStationTheme.spacing
    Box(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(spacing.space16),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private data class StationListFailureCardContent(val title: String, val body: String)

@Composable
private fun StationListFailureReason.toFailureCardContent(): StationListFailureCardContent = when (this) {
    StationListFailureReason.ObservationFailed -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_observation_failed_title),
        body = stringResource(R.string.station_list_observation_failed_body),
    )

    StationListFailureReason.PreferencesFailed -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_preferences_failed_title),
        body = stringResource(R.string.station_list_preferences_failed_body),
    )

    StationListFailureReason.LocationTimedOut -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_location_timeout_title),
        body = stringResource(R.string.station_list_location_timeout_body),
    )

    StationListFailureReason.LocationFailed -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_location_failed_title),
        body = stringResource(R.string.station_list_location_failed_body),
    )

    StationListFailureReason.RefreshTimedOut -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_refresh_timeout_title),
        body = stringResource(R.string.station_list_refresh_timeout_body),
    )

    StationListFailureReason.RefreshFailed -> StationListFailureCardContent(
        title = stringResource(R.string.station_list_refresh_failed_title),
        body = stringResource(R.string.station_list_refresh_failed_body),
    )
}
