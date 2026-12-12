package com.gasstation.feature.watchlist

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportInfoOnDark
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveArtwork
import com.gasstation.core.designsystem.component.DriveBookmark
import com.gasstation.core.designsystem.component.DrivePrice
import com.gasstation.core.designsystem.component.GasStationBrandLogoTile
import com.gasstation.core.designsystem.component.GasStationRowDivider
import com.gasstation.core.designsystem.component.UrbanSignalTokens
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.gasStationFuelTypeLabel
import com.gasstation.core.designsystem.gasStationPriceDigits
import com.gasstation.core.model.MoneyWon
import com.gasstation.core.designsystem.R as DesignR

@Composable
fun WatchlistScreen(
    uiState: WatchlistUiState,
    onAction: (WatchlistAction) -> Unit,
    onNavigateNearby: () -> Unit,
    onDirections: (WatchlistItemUiModel) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val compact = LocalWindowInfo.current.containerDpSize.height <= 833.dp && LocalDensity.current.fontScale <= 1.15f
    Scaffold(
        modifier = Modifier.testTag(WATCHLIST_ROOT_TAG).semantics { testTagsAsResourceId = true },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(snackbarData = data, shape = RoundedCornerShape(15.dp))
            }
        },
        topBar = {
            val count = if (uiState.isLoading || uiState.loadFailed) null else uiState.summary.count
            WatchlistTitle(count, compact, uiState.sortByPrice) { onAction(WatchlistAction.ToggleSort) }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
        when {
            uiState.isLoading -> WatchlistLoadingState(modifier = contentModifier)

            uiState.loadFailed -> WatchlistLoadFailureState(
                onRetry = { onAction(WatchlistAction.RetryLoad) },
                modifier = contentModifier,
            )

            uiState.stations.isEmpty() -> EmptyWatchlist(
                onNavigateNearby = onNavigateNearby,
                modifier = contentModifier,
            )

            else -> SavedStations(uiState, compact, onAction, onDirections, contentModifier)
        }
    }
}

@Composable
private fun WatchlistTitle(count: Int?, compact: Boolean, byPrice: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = if (compact) 48.dp else 58.dp)
            .padding(horizontal = driveEdge()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.watchlist_title),
            Modifier.weight(1f).semantics { heading() },
            style = GasStationTheme.typography.topBarTitle,
        )
        if (count != null) {
            val saved = pluralStringResource(R.plurals.watchlist_summary_count, count, count)
            Text(
                count.toString(),
                modifier = Modifier.semantics { contentDescription = saved },
                color = MaterialTheme.colorScheme.outline,
                style = GasStationTheme.typography.metricValue.copy(fontSize = 17.sp, lineHeight = 22.sp),
            )
        }
        if (count != null && count > 1) {
            TextButton(onClick = toggle, modifier = Modifier.heightIn(min = 48.dp).testTag("watchlist-sort")) {
                Text(
                    stringResource(if (byPrice) R.string.watchlist_price_order else R.string.watchlist_saved_order),
                    style = GasStationTheme.typography.chip,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun SavedStations(
    uiState: WatchlistUiState,
    compact: Boolean,
    onAction: (WatchlistAction) -> Unit,
    onDirections: (WatchlistItemUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = driveEdge()
    val fuel = checkNotNull(uiState.fuelType).gasStationFuelTypeLabel().resolve(LocalContext.current)
    LazyColumn(
        modifier = modifier.testTag(WATCHLIST_LIST_TAG),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        item(key = "watchlist-summary") {
            WatchlistSummary(uiState.summary, fuel, compact, uiState.demo, Modifier.padding(horizontal = edge))
        }
        itemsIndexed(uiState.stations, key = { _, station -> station.id }) { index, station ->
            WatchlistRow(
                station = station,
                onDirections = { onDirections(station) },
                onRemove = { onAction(WatchlistAction.RemoveClicked(station.id)) },
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(180),
                    placementSpec = tween(180),
                    fadeOutSpec = tween(180),
                ),
            )
            if (index < uiState.stations.lastIndex) GasStationRowDivider(Modifier.padding(horizontal = edge))
        }
    }
}

@Composable
private fun WatchlistSummary(
    summary: WatchlistSummaryUiModel,
    fuel: String,
    compact: Boolean,
    demo: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val showArt = LocalDensity.current.fontScale <= 1.15f
    Row(
        modifier.fillMaxWidth()
            .padding(top = if (compact) 2.dp else 6.dp, bottom = 5.dp)
            .background(colors.surfaceVariant, RoundedCornerShape(19.dp))
            .padding(horizontal = 16.dp, vertical = if (compact) 2.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            FlowRow(maxItemsInEachRow = if (compact) 2 else 1, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    stringResource(R.string.watchlist_fuel_context, fuel),
                    Modifier.align(Alignment.CenterVertically),
                    style = GasStationTheme.typography.chip,
                )
                if (summary.averagePriceWon != null) {
                    DrivePrice(
                        digits = MoneyWon(summary.averagePriceWon).gasStationPriceDigits(),
                        unit = stringResource(R.string.watchlist_per_litre),
                        size = if (compact) 26 else 33,
                        unitSize = if (compact) 13 else 15,
                        color = if (colors.surface.luminance() < 0.5f) ColorYellow else colors.onSurface,
                    )
                } else {
                    Text(stringResource(R.string.watchlist_no_price), style = GasStationTheme.typography.sectionTitle)
                }
            }
            Text(
                stringResource(R.string.watchlist_coverage, summary.count, summary.pricedCount, summary.staleCount),
                style = GasStationTheme.typography.meta,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = if (demo) {
                    stringResource(R.string.watchlist_demo)
                } else {
                    summary.latestSeenAt?.let { latest ->
                        stringResource(R.string.watchlist_summary_latest_seen, latest.toWatchlistLastSeenLabel())
                    } ?: stringResource(R.string.watchlist_summary_no_seen)
                },
                color = colors.onSurfaceVariant,
                style = GasStationTheme.typography.meta,
            )
        }
        if (showArt) DriveArtwork(DesignR.drawable.drive_bookmark, Modifier.size(if (compact) 54.dp else 86.dp))
    }
}

@Composable
internal fun WatchlistRow(
    station: WatchlistItemUiModel,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onDirections: () -> Unit = {},
) {
    val compact = LocalWindowInfo.current.containerDpSize.width <= 375.dp
    val stacked = LocalDensity.current.fontScale > 1.15f
    val edge = driveEdge()
    Row(
        modifier.fillMaxWidth().heightIn(min = UrbanSignalTokens.compactRowMinHeight)
            .testTag(WATCHLIST_ROW_TAG)
            .clickable(onClickLabel = stringResource(R.string.watchlist_directions), onClick = onDirections)
            .padding(start = edge, end = edge - 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = if (stacked) Alignment.Top else Alignment.CenterVertically,
    ) {
        if (stacked) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SavedBrand(station, compact)
                StationMetrics(station)
                Distance(station)
            }
        } else {
            SavedBrand(station, compact)
            StationMetrics(station, Modifier.weight(1f).padding(horizontal = if (compact) 9.dp else 12.dp))
            Distance(station)
        }
        val saved = stringResource(R.string.watchlist_saved_state_description)
        val remove = stringResource(R.string.watchlist_remove_description, station.name)
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(UrbanSignalTokens.minimumTouchTarget)
                .testTag(WATCHLIST_REMOVE_TAG_PREFIX + station.id)
                .semantics {
                    selected = true
                    stateDescription = saved
                    contentDescription = remove
                },
        ) {
            DriveBookmark(saved = true)
        }
    }
}

@Composable
private fun SavedBrand(station: WatchlistItemUiModel, compact: Boolean) {
    GasStationBrandLogoTile(
        brand = station.brand,
        contentDescription = stringResource(R.string.watchlist_brand_description, station.brandLabel),
        tileSize = if (compact) UrbanSignalTokens.compactLogoTileSize else UrbanSignalTokens.mainLogoTileSize,
        logoSize = if (compact) UrbanSignalTokens.compactLogoSize else UrbanSignalTokens.mainLogoSize,
    )
}

@Composable
private fun Distance(station: WatchlistItemUiModel) {
    val compact = LocalWindowInfo.current.containerDpSize.width <= 375.dp
    Text(
        station.distanceLabel ?: return,
        style = GasStationTheme.typography.metricValue.copy(
            fontSize = if (compact) 14.sp else 15.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.3).sp,
        ),
    )
}

@Composable
private fun StationMetrics(station: WatchlistItemUiModel, modifier: Modifier = Modifier) {
    val width = LocalWindowInfo.current.containerDpSize.width
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (station.priceNumberLabel == null) {
            Text(stringResource(R.string.watchlist_no_price), style = GasStationTheme.typography.cardTitle)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(if (width <= 375.dp) 5.dp else 8.dp)) {
                DrivePrice(
                    digits = station.priceNumberLabel,
                    unit = stringResource(R.string.watchlist_won),
                    size = if (width <= 340.dp) 24 else 28,
                    unitSize = 14,
                )
                PriceDelta(station, Modifier.align(Alignment.CenterVertically).padding(top = 4.dp))
            }
        }
        Text(
            station.name,
            style = GasStationTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 20.sp, lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = when {
                station.priceWon == null -> stringResource(R.string.watchlist_price_unavailable)
                station.lastSeenAt == null -> stringResource(R.string.watchlist_summary_no_seen)
                else -> stringResource(R.string.watchlist_last_seen, station.lastSeenLabel)
            },
            style = GasStationTheme.typography.meta,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun PriceDelta(station: WatchlistItemUiModel, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val tone = station.priceDeltaTone
    if (tone == WatchlistPriceDeltaTone.Unavailable || tone == WatchlistPriceDeltaTone.Neutral) {
        val text = if (tone == WatchlistPriceDeltaTone.Unavailable) {
            R.string.watchlist_delta_unavailable
        } else {
            R.string.watchlist_price_delta_neutral
        }
        Text(stringResource(text), modifier, style = GasStationTheme.typography.meta, color = colors.outline)
        return
    }
    val up = tone == WatchlistPriceDeltaTone.Rise
    val amount = requireNotNull(station.priceDeltaWon)
    val label = pluralStringResource(
        if (up) R.plurals.watchlist_price_delta_rise else R.plurals.watchlist_price_delta_fall,
        amount,
        amount,
    )
    Text(
        pluralStringResource(if (up) R.plurals.watchlist_rise else R.plurals.watchlist_fall, amount, amount),
        modifier.clearAndSetSemantics { contentDescription = label },
        color = when {
            up -> colors.error
            colors.surface.luminance() < 0.5f -> ColorSupportInfoOnDark
            else -> ColorSupportInfo
        },
        style = GasStationTheme.typography.chip.copy(fontSize = 13.sp, lineHeight = 18.sp),
    )
}
