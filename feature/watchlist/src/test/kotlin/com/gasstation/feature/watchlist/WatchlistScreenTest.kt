package com.gasstation.feature.watchlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.designsystem.gasStationBrandLabel
import com.gasstation.core.designsystem.gasStationPriceDigits
import com.gasstation.core.designsystem.gasStationPriceLabel
import com.gasstation.core.model.Brand
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MoneyWon
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
class WatchlistScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun `five saved stations render as complete 108 to 116dp rows at default scale`() {
        renderFiveRows()

        val rowNodes = composeRule
            .onAllNodesWithTag(WATCHLIST_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(5, rowNodes.size)

        val rowHeights = rowNodes.map { node ->
            with(composeRule.density) { node.boundsInRoot.height.toDp() }
        }
        assertTrue("Expected every dense row in 108..116dp, got $rowHeights", rowHeights.all { it in 108.dp..116.dp })

        val viewportBottom = with(composeRule.density) { 800.dp.toPx() }
        assertTrue(
            "Expected all five rows complete inside 800dp, bottom=${rowNodes.last().boundsInRoot.bottom}",
            rowNodes.last().boundsInRoot.bottom <= viewportBottom,
        )
    }

    @Test
    @Config(sdk = [30], qualifiers = "ko-rKR-w360dp-h800dp-xxhdpi")
    fun `three button navigation and the tab bar leave all five rows fully visible`() {
        val state = fiveRowState()
        val stations = state.stations.toMutableList()
        stations[0] = stations[0].copy(name = "HD현대오일뱅크㈜직영 사평로주유소")
        val insets = PaddingValues(top = 24.dp, bottom = 64.dp + 48.dp)
        composeRule.setContent {
            GasStationTheme {
                Box(Modifier.size(360.dp, 800.dp).padding(insets).consumeWindowInsets(insets)) {
                    WatchlistScreen(state.copy(stations = stations), onAction = {}, onNavigateNearby = {})
                }
            }
        }

        val rows = composeRule.onAllNodesWithTag(WATCHLIST_ROW_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(5, rows.size)
        rows.forEach { row ->
            assertEquals("The row including its padding must not be clipped", row.size.height.toFloat(), row.boundsInRoot.height, 0.5f)
        }
        with(composeRule.density) {
            assertTrue(rows.last().boundsInRoot.bottom <= 688.dp.toPx())
        }
    }

    @Test
    fun `dense rows use real compact brand logos without duplicate visible labels`() {
        renderFiveRows()

        listOf("SK에너지", "GS칼텍스", "S-OIL", "자영알뜰", "자가상표").forEach { label ->
            composeRule.onNodeWithContentDescription("$label 브랜드", useUnmergedTree = true).apply {
                assertExists()
                assertWidthIsEqualTo(32.dp)
                assertHeightIsEqualTo(32.dp)
            }
        }
        composeRule.onAllNodesWithText("자영알뜰").assertCountEquals(0)
        composeRule.onAllNodesWithText("자가상표").assertCountEquals(0)
    }

    @Test
    fun `saved comparison summary exposes count average and latest check`() {
        renderFiveRows()

        composeRule.onNodeWithText("휘발유 평균").assertExists()
        composeRule.onNodeWithContentDescription("저장한 5곳").assertExists()
        composeRule.onNodeWithText("원/L").assertExists()
        composeRule.onAllNodesWithText("1,700").assertCountEquals(2)
        composeRule.onNodeWithText("최근 확인 3분 전").assertExists()
    }

    @Test
    fun `price change metadata names rise fall and no change instead of relying on color`() {
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(
                    uiState = deltaState(),
                    onAction = {},
                    onNavigateNearby = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("상승 14원").assertExists()
        composeRule.onNodeWithContentDescription("하락 27원").assertExists()
        composeRule.onNodeWithText("변동 없음").assertExists()
        composeRule.onNodeWithText("이력 없음").assertExists()
        composeRule.onAllNodesWithText("7월 17일", substring = true).assertCountEquals(0)
    }

    @Test
    fun `demo never shows a sample load as a price check`() {
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(fiveRowState().copy(demo = true), onAction = {}, onNavigateNearby = {})
            }
        }

        composeRule.onNodeWithText("5곳 기준 · 데모 가격").assertIsDisplayed()
        composeRule.onAllNodesWithText("오래된 가격", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("불러옴", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("최근 확인", substring = true).assertCountEquals(0)
    }

    @Test
    fun `partial averages keep the denominator and flag stale prices`() {
        val state = fiveRowState()
        val items = state.stations.toMutableList()
        items[0] = items[0].copy(isStale = true)
        items[1] = items[1].copy(priceWon = null, priceNumberLabel = null, priceLabel = null, priceUnitLabel = null, lastSeenAt = null)
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(
                    state.copy(stations = items, summary = WatchlistSummaryUiModel.from(items)),
                    onAction = {},
                    onNavigateNearby = {},
                )
            }
        }

        composeRule.onNodeWithText("5곳 중 4곳 기준 · 오래된 가격 1곳").assertIsDisplayed()
        composeRule.onNodeWithText("가격 정보 없음").assertIsDisplayed()
        composeRule.onAllNodesWithText("7월 17일", substring = true).assertCountEquals(0)
    }

    @Test
    fun `directional price change requires its numeric delta`() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent {
                GasStationTheme {
                    WatchlistScreen(
                        uiState = WatchlistUiState(
                            isLoading = false,
                            fuelType = FuelType.GASOLINE,
                            stations = listOf(testItem("invalid-rise", null, WatchlistPriceDeltaTone.Rise)),
                        ),
                        onAction = {},
                        onNavigateNearby = {},
                    )
                }
            }
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `remove action is a 48dp Korean-labelled target and dispatches station id`() {
        val actions = mutableListOf<WatchlistAction>()
        renderFiveRows(onAction = actions::add)

        composeRule.onNodeWithTag(WATCHLIST_REMOVE_TAG_PREFIX + "station-1").apply {
            assertHeightIsAtLeast(48.dp)
            performClick()
        }
        composeRule.onNodeWithContentDescription("강남 제일 주유소 관심 해제").assertExists()
        composeRule.onAllNodesWithContentDescription("관심 해제", substring = true).assertCountEquals(5)
        assertEquals(listOf(WatchlistAction.RemoveClicked("station-1")), actions)
    }

    @Test
    fun `top level watchlist has title only and no close refresh or location controls`() {
        renderFiveRows()

        composeRule.onNodeWithText("관심 주유소").assertExists()
        composeRule.onNodeWithContentDescription("닫기").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("새로고침").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("현재 위치").assertDoesNotExist()
    }

    @Test
    fun `two hundred percent font scale expands rows and scrolls without clipping identity price or action`() {
        val actions = mutableListOf<WatchlistAction>()
        val currentDensity = composeRule.density
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = currentDensity.density,
                    fontScale = 2f,
                ),
            ) {
                GasStationTheme {
                    Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                        WatchlistScreen(
                            uiState = fiveRowState(),
                            onAction = actions::add,
                            onNavigateNearby = {},
                        )
                    }
                }
            }
        }

        val firstRowHeight = composeRule
            .onAllNodesWithTag(WATCHLIST_ROW_TAG, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .first()
            .boundsInRoot.height
        assertTrue(
            "Expected accessibility row to expand beyond the default cap.",
            with(currentDensity) { firstRowHeight.toDp() > 116.dp },
        )
        composeRule.onNodeWithText("1,680").assertIsDisplayed()
        composeRule.onNodeWithText("강남 제일 주유소").assertIsDisplayed()
        composeRule.onNodeWithTag(WATCHLIST_REMOVE_TAG_PREFIX + "station-1").assertIsDisplayed()

        composeRule.onNodeWithTag(WATCHLIST_LIST_TAG).performScrollToNode(
            hasTestTag(WATCHLIST_ROW_TAG) and hasAnyDescendant(hasTestTag(WATCHLIST_REMOVE_TAG_PREFIX + "station-5")),
        )
        composeRule.onNodeWithText("1,720").assertIsDisplayed()
        composeRule.onNodeWithText("비교 주유소 5").assertIsDisplayed()
        composeRule.onNodeWithTag(WATCHLIST_REMOVE_TAG_PREFIX + "station-5").assertIsDisplayed().performClick()
        assertEquals(listOf(WatchlistAction.RemoveClicked("station-5")), actions)
    }

    @Test
    fun `empty guidance explains saving and navigates to Nearby`() {
        var nearbyClicks = 0
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(
                    uiState = WatchlistUiState(
                        isLoading = false,
                        fuelType = FuelType.GASOLINE,
                    ),
                    onAction = {},
                    onNavigateNearby = { nearbyClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithText("저장한 주유소가 없어요").assertExists()
        composeRule.onNodeWithText("주변 주유소 보기").performClick()
        assertEquals(1, nearbyClicks)
    }

    @Test
    fun `loading and failure states do not masquerade as an empty watchlist`() {
        val actions = mutableListOf<WatchlistAction>()
        var uiState by mutableStateOf(WatchlistUiState(isLoading = true))
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(
                    uiState = uiState,
                    onAction = actions::add,
                    onNavigateNearby = {},
                )
            }
        }

        composeRule.onNodeWithText("관심 주유소를 불러오고 있어요").assertExists()
        composeRule.onNodeWithText("저장한 주유소가 없어요").assertDoesNotExist()

        composeRule.runOnIdle {
            uiState = WatchlistUiState(isLoading = false, loadFailed = true)
        }

        composeRule.onNodeWithText("관심 목록을 불러오지 못했어요").assertExists()
        composeRule.onNodeWithText("다시 시도").performClick()
        assertEquals(listOf(WatchlistAction.RetryLoad), actions)
    }

    @Test
    fun `unavailable selected fuel keeps identity distance and removal without won or delta`() {
        val unavailable = WatchlistItemUiModel(
            id = "station-unavailable",
            name = "저장 주유소",
            brand = Brand.GSC,
            brandLabel = Brand.GSC.gasStationBrandLabel(),
            priceWon = null,
            priceLabel = null,
            priceNumberLabel = null,
            priceUnitLabel = null,
            distanceLabel = "0.3km",
            priceDeltaWon = null,
            lastSeenAt = null,
            lastSeenLabel = "-",
            latitude = 37.49,
            longitude = 127.02,
        )
        composeRule.setContent {
            GasStationTheme {
                WatchlistScreen(
                    uiState = WatchlistUiState(
                        isLoading = false,
                        fuelType = FuelType.DIESEL,
                        stations = listOf(unavailable),
                        summary = WatchlistSummaryUiModel.from(listOf(unavailable)),
                    ),
                    onAction = {},
                    onNavigateNearby = {},
                )
            }
        }

        composeRule.onNodeWithText("경유 평균").assertExists()
        composeRule.onAllNodesWithText("변동 없음").assertCountEquals(0)
        composeRule.onAllNodesWithText("가격 정보 없음").assertCountEquals(2)
        composeRule.onNodeWithText("저장 주유소").assertExists()
        composeRule.onNodeWithText("0.3km").assertExists()
        composeRule.onNodeWithTag(WATCHLIST_REMOVE_TAG_PREFIX + "station-unavailable").assertExists()
        composeRule.onAllNodesWithText("원").assertCountEquals(0)
    }

    @Test
    fun `row without a distance keeps its name and removal at normal and double font size`() {
        val station = fiveRowState().stations.first().copy(distanceLabel = null)
        var scale by mutableStateOf(1f)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                GasStationTheme { WatchlistRow(station, onRemove = {}, checkAge = null) }
            }
        }
        for (size in listOf(1f, 2f)) {
            composeRule.runOnIdle { scale = size }
            composeRule.onNodeWithText(station.name, useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithTag(WATCHLIST_REMOVE_TAG_PREFIX + station.id, useUnmergedTree = true).assertIsDisplayed()
            composeRule.onAllNodesWithText("km", substring = true, useUnmergedTree = true).assertCountEquals(0)
        }
    }

    @Test
    fun `row tag preserves legacy watchlist card selector value`() {
        assertEquals("watchlist-card", WATCHLIST_ROW_TAG)
        assertEquals(WATCHLIST_ROW_TAG, WATCHLIST_CARD_TEST_TAG)
    }

    @Test
    fun `only older prices display a separate age while the summary ticks without new data`() {
        val state = fiveRowState()
        val items = state.stations.toMutableList()
        val latest = requireNotNull(state.summary.latestSeenAt)
        val earlier = latest.minus(Duration.ofHours(2))
        items[1] = items[1].copy(lastSeenAt = earlier, lastSeenLabel = earlier.toWatchlistLastSeenLabel(), isStale = true)
        items[2] = items[2].copy(lastSeenAt = null, lastSeenLabel = "-")
        val mixed = state.copy(stations = items, summary = WatchlistSummaryUiModel.from(items))
        var current = latest.plusSeconds(59)
        val clock = { current }
        composeRule.setContent {
            CompositionLocalProvider(LocalWatchlistClock provides clock) {
                GasStationTheme {
                    WatchlistScreen(mixed, onAction = {}, onNavigateNearby = {})
                }
            }
        }
        composeRule.onNodeWithText("최근 확인 방금 전").assertIsDisplayed()
        composeRule.onNodeWithText("방금 전").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("7월 17일 09:00 확인").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("확인 시각 없음").assertIsDisplayed()
        current = latest.plusSeconds(60)
        composeRule.mainClock.advanceTimeBy(1_100)
        composeRule.onNodeWithText("최근 확인 1분 전").assertIsDisplayed()
    }

    private fun renderFiveRows(onAction: (WatchlistAction) -> Unit = {}) {
        composeRule.setContent {
            val clock = { Instant.parse("2026-07-17T02:03:00Z") }
            CompositionLocalProvider(LocalWatchlistClock provides clock) {
                GasStationTheme {
                    Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                        WatchlistScreen(
                            uiState = fiveRowState(),
                            onAction = onAction,
                            onNavigateNearby = {},
                        )
                    }
                }
            }
        }
    }

    private fun fiveRowState(): WatchlistUiState {
        val items = listOf(Brand.SKE, Brand.GSC, Brand.SOL, Brand.RTO, Brand.ETC)
            .mapIndexed { index, brand ->
                val price = 1_680 + index * 10
                WatchlistItemUiModel(
                    id = "station-${index + 1}",
                    name = if (index == 0) "강남 제일 주유소" else "비교 주유소 ${index + 1}",
                    brand = brand,
                    brandLabel = brand.gasStationBrandLabel(),
                    priceWon = price,
                    priceLabel = MoneyWon(price).gasStationPriceLabel(),
                    priceNumberLabel = MoneyWon(price).gasStationPriceDigits(),
                    priceUnitLabel = "원",
                    distanceLabel = "${index + 1}.0km",
                    priceDeltaWon = null,
                    lastSeenAt = Instant.parse("2026-07-17T02:00:00Z"),
                    lastSeenLabel = "7월 17일 11:00",
                    latitude = 37.49 + index * 0.001,
                    longitude = 127.02 + index * 0.001,
                )
            }
        return WatchlistUiState(
            isLoading = false,
            fuelType = FuelType.GASOLINE,
            stations = items,
            summary = WatchlistSummaryUiModel.from(items),
        )
    }

    private fun deltaState(): WatchlistUiState = WatchlistUiState(
        isLoading = false,
        fuelType = FuelType.GASOLINE,
        stations = listOf(
            testItem("rise", 14, WatchlistPriceDeltaTone.Rise),
            testItem("fall", 27, WatchlistPriceDeltaTone.Fall),
            testItem("neutral", null, WatchlistPriceDeltaTone.Neutral),
            testItem("unavailable", null, WatchlistPriceDeltaTone.Unavailable),
        ),
    )

    private fun testItem(id: String, deltaWon: Int?, tone: WatchlistPriceDeltaTone) = WatchlistItemUiModel(
        id = id,
        name = "테스트 주유소 $id",
        brand = Brand.GSC,
        brandLabel = Brand.GSC.gasStationBrandLabel(),
        priceWon = 1_689,
        priceLabel = "1,689원",
        priceNumberLabel = "1,689",
        priceUnitLabel = "원",
        distanceLabel = "0.3km",
        priceDeltaWon = deltaWon,
        priceDeltaTone = tone,
        lastSeenAt = Instant.parse("2026-07-17T02:00:00Z"),
        lastSeenLabel = "7월 17일 11:00",
        latitude = 37.49,
        longitude = 127.02,
    )
}
