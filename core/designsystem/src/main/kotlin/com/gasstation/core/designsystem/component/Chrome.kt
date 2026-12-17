package com.gasstation.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.ColorBlack
import com.gasstation.core.designsystem.ColorNeutralMuted
import com.gasstation.core.designsystem.ColorSupportError
import com.gasstation.core.designsystem.ColorSupportInfo
import com.gasstation.core.designsystem.ColorSupportSuccess
import com.gasstation.core.designsystem.ColorSurface
import com.gasstation.core.designsystem.ColorYellow
import com.gasstation.core.designsystem.GasStationTheme

data class StatusBannerContent(val title: String, val body: String? = null) {
    init {
        require(title.isNotBlank()) { "Status banner title is required." }
        require(body == null || body.isNotBlank()) { "Status banner body must not be blank when provided." }
    }
}

internal enum class StatusBannerSymbolMark {
    Bar,
    Dot,
    Check,
    Triangle,
    Cross,
}

internal data class StatusBannerToneVisual(
    val symbolContainerColor: Color,
    val symbolContentColor: Color,
    val symbolMark: StatusBannerSymbolMark,
)

@Composable
fun GasStationBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GasStationTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        title = {
            ProvideTextStyle(GasStationTheme.typography.topBarTitle) {
                title()
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

@Composable
fun GasStationStatusBanner(
    text: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    tone: GasStationStatusTone = GasStationStatusTone.Neutral,
    action: (@Composable () -> Unit)? = null,
) {
    val content = StatusBannerContent(
        title = text,
        body = detail?.takeIf(String::isNotBlank),
    )
    val colors = MaterialTheme.colorScheme
    val visual = tone.visual()
    val corner = GasStationTheme.corner
    val spacing = GasStationTheme.spacing

    Surface(
        modifier = modifier,
        color = if (tone == GasStationStatusTone.Warning) colors.secondaryContainer else colors.surfaceVariant,
        contentColor = colors.onSurface,
        shape = RoundedCornerShape(corner.medium),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.space12,
                    vertical = spacing.space12,
                ),
            horizontalArrangement = Arrangement.spacedBy(spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(corner.small))
                    .background(visual.symbolContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                StatusBannerSymbol(visual = visual)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space4),
            ) {
                Text(
                    text = content.title,
                    style = GasStationTheme.typography.bannerTitle,
                    color = colors.onSurface,
                )
                if (content.body != null) {
                    Text(
                        text = content.body,
                        style = GasStationTheme.typography.bannerBody,
                        color = colors.onSurface.copy(alpha = 0.8f),
                    )
                }
                action?.invoke()
            }
        }
    }
}

@Composable
private fun StatusBannerSymbol(visual: StatusBannerToneVisual, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val markColor = visual.symbolContentColor
        val strokeWidth = size.minDimension * 0.16f

        when (visual.symbolMark) {
            StatusBannerSymbolMark.Bar -> {
                drawLine(
                    color = markColor,
                    start = Offset(size.width * 0.24f, center.y),
                    end = Offset(size.width * 0.76f, center.y),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square,
                )
            }

            StatusBannerSymbolMark.Dot -> {
                drawCircle(
                    color = markColor,
                    radius = size.minDimension * 0.28f,
                    center = center,
                )
            }

            StatusBannerSymbolMark.Check -> {
                drawLine(
                    color = markColor,
                    start = Offset(size.width * 0.2f, size.height * 0.54f),
                    end = Offset(size.width * 0.42f, size.height * 0.76f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square,
                )
                drawLine(
                    color = markColor,
                    start = Offset(size.width * 0.42f, size.height * 0.76f),
                    end = Offset(size.width * 0.8f, size.height * 0.26f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square,
                )
            }

            StatusBannerSymbolMark.Triangle -> {
                val triangle = Path().apply {
                    moveTo(size.width * 0.5f, size.height * 0.18f)
                    lineTo(size.width * 0.84f, size.height * 0.78f)
                    lineTo(size.width * 0.16f, size.height * 0.78f)
                    close()
                }
                drawPath(path = triangle, color = markColor)
            }

            StatusBannerSymbolMark.Cross -> {
                drawLine(
                    color = markColor,
                    start = Offset(size.width * 0.24f, size.height * 0.24f),
                    end = Offset(size.width * 0.76f, size.height * 0.76f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square,
                )
                drawLine(
                    color = markColor,
                    start = Offset(size.width * 0.76f, size.height * 0.24f),
                    end = Offset(size.width * 0.24f, size.height * 0.76f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square,
                )
            }
        }
    }
}

enum class GasStationStatusTone {
    Neutral,
    Info,
    Success,
    Warning,
    Error,
}

internal fun GasStationStatusTone.visual(): StatusBannerToneVisual = when (this) {
    GasStationStatusTone.Neutral -> StatusBannerToneVisual(
        symbolContainerColor = ColorNeutralMuted,
        symbolContentColor = ColorSurface,
        symbolMark = StatusBannerSymbolMark.Bar,
    )

    GasStationStatusTone.Info -> StatusBannerToneVisual(
        symbolContainerColor = ColorSupportInfo,
        symbolContentColor = ColorSurface,
        symbolMark = StatusBannerSymbolMark.Dot,
    )

    GasStationStatusTone.Success -> StatusBannerToneVisual(
        symbolContainerColor = ColorSupportSuccess,
        symbolContentColor = ColorSurface,
        symbolMark = StatusBannerSymbolMark.Check,
    )

    GasStationStatusTone.Warning -> StatusBannerToneVisual(
        symbolContainerColor = ColorBlack,
        symbolContentColor = ColorYellow,
        symbolMark = StatusBannerSymbolMark.Triangle,
    )

    GasStationStatusTone.Error -> StatusBannerToneVisual(
        symbolContainerColor = ColorSupportError,
        symbolContentColor = ColorSurface,
        symbolMark = StatusBannerSymbolMark.Cross,
    )
}
