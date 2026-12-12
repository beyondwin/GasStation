package com.gasstation.feature.stationlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveArtwork
import com.gasstation.core.designsystem.component.DrivePrice
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.gasStationPriceDigits
import com.gasstation.core.designsystem.gasStationWonLabel
import com.gasstation.core.model.MoneyWon
import com.gasstation.core.model.SortOrder
import com.gasstation.core.designsystem.R as DesignR

internal const val STATION_LIST_QUERY_CONTEXT_TAG = "station-list-query-context"
internal const val STATION_LIST_QUERY_CONTEXT_LOCATION_ICON_TAG = "station-list-query-context-location-icon"
internal const val STATION_LIST_DECISION_COUNT_TAG = "station-list-decision-count"
internal const val STATION_LIST_DECISION_LOWEST_TAG = "station-list-decision-lowest"
internal const val STATION_LIST_DECISION_AVERAGE_TAG = "station-list-decision-average"
internal const val STATION_LIST_DECISION_SAVINGS_TAG = "station-list-decision-savings"

@Composable
private fun night() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
internal fun driveSkyTop() = if (night()) Color(0xFF24272D) else Color(0xFFFFEB74)

@Composable
internal fun driveSkyBottom() = if (night()) Color(0xFF35342E) else Color(0xFFFFDD10)

@Composable
internal fun QueryContextSummary(
    uiState: StationListUiState,
    summary: StationListDecisionSummary?,
    fuel: String,
    onAction: (StationListAction) -> Unit,
) {
    val edge = driveEdge()
    val ink = MaterialTheme.colorScheme.onSurface
    val address = uiState.currentAddressLabel?.trim()?.takeIf(String::isNotEmpty)
    Column(
        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(driveSkyTop(), driveSkyBottom())))
            .padding(bottom = 16.dp).testTag(STATION_LIST_QUERY_CONTEXT_TAG),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = edge, end = edge - 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painterResource(DesignR.drawable.drive_pin),
                null,
                Modifier.size(22.dp).testTag(STATION_LIST_QUERY_CONTEXT_LOCATION_ICON_TAG),
                tint = if (night()) ColorYellow else ink,
            )
            Text(
                address ?: stringResource(R.string.station_list_here),
                Modifier.weight(1f).testTag(STATION_LIST_TITLE_TAG).semantics { heading() },
                style = GasStationTheme.typography.cardTitle.copy(fontSize = 19.sp, lineHeight = 25.sp),
                color = ink,
            )
            IconButton(
                onClick = { onAction(StationListAction.RefreshRequested) },
                enabled = !uiState.isRefreshing && !uiState.isLoading,
            ) {
                Icon(painterResource(DesignR.drawable.drive_refresh), stringResource(R.string.station_list_action_refresh))
            }
        }
        if (summary != null) StationListDecisionSummaryStrip(summary, fuel)
    }
}

@Composable
internal fun StationListDecisionSummaryStrip(summary: StationListDecisionSummary, fuel: String, modifier: Modifier = Modifier) {
    val narrow = LocalConfiguration.current.screenWidthDp <= 375
    val large = LocalDensity.current.fontScale > 1.15f
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = if (night()) ColorYellow else ink
    val edge = driveEdge()
    val meta = GasStationTheme.typography.meta.copy(fontFeatureSettings = "tnum")
    Box(modifier.fillMaxWidth().heightIn(min = 143.dp).testTag(STATION_LIST_DECISION_SUMMARY_TAG)) {
        if (!large) {
            DriveArtwork(
                DesignR.drawable.drive_station,
                Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 10.dp)
                    .fillMaxWidth(if (narrow) 0.39f else 0.43f),
            )
        }
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = edge, top = 16.dp, bottom = 3.dp)
                .fillMaxWidth(if (large) 0.96f else 0.59f),
        ) {
            Text(
                stringResource(
                    if (summary.isLowestPriceTied) R.string.station_list_decision_tied_lowest else R.string.station_list_decision_lowest,
                    fuel,
                ),
                style = GasStationTheme.typography.chip,
                color = ink,
            )
            DrivePrice(
                MoneyWon(summary.lowestPriceWon).gasStationPriceDigits(),
                stringResource(R.string.station_list_litre),
                Modifier.testTag(STATION_LIST_DECISION_LOWEST_TAG),
                size = if (narrow || large) 44 else 49,
                unitSize = 18,
                color = accent,
            )
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (summary.averagePriceWon != null) {
                    Text(
                        stringResource(R.string.station_list_decision_average, summary.averagePriceWon.gasStationWonLabel()),
                        Modifier.testTag(STATION_LIST_DECISION_AVERAGE_TAG),
                        style = meta,
                        color = ink,
                    )
                    if (summary.savingsWon != null && summary.savingsWon > 0) {
                        Text(
                            stringResource(R.string.station_list_decision_savings, summary.savingsWon.gasStationWonLabel()),
                            Modifier.testTag(STATION_LIST_DECISION_SAVINGS_TAG).drawBehind {
                                drawLine(
                                    ink.copy(alpha = 0.5f),
                                    Offset(0f, size.height * 0.2f),
                                    Offset(0f, size.height * 0.8f),
                                    1.dp.toPx(),
                                )
                            }.padding(start = 7.dp),
                            style = meta,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Text(stringResource(R.string.station_list_single), style = meta, color = ink)
                }
            }
        }
    }
}

@Composable
internal fun StationSortBar(uiState: StationListUiState, count: Int, onAction: (StationListAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = driveEdge()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            pluralStringResource(R.plurals.station_list_decision_count, count, count),
            Modifier.weight(1f).testTag(STATION_LIST_DECISION_COUNT_TAG),
            style = GasStationTheme.typography.cardTitle.copy(fontFeatureSettings = "tnum"),
        )
        Row(
            Modifier.heightIn(min = 48.dp).testTag("station-list-sort")
                .clickable(
                    enabled = !uiState.pendingPreferenceWrite,
                    onClickLabel = stringResource(
                        if (uiState.preferences?.sortOrder ==
                            SortOrder.DISTANCE
                        ) {
                            R.string.station_list_sort_price
                        } else {
                            R.string.station_list_sort_distance
                        },
                    ),
                ) { onAction(StationListAction.SortToggleRequested) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(DesignR.drawable.drive_sort), null, Modifier.size(16.dp))
            Text(
                stringResource(
                    if (uiState.preferences?.sortOrder ==
                        SortOrder.DISTANCE
                    ) {
                        R.string.station_list_sort_distance
                    } else {
                        R.string.station_list_sort_price
                    },
                ),
                style = GasStationTheme.typography.chip,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
