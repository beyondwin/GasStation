package com.gasstation.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorLogoTile
import com.gasstation.core.designsystem.ColorNeutralLine
import com.gasstation.core.designsystem.ColorSurface
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.model.Brand

object UrbanSignalTokens {
    val mainLogoTileSize = 46.dp
    val mainLogoSize = 38.dp
    val mainRowMinHeight = 98.dp
    val compactLogoTileSize = 40.dp
    val compactLogoSize = 32.dp
    val compactRowMinHeight = 108.dp
    val filterMenuLogoTileSize = 40.dp
    val filterMenuLogoSize = 32.dp
    val minimumTouchTarget = 48.dp
}

@Composable
fun GasStationBrandLogoTile(
    brand: Brand,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tileSize: Dp = UrbanSignalTokens.mainLogoTileSize,
    logoSize: Dp = UrbanSignalTokens.mainLogoSize,
) {
    Surface(
        modifier = modifier.size(tileSize),
        color = ColorLogoTile,
        shape = RoundedCornerShape(GasStationTheme.corner.small),
        border = BorderStroke(1.dp, ColorNeutralLine),
    ) {
        Box(contentAlignment = Alignment.Center) {
            GasStationBrandIcon(
                brand = brand,
                contentDescription = contentDescription,
                size = logoSize,
            )
        }
    }
}

@Composable
fun GasStationSummaryStrip(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier = modifier,
        color = ColorBlack,
        contentColor = ColorSurface,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun GasStationComparisonRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 0.dp, vertical = 12.dp),
    leading: @Composable () -> Unit,
    primary: @Composable ColumnScope.() -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = primary,
        )
        trailing()
    }
}

@Composable
fun GasStationNavigationBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Column(modifier.background(MaterialTheme.colorScheme.surface).navigationBarsPadding()) {
        GasStationRowDivider()
        Row(
            Modifier.fillMaxWidth().height(63.dp).padding(horizontal = 14.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun RowScope.GasStationNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val selectionScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "urban-signal-navigation-selection",
    )
    val color = when {
        !enabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        selected -> ColorBlack
        else -> MaterialTheme.colorScheme.outline
    }
    Box(
        modifier.weight(1f).height(60.dp).selectable(selected = selected, enabled = enabled, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val indicator = if (selected) Modifier.background(ColorYellow, RoundedCornerShape(32.dp)) else Modifier
        Box(
            Modifier.size(61.dp, 40.dp).then(indicator).graphicsLayer {
                scaleX = selectionScale
                scaleY = selectionScale
            },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides color, content = icon)
        }
    }
}
