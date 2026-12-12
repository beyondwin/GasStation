package com.gasstation.feature.watchlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportInfoOnDark
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveBookmark
import com.gasstation.core.designsystem.component.DrivePrice
import com.gasstation.core.designsystem.component.GasStationBrandLogoTile
import com.gasstation.core.designsystem.component.UrbanSignalTokens
import com.gasstation.core.designsystem.component.driveEdge

@Composable
internal fun WatchlistRow(station: WatchlistItemUiModel, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val compact = LocalWindowInfo.current.containerDpSize.width <= 375.dp
    val stacked = LocalDensity.current.fontScale > 1.15f
    val edge = driveEdge()
    Row(
        modifier.fillMaxWidth().heightIn(min = UrbanSignalTokens.compactRowMinHeight)
            .testTag(WATCHLIST_ROW_TAG)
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
        station.distanceLabel,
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
