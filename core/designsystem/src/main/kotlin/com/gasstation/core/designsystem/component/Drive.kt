package com.gasstation.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportInfoOnDark
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.R
import com.gasstation.core.model.Brand

@Composable
fun driveEdge() = when (LocalWindowInfo.current.containerDpSize.width) {
    in 1.dp..340.dp -> 12.dp
    in 341.dp..375.dp -> 16.dp
    else -> 21.dp
}

@Composable
fun DriveArtwork(@DrawableRes resource: Int, modifier: Modifier = Modifier) {
    Image(painterResource(resource), contentDescription = null, modifier = modifier)
}

@Composable
fun DriveStatusIcon(@DrawableRes resource: Int = R.drawable.drive_error) {
    Box(Modifier.size(86.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), Alignment.Center) {
        Icon(painterResource(resource), null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun DriveBookmark(saved: Boolean) {
    val colors = MaterialTheme.colorScheme
    Icon(
        painterResource(if (saved) R.drawable.drive_save_filled else R.drawable.drive_save),
        null,
        Modifier.size(24.dp),
        tint = when {
            !saved -> colors.outline
            colors.surface.luminance() < 0.5f -> ColorYellow
            else -> Color.Unspecified
        },
    )
}

@Composable
fun DrivePrice(
    digits: String,
    unit: String,
    modifier: Modifier = Modifier,
    size: Int = 29,
    unitSize: Int = 15,
    color: Color = MaterialTheme.colorScheme.onSurface,
    standalone: Boolean = true,
) {
    // A clickable parent must own the full announcement, including its price.
    val priceModifier = if (standalone) modifier.semantics(mergeDescendants = true) {} else modifier
    Row(priceModifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            digits,
            Modifier.weight(1f, fill = false).alignByBaseline(),
            style = GasStationTheme.typography.priceHero.copy(
                fontSize = size.sp,
                letterSpacing = (-0.04f * size).sp,
                lineHeight = (size * 1.23f).sp,
            ),
            color = color,
            maxLines = 1,
            autoSize = if (LocalDensity.current.fontScale > 1.15f || digits.length > 5 || size > 35) {
                TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = size.sp, stepSize = 1.sp)
            } else {
                null
            },
        )
        Text(
            unit,
            Modifier.alignByBaseline(),
            style = GasStationTheme.typography.body,
            fontSize = unitSize.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            softWrap = false,
        )
    }
}

/** The distance beside a price, with the same size in the nearby and saved lists. */
@Composable
fun DriveDistance(label: String, modifier: Modifier = Modifier) {
    val narrow = LocalWindowInfo.current.containerDpSize.width <= 375.dp
    Text(
        label,
        modifier,
        style = GasStationTheme.typography.metricValue.copy(
            fontSize = if (narrow) 14.sp else 15.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.3).sp,
        ),
    )
}

/** Red for a rise and blue for a fall, readable on light and dark screens. */
@Composable
@ReadOnlyComposable
fun drivePriceChangeColor(rising: Boolean): Color = when {
    rising -> MaterialTheme.colorScheme.error
    MaterialTheme.colorScheme.background.luminance() < 0.5f -> ColorSupportInfoOnDark
    else -> ColorSupportInfo
}

@Composable
fun DriveChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    brand: Brand? = null,
    enabled: Boolean = true,
    saving: Boolean = false,
    logoModifier: Modifier = Modifier,
    checkModifier: Modifier = Modifier,
    savingLabel: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val large = LocalDensity.current.fontScale >= 1.4f
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) colors.secondaryContainer else colors.surface)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = if (large) 8.dp else 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(if (large) 7.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (brand != null) {
            GasStationBrandLogoTile(
                brand,
                null,
                logoModifier,
                UrbanSignalTokens.filterMenuLogoTileSize,
                UrbanSignalTokens.filterMenuLogoSize,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                Modifier.fillMaxWidth(),
                style = GasStationTheme.typography.cardTitle,
                color = if (enabled || selected) colors.onSurface else colors.outline,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            )
            if (saving && savingLabel != null && large) Text(savingLabel, style = GasStationTheme.typography.meta)
        }
        if (saving && savingLabel != null && !large) Text(savingLabel, style = GasStationTheme.typography.meta)
        if (saving) {
            CircularProgressIndicator(Modifier.size(24.dp), color = colors.onSurface, strokeWidth = 2.dp)
        } else if (selected) {
            Box(checkModifier.size(25.dp).background(ColorYellow, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.drive_check), null, Modifier.size(18.dp), tint = ColorBlack)
            }
        }
    }
}
