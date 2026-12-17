package com.gasstation.feature.stationlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gasstation.core.model.Brand
import com.gasstation.core.model.FuelType
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class StationListRowScreenTest : StationListScreenTestCase() {
    @Test
    fun `station card surfaces price above station name on the reference screen`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        StationListItemUiModel(
                            id = "station-1",
                            name = "테스트 주유소",
                            brand = Brand.GSC,
                            brandLabel = "GS칼텍스",
                            priceWon = 1_689,
                            priceLabel = "1,689원",
                            distanceLabel = "0.3km",
                            priceNumberLabel = "1,689",
                            priceUnitLabel = "원",
                            priceHistory = StationListPriceHistoryUiModel.Unchanged,
                            isWatched = true,
                            latitude = 37.498095,
                            longitude = 127.02761,
                        ),
                    ),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        val priceTop = composeRule
            .onNodeWithTag(STATION_LIST_METRIC_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot.top
        val titleTop = composeRule
            .onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot.top

        assertTrue(
            "Expected the price hero to appear above the station title (priceTop=$priceTop, titleTop=$titleTop)",
            priceTop < titleTop,
        )
    }

    @Test
    fun `station cards remove price labels and describe every price history state`() {
        val station = testStation()
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        station.copy(id = "unavailable", priceHistory = StationListPriceHistoryUiModel.Unavailable),
                        station.copy(id = "unchanged", priceHistory = StationListPriceHistoryUiModel.Unchanged),
                        station.copy(id = "increased", priceHistory = StationListPriceHistoryUiModel.Increased(20)),
                        station.copy(id = "decreased", priceHistory = StationListPriceHistoryUiModel.Decreased(30)),
                    ),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onAllNodesWithText("가격", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText("가격 이력 없음", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("변동 없음", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("▲ 20원", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("▼ 30원", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp-xhdpi")
    fun `station cards localize every price history state in English`() {
        val station = testStation().copy(priceUnitLabel = "₩")
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        station.copy(id = "unavailable", priceHistory = StationListPriceHistoryUiModel.Unavailable),
                        station.copy(id = "unchanged", priceHistory = StationListPriceHistoryUiModel.Unchanged),
                        station.copy(id = "increased", priceHistory = StationListPriceHistoryUiModel.Increased(20)),
                        station.copy(id = "decreased", priceHistory = StationListPriceHistoryUiModel.Decreased(30)),
                    ),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onAllNodesWithText("Price", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText("No price history", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("No change", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("▲ 20 won", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("▼ 30 won", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `station row keeps distance in the trailing comparison column`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        StationListItemUiModel(
                            id = "station-1",
                            name = "테스트 주유소",
                            brand = Brand.GSC,
                            brandLabel = "GS칼텍스",
                            priceWon = 1_689,
                            priceLabel = "1,689원",
                            distanceLabel = "0.3km",
                            priceNumberLabel = "1,689",
                            priceUnitLabel = "원",
                            priceHistory = StationListPriceHistoryUiModel.Unchanged,
                            isWatched = true,
                            latitude = 37.498095,
                            longitude = 127.02761,
                        ),
                    ),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        val priceBounds = composeRule
            .onNodeWithTag(STATION_LIST_METRIC_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val distanceBounds = composeRule
            .onNodeWithText("0.3km", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Expected trailing distance to sit to the right of the price hero.",
            distanceBounds.left > priceBounds.left,
        )
    }

    @Test
    fun `station card places price comparison after the price and brand icon`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        StationListItemUiModel(
                            id = "station-1",
                            name = "테스트 주유소",
                            brand = Brand.GSC,
                            brandLabel = "GS칼텍스",
                            priceWon = 1_689,
                            priceLabel = "1,689원",
                            distanceLabel = "0.3km",
                            priceNumberLabel = "1,689",
                            priceUnitLabel = "원",
                            priceHistory = StationListPriceHistoryUiModel.Decreased(17),
                            isWatched = true,
                            latitude = 37.498095,
                            longitude = 127.02761,
                        ),
                    ),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        val brandIconRight = composeRule
            .onNodeWithContentDescription("GS칼텍스 브랜드", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot.right
        val priceBounds = composeRule
            .onNodeWithTag(STATION_LIST_METRIC_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val priceComparisonBounds = composeRule
            .onNodeWithTag(STATION_LIST_PRICE_CHANGE_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Expected price comparison text to appear to the right of brand icon row.",
            priceComparisonBounds.left > brandIconRight,
        )
        assertTrue("Expected price change after the number", priceComparisonBounds.left >= priceBounds.right)
        assertTrue("Expected price and history to share the line", priceComparisonBounds.center.y in priceBounds.top..priceBounds.bottom)
    }

    @Test
    fun `station card stacks metadata before the name at large font`() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                Box(modifier = Modifier.size(width = 320.dp, height = 720.dp)) {
                    StationListScreen(
                        uiState = StationListUiState(
                            permissionState = LocationPermissionState.PreciseGranted,
                            stations = listOf(
                                StationListItemUiModel(
                                    id = "station-1",
                                    name = "서울특별시강남구테헤란로초장문테스트주유소직영점",
                                    brand = Brand.HDO,
                                    brandLabel = "현대오일뱅크",
                                    priceWon = 123_456_789,
                                    priceLabel = "123,456,789원",
                                    distanceLabel = "123.4km",
                                    priceNumberLabel = "123,456,789",
                                    priceUnitLabel = "원",
                                    priceHistory = StationListPriceHistoryUiModel.Decreased(999),
                                    isWatched = false,
                                    latitude = 37.498095,
                                    longitude = 127.02761,
                                ),
                            ),
                            preferences = UserPreferences.default().copy(fuelType = FuelType.PREMIUM_GASOLINE),
                        ),
                        snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                        onAction = {},
                        onPermissionAction = {},
                        onOpenLocationSettings = {},
                    )
                }
            }
        }

        val rootRight = composeRule.onRoot(useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
            .right
        val metricBounds = composeRule
            .onNodeWithTag(STATION_LIST_METRIC_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val titleBounds = composeRule
            .onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val brandIconBounds = composeRule
            .onNodeWithContentDescription("현대오일뱅크 브랜드", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val priceComparisonBounds = composeRule
            .onNodeWithTag(STATION_LIST_PRICE_CHANGE_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue("Expected metric row to stay inside the narrow screen.", metricBounds.right <= rootRight)
        assertTrue("Expected station title to stay inside the narrow screen.", titleBounds.right <= rootRight)
        assertTrue("Expected brand logo tile to stay inside the narrow screen.", brandIconBounds.right <= rootRight)
        assertTrue("Expected price delta to stay inside the narrow screen.", priceComparisonBounds.right <= rootRight)
        assertTrue("Expected price hero to remain above the station title.", metricBounds.bottom <= titleBounds.top)
        assertTrue("Brand precedes the price", brandIconBounds.bottom <= metricBounds.top)
        assertTrue("Delta stays above the station name", priceComparisonBounds.bottom <= titleBounds.top)
    }

    @Test
    fun `station card renders brand icon without visible brand label`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(
                        StationListItemUiModel(
                            id = "station-1",
                            name = "테스트 주유소",
                            brand = Brand.GSC,
                            brandLabel = "GS칼텍스",
                            priceWon = 1_689,
                            priceLabel = "1,689원",
                            distanceLabel = "0.3km",
                            priceNumberLabel = "1,689",
                            priceUnitLabel = "원",
                            priceHistory = StationListPriceHistoryUiModel.Unavailable,
                            isWatched = false,
                            latitude = 37.498095,
                            longitude = 127.02761,
                        ),
                    ),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithContentDescription("GS칼텍스 브랜드").assertExists()
        composeRule.onNodeWithText("GS칼텍스").assertDoesNotExist()
    }
}
