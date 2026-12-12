package com.gasstation.feature.stationlist

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.GasStationBackground
import com.gasstation.core.designsystem.component.GasStationRowDivider
import com.gasstation.core.designsystem.component.GasStationStatusBanner
import com.gasstation.core.designsystem.component.GasStationStatusTone
import com.gasstation.core.designsystem.component.GasStationTopBar
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.gasStationFuelTypeLabel

internal const val STATION_LIST_OBSERVATION_FAILURE_TAG = "station-list-observation-failure"
internal const val STATION_LIST_PULL_REFRESH_TAG = "station-list-pull-refresh"
internal const val STATION_LIST_DECISION_SUMMARY_TAG = "station-list-decision-summary"
internal const val STATION_LIST_REFRESH_RAIL_TAG = "station-list-refresh-rail"
internal const val STATION_LIST_TITLE_TAG = "station-list-title"

@Composable
internal fun StationListScreen(
    uiState: StationListUiState,
    snackbarHostState: SnackbarHostState,
    permissionAction: PermissionAction = PermissionAction.Request,
    onAction: (StationListAction) -> Unit,
    onPermissionAction: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onFirstContentDrawn: () -> Unit = {},
) {
    val currentOnFirstContentDrawn by rememberUpdatedState(onFirstContentDrawn)
    val hasFirstUsableContent = uiState.hasFirstUsableContent()

    LaunchedEffect(hasFirstUsableContent) {
        if (hasFirstUsableContent) {
            withFrameNanos { }
            currentOnFirstContentDrawn()
        }
    }
    GasStationBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag(STATION_LIST_ROOT_TAG)
            .semantics {
                testTagsAsResourceId = true
            },
    ) {
        // Discard the entire results subtree when access changes, including outgoing content.
        key(uiState.permissionState, uiState.isGpsEnabled) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                contentWindowInsets = WindowInsets(0),
                topBar = {
                    if (uiState.toBodyState() != StationListBodyState.Results) {
                        GasStationTopBar(title = {
                            Text(stringResource(R.string.station_list_title), Modifier.testTag(STATION_LIST_TITLE_TAG))
                        })
                    }
                },
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(snackbarData = data, shape = RoundedCornerShape(15.dp))
                    }
                },
            ) { innerPadding ->
                AnimatedContent(
                    targetState = uiState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentKey = { state -> state.toBodyState() },
                    transitionSpec = { subtleContentTransform() },
                    label = "station-list-body",
                ) { stateSnapshot ->
                    val fillModifier = Modifier.fillMaxSize()
                    when (val bodyState = stateSnapshot.toBodyState()) {
                        StationListBodyState.PermissionRequired -> PermissionRequired(
                            permissionAction = permissionAction,
                            modifier = fillModifier,
                            onPermissionAction = onPermissionAction,
                        )

                        StationListBodyState.GpsRequired -> GpsRequired(fillModifier, onOpenLocationSettings)

                        StationListBodyState.InitialLoading -> LoadingState(modifier = fillModifier)

                        is StationListBodyState.Failure -> FailureState(
                            reason = bodyState.reason,
                            modifier = fillModifier,
                            onAction = onAction,
                        )

                        StationListBodyState.Results -> StationListResultsPane(stateSnapshot, onAction, fillModifier)
                    }
                }
            }
        }
    }
}

@Composable
private fun StationListContent(uiState: StationListUiState, onAction: (StationListAction) -> Unit, modifier: Modifier = Modifier) {
    val preferences = requireNotNull(uiState.preferences) {
        "Results require ready user preferences"
    }
    val banners = StationListBannerModel.from(uiState)
    val emptyStateOffersRetry = uiState.stations.isEmpty() && !preferences.hasCustomSearchFilters
    val spacing = GasStationTheme.spacing
    val decisionSummary = StationListDecisionSummary.from(uiState.stations)
    val fuel = preferences.fuelType.gasStationFuelTypeLabel().resolve(LocalContext.current)
    val edge = driveEdge()
    val sticky = LocalDensity.current.fontScale <= 1.25f
    val filters: @Composable () -> Unit = {
        StationListFilterRail(uiState, onAction)
    }

    val listState = rememberLazyListState()
    var litres by remember { mutableIntStateOf(40) }
    var targetId by remember(preferences, uiState.currentCoordinates) { mutableStateOf<String?>(null) }
    val firstRow = 3 + banners.size + if (uiState.isRefreshing || uiState.isLoading) 1 else 0
    LaunchedEffect(targetId, uiState.stations, firstRow) {
        val target = targetId ?: return@LaunchedEffect
        val index = uiState.stations.indexOfFirst { it.id == target }
        if (index >= 0) {
            val inset = if (sticky) listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "filters" }?.size ?: 0 else 0
            listState.scrollToItem(firstRow + index, -inset)
        }
        targetId = null
    }
    LazyColumn(
        state = listState,
        modifier = modifier.background(MaterialTheme.colorScheme.surface).testTag("station-list-items"),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        item(key = "location-summary") {
            QueryContextSummary(uiState, decisionSummary, fuel, onAction, litres, { litres = it }) { targetId = it }
        }
        if (sticky) {
            stickyHeader(key = "filters") { filters() }
        } else {
            item(key = "filters") { filters() }
        }
        if (uiState.isRefreshing || uiState.isLoading) {
            item { RefreshingStatusRail(Modifier.padding(horizontal = edge).testTag(STATION_LIST_REFRESH_RAIL_TAG)) }
        }
        items(
            items = banners,
            key = { banner -> "${banner.titleResId}_${banner.detailResId ?: 0}_${banner.detailArg ?: ""}" },
        ) { banner ->
            val bannerDetail = banner.detailResId?.let { resId ->
                if (banner.detailArg != null) stringResource(resId, banner.detailArg) else stringResource(resId)
            }
            GasStationStatusBanner(
                modifier = Modifier
                    .padding(horizontal = edge, vertical = spacing.space4)
                    .animateContentSize()
                    .then(
                        if (banner.titleResId == R.string.station_list_observation_failed_title) {
                            Modifier.testTag(STATION_LIST_OBSERVATION_FAILURE_TAG)
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        } else {
                            Modifier
                        },
                    ),
                text = stringResource(banner.titleResId),
                detail = bannerDetail,
                tone = banner.tone.toStatusTone(),
                action = if (!emptyStateOffersRetry && banner.titleResId == R.string.station_list_observation_failed_title) {
                    {
                        TextButton(
                            modifier = Modifier.testTag("station-list-retry-observation"),
                            onClick = { onAction(StationListAction.RetryClicked) },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        ) { Text(stringResource(R.string.station_list_retry_action), style = GasStationTheme.typography.chip) }
                    }
                } else {
                    null
                },
            )
        }
        if (decisionSummary != null) {
            item(key = "sort") {
                StationSortBar(uiState, decisionSummary.count, onAction)
            }
        }
        if (uiState.stations.isEmpty()) {
            item {
                EmptyState(uiState = uiState, onAction = onAction, modifier = Modifier.animateContentSize())
            }
        } else {
            itemsIndexed(
                items = uiState.stations,
                key = { _, station -> station.id },
            ) { index, station ->
                StationCard(
                    station = station,
                    fuelTypeLabel = fuel,
                    modifier = Modifier.padding(start = edge, end = edge - 10.dp),
                    onClick = { onAction(StationListAction.StationClicked(station)) },
                    onWatchToggle = {
                        onAction(
                            StationListAction.WatchToggled(
                                stationId = station.id,
                                watched = !station.isWatched,
                            ),
                        )
                    },
                )
                if (index < uiState.stations.lastIndex) {
                    GasStationRowDivider(Modifier.padding(horizontal = edge))
                }
            }
        }
    }
}

@Composable
private fun StationListResultsPane(uiState: StationListUiState, onAction: (StationListAction) -> Unit, modifier: Modifier = Modifier) {
    val pullToRefreshState = rememberPullToRefreshState()
    val showTopLoadingRail = uiState.isRefreshing || uiState.isLoading

    PullToRefreshBox(
        isRefreshing = showTopLoadingRail,
        onRefresh = { onAction(StationListAction.RefreshRequested) },
        state = pullToRefreshState,
        modifier = modifier.background(driveSkyTop()).statusBarsPadding().testTag(STATION_LIST_PULL_REFRESH_TAG),
        indicator = {
            if (!showTopLoadingRail && pullToRefreshState.distanceFraction > 0f) {
                PullToRefreshDefaults.Indicator(
                    modifier = Modifier.align(Alignment.TopCenter),
                    state = pullToRefreshState,
                    isRefreshing = false,
                    containerColor = ColorBlack,
                    color = ColorYellow,
                )
            }
        },
    ) {
        StationListContent(uiState, onAction, Modifier.fillMaxSize())
    }
}

@Composable
private fun RefreshingStatusRail(modifier: Modifier = Modifier) {
    GasStationStatusBanner(
        text = stringResource(R.string.station_list_refresh_rail_title),
        detail = stringResource(R.string.station_list_refresh_rail_body),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        tone = GasStationStatusTone.Info,
    )
}

private fun subtleContentTransform(): ContentTransform = fadeIn(animationSpec = tween(durationMillis = 180)) +
    slideInVertically(animationSpec = tween(durationMillis = 220), initialOffsetY = { it / 14 }) togetherWith
    fadeOut(animationSpec = tween(durationMillis = 140)) +
    slideOutVertically(animationSpec = tween(durationMillis = 180), targetOffsetY = { -it / 18 })

private fun StationListBannerTone.toStatusTone(): GasStationStatusTone = when (this) {
    StationListBannerTone.Neutral -> GasStationStatusTone.Neutral
    StationListBannerTone.Info -> GasStationStatusTone.Info
    StationListBannerTone.Warning -> GasStationStatusTone.Warning
    StationListBannerTone.Error -> GasStationStatusTone.Error
}
