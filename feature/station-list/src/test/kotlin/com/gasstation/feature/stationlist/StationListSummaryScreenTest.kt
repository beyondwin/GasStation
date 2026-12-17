package com.gasstation.feature.stationlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gasstation.core.model.Brand
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

class StationListSummaryScreenTest : StationListScreenTestCase() {
    @Test
    fun `lowest price jump scrolls a distant row into view without changing the sort`() {
        val actions = mutableListOf<StationListAction>()
        val stations = List(32) { index ->
            testStation().copy(id = "item-$index", name = "Station $index", priceWon = 1800 - index)
        }
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = stations,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }
        composeRule.onNodeWithTag("station-list-volume", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Station 31", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("station-list-cheapest", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Station 31", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("station-list-items").performScrollToIndex(0)
        composeRule.onNodeWithText("60L", substring = true, useUnmergedTree = true).assertIsDisplayed()
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `nearby comparison chrome shows filters summary and flat rows`() {
        val stations = listOf(
            testStation(),
            testStation().copy(id = "station-2", priceWon = 1_699, priceNumberLabel = "1,699"),
            testStation().copy(
                id = "station-3",
                brand = Brand.RTO,
                brandLabel = "자영알뜰",
                priceWon = 1_709,
                priceNumberLabel = "1,709",
            ),
        )

        composeRule.setContent {
            Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                StationListScreen(
                    uiState = StationListUiState(
                        permissionState = LocationPermissionState.PreciseGranted,
                        stations = stations,
                        preferences = UserPreferences.default(),
                    ),
                    snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                    onAction = {},
                    onPermissionAction = {},
                    onOpenLocationSettings = {},
                )
            }
        }

        composeRule.onNodeWithText("현재 위치 주변").assertExists()
        composeRule.onNodeWithContentDescription("새로고침").assertExists()
        composeRule.onAllNodesWithContentDescription("북마크").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("설정").assertCountEquals(0)
        composeRule.onNodeWithTag("station-list-filter-rail").assertExists()
        composeRule.onNodeWithTag("station-list-decision-summary", useUnmergedTree = true).assertExists()
        composeRule.onAllNodesWithTag("station-list-row", useUnmergedTree = true).assertCountEquals(3)
        composeRule.onNodeWithContentDescription("자영알뜰 브랜드").assertExists()
    }

    @Test
    fun `decision summary visibly renders count lowest average and savings`() {
        composeRule.setContent {
            androidx.compose.foundation.layout.Column {
                StationListDecisionSummaryStrip(fuel = "휘발유", summary = decisionSummary())
                StationSortBar(comparisonUiState(), 36) {}
            }
        }

        composeRule.onNodeWithTag(STATION_LIST_DECISION_LOWEST_TAG).assertTextEquals("1,968", "원/L")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_COUNT_TAG).assertTextEquals("주변 36곳")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_AVERAGE_TAG).assertTextEquals("평균 2,070원")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_SAVINGS_TAG).assertTextEquals("102원 저렴")
    }

    @Test
    fun `decision summary applies tabular numbers to every numeric metric`() {
        composeRule.setContent {
            StationListScreen(
                uiState = comparisonUiState(),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        listOf(
            STATION_LIST_DECISION_COUNT_TAG,
            STATION_LIST_DECISION_LOWEST_TAG,
            STATION_LIST_DECISION_AVERAGE_TAG,
            STATION_LIST_DECISION_SAVINGS_TAG,
        ).forEach { tag ->
            val textLayoutResults = mutableListOf<TextLayoutResult>()
            val node = if (tag == STATION_LIST_DECISION_LOWEST_TAG) {
                composeRule.onNode(hasText("1,689") and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            } else {
                composeRule.onNodeWithTag(tag, useUnmergedTree = true)
            }
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                action(textLayoutResults)
            }
            assertEquals(
                "Expected $tag to use tabular numbers.",
                "tnum",
                textLayoutResults.single().layoutInput.style.fontFeatureSettings,
            )
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp-xhdpi")
    fun `decision summary localizes average copy in English`() {
        composeRule.setContent {
            androidx.compose.foundation.layout.Column {
                StationListDecisionSummaryStrip(fuel = "휘발유", summary = decisionSummary())
                StationSortBar(comparisonUiState(), 36) {}
            }
        }

        composeRule.onNodeWithTag(STATION_LIST_DECISION_LOWEST_TAG).assertTextEquals("1,968", "won/L")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_COUNT_TAG).assertTextEquals("36 stations")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_AVERAGE_TAG).assertTextEquals("Average 2,070 won")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_SAVINGS_TAG).assertTextEquals("102 won below average")
    }

    @Test
    fun `decision summary remains within 320dp bounds at two times font scale`() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f),
            ) {
                Box(modifier = Modifier.size(width = 320.dp, height = 800.dp)) {
                    StationListDecisionSummaryStrip(
                        fuel = "휘발유",
                        summary = decisionSummary(),
                    )
                }
            }
        }

        val stripBounds = composeRule
            .onNodeWithTag(STATION_LIST_DECISION_SUMMARY_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        listOf(
            STATION_LIST_DECISION_LOWEST_TAG,
            STATION_LIST_DECISION_AVERAGE_TAG,
            STATION_LIST_DECISION_SAVINGS_TAG,
        ).forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
            assertTrue("Expected $tag to start inside the summary strip.", bounds.left >= stripBounds.left)
            assertTrue("Expected $tag to end inside the summary strip.", bounds.right <= stripBounds.right)
            assertTrue("Expected $tag to start below the summary top.", bounds.top >= stripBounds.top)
            assertTrue("Expected $tag to end above the summary bottom.", bounds.bottom <= stripBounds.bottom)
        }
    }

    @Test
    fun `single station summary omits average and savings`() {
        composeRule.setContent {
            StationListDecisionSummaryStrip(
                fuel = "휘발유",
                summary = StationListDecisionSummary(
                    count = 1,
                    lowestPriceWon = 1_968,
                    averagePriceWon = null,
                    savingsWon = null,
                    isLowestPriceTied = false,
                ),
            )
        }

        composeRule.onNodeWithText("검색 결과 1곳").assertExists()
        composeRule.onNodeWithTag(STATION_LIST_DECISION_LOWEST_TAG).assertTextEquals("1,968", "원/L")
        composeRule.onNodeWithTag(STATION_LIST_DECISION_AVERAGE_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(STATION_LIST_DECISION_SAVINGS_TAG).assertDoesNotExist()
    }

    @Test
    fun `tied lowest decision summary identifies the shared lowest price`() {
        composeRule.setContent {
            StationListDecisionSummaryStrip(
                fuel = "휘발유",
                summary = decisionSummary().copy(isLowestPriceTied = true),
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_DECISION_LOWEST_TAG).assertTextEquals("1,968", "원/L")
        composeRule.onNodeWithText("휘발유 공동 최저가").assertExists()
    }

    @Test
    fun `query context shows current address only through dong and condition without old card copy`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    currentAddressLabel = "서울 영등포구 당산동",
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_QUERY_CONTEXT_TAG).assertExists()
        composeRule.onNodeWithTag(STATION_LIST_QUERY_CONTEXT_LOCATION_ICON_TAG).assertExists()
        composeRule.onNodeWithText("서울 영등포구 당산동").assertExists()
        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).assertTextEquals("3km")
        composeRule.onNodeWithTag(STATION_LIST_FUEL_FILTER_TAG).assertTextEquals("휘발유")
        composeRule.onNodeWithText("현재 조건").assertDoesNotExist()
        composeRule.onNodeWithText("반경과 유종 기준으로 정렬합니다.").assertDoesNotExist()
    }

    @Test
    fun `query context does not treat building dong as administrative dong`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    currentAddressLabel = "서울특별시 강남구 역삼동",
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("서울특별시 강남구 역삼동").assertExists()
    }

    @Test
    fun `query context shows condition when current address is unavailable`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    currentAddressLabel = null,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_QUERY_CONTEXT_TAG).assertExists()
        composeRule.onNodeWithTag(STATION_LIST_QUERY_CONTEXT_LOCATION_ICON_TAG).assertExists()
        composeRule.onNodeWithText("현재 위치 주변").assertExists()
        composeRule.onNodeWithTag(STATION_LIST_RADIUS_FILTER_TAG).assertTextEquals("3km")
        composeRule.onNodeWithTag(STATION_LIST_FUEL_FILTER_TAG).assertTextEquals("휘발유")
        composeRule.onNodeWithText("현재 조건").assertDoesNotExist()
        composeRule.onNodeWithText("반경과 유종 기준으로 정렬합니다.").assertDoesNotExist()
    }

    private fun decisionSummary() = StationListDecisionSummary(
        count = 36,
        lowestPriceWon = 1_968,
        averagePriceWon = 2_070,
        savingsWon = 102,
        isLowestPriceTied = false,
    )
}
