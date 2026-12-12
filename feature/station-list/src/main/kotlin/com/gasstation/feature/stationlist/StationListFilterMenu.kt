package com.gasstation.feature.stationlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.DriveChoice
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.model.Brand
import com.gasstation.core.designsystem.R as DesignR

internal const val STATION_LIST_RADIUS_FILTER_TAG = "station-list-filter-radius"
internal const val STATION_LIST_FUEL_FILTER_TAG = "station-list-filter-fuel"
internal const val STATION_LIST_BRAND_FILTER_TAG = "station-list-filter-brand"
internal const val STATION_LIST_FILTER_MENU_TAG = "station-list-filter-menu"
internal const val STATION_LIST_FILTER_OPTION_TAG_PREFIX = "station-list-filter-option-"
internal const val STATION_LIST_FILTER_BRAND_LOGO_TAG_PREFIX = "station-list-filter-brand-logo-"
internal const val STATION_LIST_FILTER_SELECTED_CHECK_TAG_PREFIX = "station-list-filter-selected-check-"

internal enum class StationListFilterMenuKind { Radius, Fuel, Brand }

internal data class StationListFilterOption<T>(val value: T, val label: String, val testKey: String, val brand: Brand? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> StationListFilterMenu(
    expanded: Boolean,
    title: String,
    options: List<StationListFilterOption<T>>,
    selected: T,
    onDismissRequest: () -> Unit,
    onSelected: (T) -> Unit,
) {
    if (!expanded) return
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim,
        dragHandle = null,
    ) {
        Column(
            Modifier.fillMaxWidth().testTag(STATION_LIST_FILTER_MENU_TAG)
                .semantics {
                    paneTitle = title
                    dismiss {
                        onDismissRequest()
                        true
                    }
                }.padding(horizontal = driveEdge()),
        ) {
            Row(Modifier.heightIn(min = 65.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = GasStationTheme.typography.sectionTitle, fontSize = 21.sp)
                IconButton(onClick = onDismissRequest) {
                    Icon(painterResource(DesignR.drawable.drive_close), stringResource(R.string.station_list_close))
                }
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).selectableGroup().padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { option ->
                    DriveChoice(
                        option.label,
                        option.value == selected,
                        { onSelected(option.value) },
                        modifier = Modifier.testTag("$STATION_LIST_FILTER_OPTION_TAG_PREFIX${option.testKey}"),
                        brand = option.brand,
                        logoModifier = Modifier.testTag("$STATION_LIST_FILTER_BRAND_LOGO_TAG_PREFIX${option.testKey}"),
                        checkModifier = Modifier.testTag("$STATION_LIST_FILTER_SELECTED_CHECK_TAG_PREFIX${option.testKey}"),
                    )
                }
            }
        }
    }
}
