package com.gasstation.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.component.GasStationRowDivider
import com.gasstation.core.designsystem.component.driveEdge
import com.gasstation.core.designsystem.R as DesignR

internal const val SETTINGS_SCREEN_LIST_TAG = "settings-screen-list"
internal const val SETTINGS_GROUP_TAG_PREFIX = "settings-group-"
internal const val SETTINGS_ROW_TAG_PREFIX = "settings-row-"

@Composable
fun SettingsScreen(uiState: SettingsUiState.Ready, onSectionClick: (SettingsSection) -> Unit) {
    SettingsStateScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(SETTINGS_SCREEN_LIST_TAG),
            contentPadding = PaddingValues(horizontal = driveEdge(), vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(35.dp),
        ) {
            items(SettingsSectionGroup.entries, key = SettingsSectionGroup::name) { group ->
                Column(Modifier.fillMaxWidth().testTag("$SETTINGS_GROUP_TAG_PREFIX${group.name}")) {
                    Text(
                        text = stringResource(group.titleResId),
                        style = GasStationTheme.typography.bannerBody,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(bottom = 5.dp).semantics { heading() },
                    )
                    SettingsSection.entries.filter { it.group == group }.forEachIndexed { index, section ->
                        if (index > 0) GasStationRowDivider()
                        SettingsMenuRow(
                            section = section,
                            value = uiState.selectedLabelFor(section).resolve(LocalContext.current),
                            onClick = { onSectionClick(section) },
                        )
                    }
                }
            }
            item { SettingsWordmark() }
        }
    }
}

@Composable
private fun SettingsMenuRow(section: SettingsSection, value: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale >= 1.3f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("$SETTINGS_ROW_TAG_PREFIX${section.routeSegment}")
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(section.iconResId), null, Modifier.size(22.dp), tint = colors.onSurface)
        FlowRow(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 6.dp),
            maxItemsInEachRow = if (large) 1 else 2,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(section.titleResId),
                style = GasStationTheme.typography.cardTitle,
                color = colors.onSurface,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = value,
                style = GasStationTheme.typography.body,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(painterResource(DesignR.drawable.drive_right), null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun SettingsWordmark() {
    val color = MaterialTheme.colorScheme.outline
    Row(
        Modifier.fillMaxWidth().padding(top = 26.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(DesignR.drawable.drive_mark), null, Modifier.size(19.dp, 22.dp), tint = color)
        Text(
            text = stringResource(R.string.settings_wordmark),
            color = color,
            style = GasStationTheme.typography.bannerTitle.copy(
                textGeometricTransform = TextGeometricTransform(skewX = -0.16f),
                letterSpacing = (-0.64).sp,
                fontWeight = FontWeight.Black,
            ),
        )
    }
}
