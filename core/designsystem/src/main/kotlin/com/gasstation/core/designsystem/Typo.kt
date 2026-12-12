package com.gasstation.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class GasStationTypography(
    val topBarTitle: TextStyle,
    val sectionTitle: TextStyle,
    val cardTitle: TextStyle,
    val priceHero: TextStyle,
    val compactPriceHero: TextStyle,
    val metricValue: TextStyle,
    val body: TextStyle,
    val meta: TextStyle,
    val chip: TextStyle,
    val bannerTitle: TextStyle,
    val bannerBody: TextStyle,
)

@Immutable
data class GasStationSpacing(val space4: Dp, val space8: Dp, val space12: Dp, val space16: Dp, val space24: Dp)

@Immutable
data class GasStationCorner(val small: Dp, val medium: Dp, val large: Dp)

@Immutable
data class GasStationStroke(val default: Dp, val emphasis: Dp)

@Immutable
data class GasStationIconSize(val topBarAction: Dp, val trailingAction: Dp, val status: Dp)

internal val DefaultFontFamily = FontFamily(
    Font(R.font.pretendard_regular),
    Font(R.font.pretendard_bold, FontWeight.Bold),
)

internal val NumberFontFamily = FontFamily(
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

internal val DefaultGasStationTypography = GasStationTypography(
    topBarTitle = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.35).sp,
    ),
    sectionTitle = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.35).sp,
    ),
    cardTitle = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.35).sp,
    ),
    priceHero = TextStyle(
        fontFamily = NumberFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 29.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum",
    ),
    compactPriceHero = TextStyle(
        fontFamily = NumberFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum",
    ),
    metricValue = TextStyle(
        fontFamily = NumberFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum",
    ),
    body = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.35).sp,
    ),
    meta = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.35).sp,
    ),
    chip = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.35).sp,
    ),
    bannerTitle = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.35).sp,
    ),
    bannerBody = TextStyle(
        fontFamily = DefaultFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.35).sp,
    ),
)

internal val DefaultGasStationSpacing = GasStationSpacing(
    space4 = 4.dp,
    space8 = 8.dp,
    space12 = 12.dp,
    space16 = 16.dp,
    space24 = 24.dp,
)

internal val DefaultGasStationCorner = GasStationCorner(
    small = 12.dp,
    medium = 18.dp,
    large = 20.dp,
)

internal val DefaultGasStationStroke = GasStationStroke(
    default = 2.dp,
    emphasis = 3.dp,
)

internal val DefaultGasStationIconSize = GasStationIconSize(
    topBarAction = 24.dp,
    trailingAction = 20.dp,
    status = 16.dp,
)

internal val DefaultMaterialTypography = Typography(
    bodyLarge = DefaultGasStationTypography.body,
    bodyMedium = DefaultGasStationTypography.bannerBody,
    titleLarge = DefaultGasStationTypography.topBarTitle,
    titleMedium = DefaultGasStationTypography.cardTitle,
    titleSmall = DefaultGasStationTypography.meta,
    labelLarge = DefaultGasStationTypography.priceHero,
    labelMedium = DefaultGasStationTypography.metricValue,
    labelSmall = DefaultGasStationTypography.chip,
)
