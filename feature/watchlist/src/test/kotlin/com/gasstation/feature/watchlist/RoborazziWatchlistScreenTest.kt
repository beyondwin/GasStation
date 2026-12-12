package com.gasstation.feature.watchlist

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.model.Brand
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.DistanceMeters
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MoneyWon
import com.gasstation.domain.station.model.StationPriceDelta
import com.gasstation.domain.station.model.WatchedStationSummary
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RoborazziWatchlistScreenTest {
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
    fun five_saved_comparison_rows() = render("five-rows")

    @Test
    fun five_saved_comparison_rows_dark() = render("five-rows-dark", dark = true)

    @Test
    @Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
    fun full_size_summary() = render("summary")

    @Test
    @Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
    fun full_size_summary_dark() = render("summary-dark", dark = true)

    @Test
    fun prices_checked_at_different_times() {
        val state = fiveRowState()
        val now = Instant.parse("2026-04-18T08:48:00Z")
        val minutesAgo = listOf(3L, 15L, 120L, 1440L, 4320L)
        val items = state.stations.zip(minutesAgo) { station, minutes ->
            val seen = now.minusSeconds(minutes * 60)
            station.copy(lastSeenAt = seen, lastSeenLabel = seen.toWatchlistLastSeenLabel(), isStale = minutes > 5)
        }
        render("check-ages", state.copy(stations = items, summary = WatchlistSummaryUiModel.from(items)))
    }

    @Test
    fun empty_saved_comparison() = render("empty", WatchlistUiState(isLoading = false))

    @Test
    fun empty_saved_comparison_dark() = render("empty-dark", WatchlistUiState(isLoading = false), dark = true)

    @Test
    @Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
    fun missing_diesel_record() = render("missing", fiveRowState(FuelType.DIESEL), dark = true)

    @Test
    fun no_price_for_selected_fuel() = render("no-price", fiveRowState(FuelType.LPG))

    @Test
    fun loading() = render("loading", WatchlistUiState())

    @Test
    fun load_failure() = render("load-failure", WatchlistUiState(isLoading = false, loadFailed = true))

    @Test
    fun remove_failure_keeps_all_rows() = render("remove-failure", fiveRowState().copy(pendingRemovalFailureId = 1L))

    @Test
    fun large_type() = render("large", large = true)

    @Test
    @Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
    fun large_type_dark() = render("large-dark", large = true, dark = true)

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h690dp-xhdpi")
    fun small_screen_large_english() = render("small-large-en", large = true)

    @Test
    fun large_type_error_dark() =
        render("error-large-dark", WatchlistUiState(isLoading = false, loadFailed = true), dark = true, large = true)

    @Test
    fun undo_removal() = render("undo", fiveRowState().copy(pendingUndoId = 1L))

    @Test
    fun undo_removal_large_dark() = render("undo-large-dark", fiveRowState().copy(pendingUndoId = 1L), dark = true, large = true)

    private fun render(name: String, state: WatchlistUiState = fiveRowState(), dark: Boolean = false, large: Boolean = false) {
        val snackbar = SnackbarHostState()
        val density = Density(composeRule.density.density, fontScale = if (large) 2f else 1f)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val clock = Clock.fixed(Instant.parse("2026-04-18T08:48:00Z"), ZoneId.of("Asia/Seoul"))
            CompositionLocalProvider(LocalDensity provides density, LocalWatchlistClock provides clock) {
                GasStationTheme(darkTheme = dark) {
                    if (state.pendingUndoId != null) {
                        val message = stringResource(R.string.watchlist_removed)
                        val undo = stringResource(R.string.watchlist_undo)
                        LaunchedEffect(message) {
                            snackbar.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Indefinite)
                        }
                    }
                    if (state.pendingRemovalFailureId != null) {
                        val message = stringResource(R.string.watchlist_remove_failed)
                        LaunchedEffect(message) {
                            snackbar.showSnackbar(message, duration = SnackbarDuration.Indefinite)
                        }
                    }
                    WatchlistScreen(
                        uiState = state,
                        onAction = {},
                        onNavigateNearby = {},
                        snackbarHostState = snackbar,
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(400)
        if (state.pendingUndoId != null) {
            composeRule.onNodeWithText("실행 취소").assertIsDisplayed()
            composeRule.onNodeWithText("관심에서 해제했어요").assertIsDisplayed()
        }
        if (name.startsWith("five-rows")) {
            listOf("관심 주유소", "휘발유 평균", "5", "1,988", "원/L", "최근 확인 3분 전").forEach { text ->
                composeRule.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
            }
            composeRule.onAllNodesWithTag(WATCHLIST_ROW_TAG, useUnmergedTree = true).assertCountEquals(5)
            state.stations.forEach { station ->
                composeRule.onNodeWithContentDescription(station.brandLabel + " 브랜드", useUnmergedTree = true).assertIsDisplayed()
            }
        }
        if (state.pendingRemovalFailureId != null) {
            composeRule.onNodeWithText("관심 해제 실패 · 다시 눌러 주세요.").assertIsDisplayed()
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/watchlist-$name.png")
    }

    // The five saved stations in the approved prototype, in save order.
    private fun fiveRowState(fuel: FuelType = FuelType.GASOLINE): WatchlistUiState {
        fun saved(
            brand: Brand,
            name: String,
            meters: Int,
            gasoline: Int,
            gasChange: Int,
            diesel: Int? = null,
            dieselChange: Int? = null,
        ): WatchlistItemUiModel {
            val (price, change) = when (fuel) {
                FuelType.GASOLINE -> gasoline to gasChange
                FuelType.DIESEL -> diesel to dieselChange
                else -> null to null
            }
            return WatchlistItemUiModel(
                WatchedStationSummary(
                    id = brand.name,
                    name = name,
                    brand = brand,
                    distance = DistanceMeters(meters),
                    coordinates = Coordinates(37.49, 127.02),
                    price = price?.let(::MoneyWon),
                    priceDelta = if (price ==
                        null
                    ) {
                        StationPriceDelta.Unavailable
                    } else {
                        StationPriceDelta.from(change?.let { price - it }, price)
                    },
                    lastSeenAt = if (price == null) null else Instant.parse("2026-04-18T08:45:00Z"),
                ),
            )
        }
        val items = listOf(
            saved(Brand.SKE, "오일프러스 셀프", 1717, 1978, -16, 1986, 7),
            saved(Brand.GSC, "반포그린주유소", 1589, 1995, 16, 1995, -1),
            saved(Brand.SOL, "오토테크주유소", 1321, 1991, 9, 1991, 18),
            saved(Brand.HDO, "HD현대오일뱅크㈜직영 사평로주유소", 801, 2006, 14, 2000, 11),
            saved(Brand.RTO, "행복드림 알뜰주유소", 517, 1968, 6),
        )
        return WatchlistUiState(
            isLoading = false,
            fuelType = fuel,
            stations = items,
            summary = WatchlistSummaryUiModel.from(items),
        )
    }
}
