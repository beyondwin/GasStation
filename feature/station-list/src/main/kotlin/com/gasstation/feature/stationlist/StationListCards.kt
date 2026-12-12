package com.gasstation.feature.stationlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorGray2
import com.gasstation.core.designsystem.ColorSupportError
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportInfoOnDark
import com.gasstation.core.designsystem.GAS_STATION_WON_UNIT
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveBookmark
import com.gasstation.core.designsystem.component.DrivePrice
import com.gasstation.core.designsystem.component.GasStationBrandLogoTile
import com.gasstation.core.designsystem.component.UrbanSignalTokens
import com.gasstation.core.designsystem.R as DesignR

internal const val STATION_LIST_ROW_TAG = "station-list-row"
internal const val STATION_LIST_METRIC_ROW_TAG = "station-list-metric-row"
internal const val STATION_LIST_CARD_TITLE_TAG = "station-list-card-title"
internal const val STATION_LIST_PRICE_CHANGE_TAG = "station-list-price-change"

@Composable
internal fun StationCard(
    station: StationListItemUiModel,
    fuelTypeLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onWatchToggle: () -> Unit,
) {
    val large = LocalDensity.current.fontScale > 1.2f
    val width = LocalWindowInfo.current.containerDpSize.width
    val small = width <= 375.dp
    val history = station.priceHistory.presentation()
    val change = when (val delta = station.priceHistory) {
        is StationListPriceHistoryUiModel.Increased -> pluralStringResource(R.plurals.station_list_up, delta.amountWon, delta.amountWon)
        is StationListPriceHistoryUiModel.Decreased -> pluralStringResource(R.plurals.station_list_down, delta.amountWon, delta.amountWon)
        else -> history.label
    }
    val standardUnit = station.priceUnitLabel == GAS_STATION_WON_UNIT
    val unit = if (standardUnit) stringResource(R.string.station_list_won) else station.priceUnitLabel
    val description = listOf(
        if (standardUnit) stringResource(R.string.station_list_price_spoken, station.priceNumberLabel) else station.priceLabel,
        station.distanceLabel,
        station.name,
        station.brandLabel,
        fuelTypeLabel,
        change,
    ).joinToString(", ")
    val info = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(if (small) 5.dp else 8.dp)) {
                DrivePrice(
                    station.priceNumberLabel,
                    unit,
                    Modifier.testTag(STATION_LIST_METRIC_ROW_TAG).align(Alignment.CenterVertically),
                    size = when {
                        width <= 340.dp && !large -> 24
                        small || large -> 27
                        else -> 29
                    },
                    unitSize = 14,
                    standalone = false,
                )
                PriceDeltaIndicator(history, Modifier.align(Alignment.CenterVertically).testTag(STATION_LIST_PRICE_CHANGE_TAG))
            }
            Text(
                station.name,
                Modifier.testTag(STATION_LIST_CARD_TITLE_TAG),
                style = GasStationTheme.typography.body.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    lineBreak = androidx.compose.ui.text.style.LineBreak.Heading,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val logo = @Composable {
        GasStationBrandLogoTile(
            station.brand,
            stringResource(R.string.station_list_brand_description, station.brandLabel),
            tileSize = if (small) 40.dp else 46.dp,
            logoSize = if (small) 32.dp else 38.dp,
        )
    }
    val distance = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (width > 340.dp || large) {
                Icon(painterResource(DesignR.drawable.drive_route), null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.outline)
            }
            Text(
                station.distanceLabel,
                style = GasStationTheme.typography.metricValue.copy(
                    fontSize = if (small) 14.sp else 15.sp,
                    lineHeight = 21.sp,
                    letterSpacing = (-0.3).sp,
                ),
            )
        }
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = if (large) Alignment.Top else Alignment.CenterVertically) {
        val body = Modifier.weight(1f).heightIn(min = UrbanSignalTokens.mainRowMinHeight)
            .testTag(STATION_LIST_ROW_TAG)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.station_list_directions), onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 12.dp)
        if (large) {
            Column(body, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                logo()
                info()
                distance()
            }
        } else {
            Row(
                body,
                horizontalArrangement = Arrangement.spacedBy(if (small) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                logo()
                Column(Modifier.weight(1f)) { info() }
                distance()
            }
        }
        WatchToggleButton(station.name, station.isWatched, onWatchToggle)
    }
}

private data class PriceHistoryPresentation(val label: String, val tone: PriceDeltaTone)

@Composable
private fun StationListPriceHistoryUiModel.presentation(): PriceHistoryPresentation = when (this) {
    StationListPriceHistoryUiModel.Unavailable -> PriceHistoryPresentation(
        stringResource(R.string.station_list_price_history_unavailable),
        toTone(),
    )

    StationListPriceHistoryUiModel.Unchanged -> PriceHistoryPresentation(
        stringResource(R.string.station_list_price_history_unchanged),
        toTone(),
    )

    is StationListPriceHistoryUiModel.Increased -> PriceHistoryPresentation(
        pluralStringResource(R.plurals.station_list_price_history_increased, amountWon, amountWon),
        toTone(),
    )

    is StationListPriceHistoryUiModel.Decreased -> PriceHistoryPresentation(
        pluralStringResource(R.plurals.station_list_price_history_decreased, amountWon, amountWon),
        toTone(),
    )
}

@Composable
private fun PriceDeltaIndicator(history: PriceHistoryPresentation, modifier: Modifier = Modifier) {
    val typography = GasStationTheme.typography
    val (label, tone) = history
    val stockColor = tone.toColor()
    val darkCanvas = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val color = when (tone) {
        PriceDeltaTone.Rise -> if (darkCanvas) MaterialTheme.colorScheme.error else stockColor

        PriceDeltaTone.Fall -> if (darkCanvas) {
            ColorSupportInfoOnDark
        } else {
            stockColor
        }

        PriceDeltaTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Text(
        text = label,
        modifier = modifier,
        style = typography.meta.copy(fontWeight = FontWeight.Bold),
        color = color,
    )
}

@Composable
private fun WatchToggleButton(name: String, watched: Boolean, onClick: () -> Unit) {
    val watchSavedLabel = stringResource(R.string.station_list_watch_saved)
    val watchNotSavedLabel = stringResource(R.string.station_list_watch_not_saved)
    val watchActionLabel = stringResource(if (watched) R.string.station_list_unsave else R.string.station_list_watch_action, name)

    IconButton(
        modifier = Modifier
            .testTag(STATION_LIST_WATCH_TOGGLE_TAG)
            .semantics {
                contentDescription = watchActionLabel
                selected = watched
                stateDescription = if (watched) {
                    watchSavedLabel
                } else {
                    watchNotSavedLabel
                }
            },
        onClick = onClick,
    ) {
        DriveBookmark(watched)
    }
}

internal fun PriceDeltaTone.toColor(): Color = when (this) {
    PriceDeltaTone.Rise -> ColorSupportError
    PriceDeltaTone.Fall -> ColorSupportInfo
    PriceDeltaTone.Neutral -> ColorGray2
}
