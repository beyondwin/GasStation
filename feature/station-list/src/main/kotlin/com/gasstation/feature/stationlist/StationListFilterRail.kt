package com.gasstation.feature.stationlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.gasStationBrandFilterIconBrand
import com.gasstation.core.designsystem.gasStationBrandFilterLabel
import com.gasstation.core.designsystem.gasStationFuelTypeLabel
import com.gasstation.core.designsystem.gasStationSearchRadiusLabel
import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.SearchRadius
import com.gasstation.core.designsystem.R as DesignR

internal const val STATION_LIST_FILTER_RAIL_TAG = "station-list-filter-rail"
internal const val STATION_LIST_FILTER_CHEVRON_TAG_PREFIX = "station-list-filter-chevron-"

@Composable
internal fun StationListFilterRail(uiState: StationListUiState, onAction: (StationListAction) -> Unit, modifier: Modifier = Modifier) {
    val preferences = requireNotNull(uiState.preferences) {
        "Results require ready user preferences"
    }
    val context = LocalContext.current
    var expandedMenuName by rememberSaveable { mutableStateOf<String?>(null) }
    val expandedMenu = expandedMenuName?.let(StationListFilterMenuKind::valueOf)
    val dismissMenu = { expandedMenuName = null }

    val large = LocalDensity.current.fontScale > 1.25f
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    FlowRow(
        modifier = modifier.fillMaxWidth().background(driveSkyBottom()).background(MaterialTheme.colorScheme.surface, shape)
            .padding(horizontal = driveEdge()).padding(top = 12.dp).testTag(STATION_LIST_FILTER_RAIL_TAG),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (large) 2 else 3,
    ) {
        FilterMenuChip(
            modifier = Modifier.weight(1f),
            menuKind = StationListFilterMenuKind.Fuel,
            label = preferences.fuelType.gasStationFuelTypeLabel().resolve(context),
            testTag = STATION_LIST_FUEL_FILTER_TAG,
            expanded = expandedMenu == StationListFilterMenuKind.Fuel,
            onClick = { expandedMenuName = StationListFilterMenuKind.Fuel.name },
            enabled = !uiState.pendingPreferenceWrite,
        ) {
            StationListFilterMenu(
                expanded = true,
                title = stringResource(R.string.station_list_filter_fuel_title),
                options = FuelType.entries.map { fuelType ->
                    StationListFilterOption(
                        fuelType,
                        fuelType.gasStationFuelTypeLabel().resolve(context),
                        fuelType.name,
                    )
                },
                selected = preferences.fuelType,
                onDismissRequest = dismissMenu,
                onSelected = { fuelType ->
                    dismissMenu()
                    onAction(StationListAction.FuelTypeSelected(fuelType))
                },
            )
        }
        FilterMenuChip(
            modifier = Modifier.weight(1f),
            menuKind = StationListFilterMenuKind.Radius,
            label = preferences.searchRadius.gasStationSearchRadiusLabel().resolve(context),
            testTag = STATION_LIST_RADIUS_FILTER_TAG,
            expanded = expandedMenu == StationListFilterMenuKind.Radius,
            onClick = { expandedMenuName = StationListFilterMenuKind.Radius.name },
            enabled = !uiState.pendingPreferenceWrite,
        ) {
            StationListFilterMenu(
                expanded = true,
                title = stringResource(R.string.station_list_filter_radius_title),
                options = SearchRadius.entries.map { radius ->
                    StationListFilterOption(
                        radius,
                        radius.gasStationSearchRadiusLabel().resolve(context),
                        radius.name,
                    )
                },
                selected = preferences.searchRadius,
                onDismissRequest = dismissMenu,
                onSelected = { radius ->
                    dismissMenu()
                    onAction(StationListAction.SearchRadiusSelected(radius))
                },
            )
        }
        FilterMenuChip(
            modifier = Modifier.weight(1f),
            menuKind = StationListFilterMenuKind.Brand,
            label = if (preferences.brandFilter ==
                BrandFilter.ALL
            ) {
                stringResource(R.string.station_list_all_brands)
            } else {
                preferences.brandFilter.gasStationBrandFilterLabel()
            },
            testTag = STATION_LIST_BRAND_FILTER_TAG,
            expanded = expandedMenu == StationListFilterMenuKind.Brand,
            onClick = { expandedMenuName = StationListFilterMenuKind.Brand.name },
            enabled = !uiState.pendingPreferenceWrite,
        ) {
            StationListFilterMenu(
                expanded = true,
                title = stringResource(R.string.station_list_filter_brand_title),
                options = BrandFilter.entries.map { brandFilter ->
                    StationListFilterOption(
                        value = brandFilter,
                        label = if (brandFilter == BrandFilter.ALL) {
                            stringResource(R.string.station_list_brand_option_all)
                        } else {
                            brandFilter.gasStationBrandFilterLabel()
                        },
                        testKey = brandFilter.name,
                        brand = brandFilter.gasStationBrandFilterIconBrand(),
                    )
                },
                selected = preferences.brandFilter,
                onDismissRequest = dismissMenu,
                onSelected = { brandFilter ->
                    dismissMenu()
                    onAction(StationListAction.BrandFilterSelected(brandFilter))
                },
            )
        }
    }
}

@Composable
private fun FilterMenuChip(
    modifier: Modifier,
    menuKind: StationListFilterMenuKind,
    label: String,
    testTag: String,
    expanded: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    menu: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    var restore by remember { mutableStateOf(false) }
    LaunchedEffect(expanded, enabled) {
        if (expanded) {
            restore = true
        } else if (restore && enabled) {
            focus.requestFocus()
            restore = false
        }
    }
    val shape = RoundedCornerShape(30.dp)
    val small = LocalWindowInfo.current.containerDpSize.width <= 375.dp
    Box(
        modifier.heightIn(min = 48.dp).testTag(testTag).focusRequester(focus)
            .clip(shape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 38.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, shape)
                .padding(horizontal = if (small) 5.dp else 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                Modifier.weight(1f, fill = false),
                style = GasStationTheme.typography.chip,
                fontSize = if (small) 14.sp else 15.sp,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            )
            Icon(
                painterResource(DesignR.drawable.drive_down),
                contentDescription = stringResource(
                    if (expanded) R.string.station_list_filter_collapse_menu else R.string.station_list_filter_expand_menu,
                ),
                Modifier.size(15.dp).rotate(if (expanded) 180f else 0f)
                    .testTag("$STATION_LIST_FILTER_CHEVRON_TAG_PREFIX${menuKind.name}"),
            )
        }
        if (expanded) menu()
    }
}
