package com.gasstation.feature.stationlist

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.get
import com.gasstation.core.designsystem.ColorSurfaceRaised
import com.gasstation.core.designsystem.GasStationTheme
import com.gasstation.core.model.Brand
import com.gasstation.core.model.BrandFilter
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RoborazziStationListScreenTest {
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

    private val cachedStations = listOf(
        StationListItemUiModel(
            id = "station-1",
            name = "SK에너지 강남점",
            brand = Brand.SKE,
            brandLabel = "SK에너지",
            priceWon = 1_712,
            priceLabel = "1,712원",
            distanceLabel = "1.2km",
            priceNumberLabel = "1,712",
            priceUnitLabel = "원",
            distanceNumberLabel = "1.2",
            distanceUnitLabel = "km",
            priceHistory = StationListPriceHistoryUiModel.Unavailable,
            isWatched = false,
            latitude = 37.497942,
            longitude = 127.027621,
        ),
        StationListItemUiModel(
            id = "station-2",
            name = "고속도로알뜰 서초점",
            brand = Brand.RTX,
            brandLabel = "고속도로알뜰",
            priceWon = 1_724,
            priceLabel = "1,724원",
            distanceLabel = "1.6km",
            priceNumberLabel = "1,724",
            priceUnitLabel = "원",
            distanceNumberLabel = "1.6",
            distanceUnitLabel = "km",
            priceHistory = StationListPriceHistoryUiModel.Unchanged,
            isWatched = true,
            latitude = 37.500123,
            longitude = 127.036540,
        ),
        StationListItemUiModel(
            id = "station-3",
            name = "우리동네 셀프주유소",
            brand = Brand.ETC,
            brandLabel = "자가상표",
            priceWon = 1_746,
            priceLabel = "1,746원",
            distanceLabel = "2.1km",
            priceNumberLabel = "1,746",
            priceUnitLabel = "원",
            distanceNumberLabel = "2.1",
            distanceUnitLabel = "km",
            priceHistory = StationListPriceHistoryUiModel.Increased(20),
            isWatched = false,
            latitude = 37.503123,
            longitude = 127.039540,
        ),
        StationListItemUiModel(
            id = "station-4",
            name = "GS칼텍스 대치점",
            brand = Brand.GSC,
            brandLabel = "GS칼텍스",
            priceWon = 1_758,
            priceLabel = "1,758원",
            distanceLabel = "2.7km",
            priceNumberLabel = "1,758",
            priceUnitLabel = "원",
            distanceNumberLabel = "2.7",
            distanceUnitLabel = "km",
            priceHistory = StationListPriceHistoryUiModel.Decreased(30),
            isWatched = false,
            latitude = 37.506123,
            longitude = 127.043540,
        ),
    )

    private val populatedState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
        preferences = UserPreferences.default(),
        stations = cachedStations,
        currentAddressLabel = "서울특별시 강남구 역삼동",
    )

    private val emptyState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
        isLoading = false,
        hasCachedSnapshot = true,
        preferences = UserPreferences.default(),
        stations = emptyList(),
        blockingFailure = null,
    )

    private val loadingWithCacheState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
        isLoading = true,
        preferences = UserPreferences.default(),
        stations = cachedStations,
        blockingFailure = null,
        currentAddressLabel = "서울특별시 강남구 역삼동",
    )

    private val staleState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
        isLoading = false,
        isStale = true,
        preferences = UserPreferences.default(),
        stations = cachedStations,
        blockingFailure = null,
        currentAddressLabel = "서울특별시 강남구 역삼동",
        lastUpdatedAt = java.time.Instant.parse("2026-05-11T00:30:00Z"),
    )

    private val permissionState = StationListUiState(
        permissionState = LocationPermissionState.Denied,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
    )

    private val gpsState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = false,
    )

    private val failureState = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        isAvailabilityKnown = true,
        isGpsEnabled = true,
        isLoading = false,
        preferences = UserPreferences.default(),
        stations = emptyList(),
        blockingFailure = StationListFailureReason.RefreshFailed,
    )

    @Test
    fun populated_state() {
        renderAndCapture("populated.png", populatedState)
        assertTrailingFilterChipClearance("src/test/snapshots/populated.png")
        assertSlimFilterChipVisualHeight("src/test/snapshots/populated.png")
    }

    @Test
    fun populated_dark_state() {
        renderAndCapture("populated-dark.png", populatedState, darkTheme = true)
    }

    @Test
    fun radius_menu_open_state() {
        renderOpenMenuAndCapture(
            name = "radius-menu-open.png",
            filterTag = STATION_LIST_RADIUS_FILTER_TAG,
        )
    }

    @Test
    fun fuel_menu_open_state() {
        renderOpenMenuAndCapture(
            name = "fuel-menu-open.png",
            filterTag = STATION_LIST_FUEL_FILTER_TAG,
        )
    }

    @Test
    fun brand_menu_open_state() {
        setPopulatedContent()
        composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG).performClick()
        settleAnimations()
        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG).assertIsDisplayed()

        val alteulTag = "$STATION_LIST_FILTER_OPTION_TAG_PREFIX${BrandFilter.ALTEUL.name}"
        val etcTag = "$STATION_LIST_FILTER_OPTION_TAG_PREFIX${BrandFilter.ETC.name}"
        composeRule.onNodeWithTag(etcTag).performScrollTo()
        settleAnimations()
        composeRule.onNodeWithTag(alteulTag).assertIsDisplayed()
        composeRule.onNodeWithTag(etcTag).assertIsDisplayed()

        captureSheet("brand-menu-open.png")
    }

    @Test
    fun empty_state() {
        renderAndCapture("empty.png", emptyState.copy(preferences = UserPreferences.default().copy(brandFilter = BrandFilter.E1G)))
    }

    @Test
    fun loading_with_cache_state() {
        renderAndCapture("loading-with-cache.png", loadingWithCacheState)
    }

    @Test
    fun stale_state() {
        renderAndCapture("stale.png", staleState)
    }

    @Test
    fun permission_state() {
        renderAndCapture("permission.png", permissionState)
    }

    @Test
    fun gps_state() {
        renderAndCapture("gps.png", gpsState)
    }

    @Test
    fun failure_state() {
        renderAndCapture("failure.png", failureState)
    }

    @Test
    fun single() {
        setContent(populatedState.copy(stations = cachedStations.take(1)))
        captureAndAssertTopBar("single.png")
    }

    @Test
    fun tie() {
        setContent(
            populatedState.copy(stations = listOf(cachedStations.first(), cachedStations.first().copy(id = "tied", name = "공동 최저 주유소"))),
        )
        captureAndAssertTopBar("tie.png")
    }

    @Test
    fun denied() {
        setContent(permissionState, permission = PermissionAction.OpenAppSettings)
        captureAndAssertTopBar("denied.png")
    }

    @Test
    fun approx() {
        setContent(populatedState.copy(permissionState = LocationPermissionState.ApproximateGranted, currentAddressLabel = "서울 강남구"))
        captureAndAssertTopBar("approx.png")
    }

    @Test
    fun locWait() {
        setContent(failureState.copy(blockingFailure = StationListFailureReason.LocationTimedOut))
        captureAndAssertTopBar("locWait.png")
    }

    @Test
    fun locFail() {
        setContent(failureState.copy(blockingFailure = StationListFailureReason.LocationFailed))
        captureAndAssertTopBar("locFail.png")
    }

    @Test
    fun noAddress() {
        setContent(populatedState.copy(currentAddressLabel = null))
        captureAndAssertTopBar("noAddress.png")
    }

    @Test
    fun loading() {
        setContent(emptyState.copy(hasCachedSnapshot = false, isLoading = true))
        captureAndAssertTopBar("loading.png")
    }

    @Test
    fun refresh() {
        setContent(populatedState.copy(isRefreshing = true))
        captureAndAssertTopBar("refresh.png")
    }

    @Test
    fun timeout() {
        setContent(failureState.copy(blockingFailure = StationListFailureReason.RefreshTimedOut))
        captureAndAssertTopBar("timeout.png")
    }

    @Test
    fun observe() {
        setContent(populatedState.copy(observationFailed = true))
        captureAndAssertTopBar("observe.png")
    }

    @Test
    fun cachedEmpty() {
        setContent(emptyState.copy(observationFailed = true))
        captureAndAssertTopBar("cachedEmpty.png")
    }

    @Test
    fun lost() {
        setContent(failureState.copy(observationFailed = true))
        captureAndAssertTopBar("lost.png")
    }

    @Test
    fun readFail() {
        setContent(failureState.copy(preferences = null, preferenceLoadFailed = true))
        captureAndAssertTopBar("readFail.png")
    }

    @Test
    fun mapFail() {
        setContent(populatedState, messageId = R.string.station_list_external_map_failed)
        captureAndAssertTopBar("mapFail.png")
    }

    @Test
    fun toggleFail() {
        setContent(populatedState, messageId = R.string.station_list_watch_save_failed)
        captureAndAssertTopBar("toggleFail.png")
    }

    @Test
    fun large() {
        setContent(populatedState, scale = 2f)
        captureAndAssertTopBar("large.png")
    }

    @Test
    @Config(qualifiers = "ko-rKR-w390dp-h844dp-xhdpi")
    fun largeDark() {
        setContent(populatedState, darkTheme = true, scale = 2f)
        captureAndAssertTopBar("largeDark.png")
    }

    @Test
    fun permissionLarge() {
        setContent(permissionState, darkTheme = true, scale = 2f)
        captureAndAssertTopBar("permissionLarge.png")
    }

    @Test
    @Config(qualifiers = "ko-rKR-w430dp-h900dp-xhdpi")
    fun longName() {
        setContent(populatedState.copy(stations = listOf(cachedStations.first().copy(name = "강남대로 에너지플러스 직영 셀프 주유소"))))
        captureAndAssertTopBar("longName.png")
    }

    @Test
    @Config(qualifiers = "en-rUS-w320dp-h720dp-xhdpi")
    fun smallEnglish() {
        setContent(populatedState, scale = 2f)
        captureAndAssertTopBar("smallEnglish.png")
    }

    private fun renderAndCapture(name: String, uiState: StationListUiState, darkTheme: Boolean = false) {
        setContent(uiState = uiState, darkTheme = darkTheme)
        captureAndAssertTopBar(name)
    }

    private fun renderOpenMenuAndCapture(name: String, filterTag: String) {
        setPopulatedContent()
        composeRule.onNodeWithTag(filterTag).performClick()
        settleAnimations()
        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG).assertIsDisplayed()
        captureSheet(name)
    }

    private fun captureSheet(name: String) {
        composeRule.onNodeWithTag(STATION_LIST_FILTER_MENU_TAG).captureRoboImage("src/test/snapshots/$name")
    }

    private fun setPopulatedContent() {
        setContent(uiState = populatedState)
    }

    private fun setContent(
        uiState: StationListUiState,
        darkTheme: Boolean = false,
        scale: Float = 1f,
        permission: PermissionAction = PermissionAction.Request,
        messageId: Int? = null,
    ) {
        val snackbarHostState = SnackbarHostState()
        // Robolectric's native canvas can retain pixels between screenshot tests. An opaque,
        // conspicuous staging frame forces a full redraw and makes any incomplete redraw visible.
        val showContent = mutableStateOf(false)
        composeRule.setContent {
            if (showContent.value) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    GasStationTheme(darkTheme = darkTheme) {
                        if (messageId != null) {
                            val message = stringResource(messageId)
                            LaunchedEffect(message) {
                                snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Indefinite)
                            }
                        }
                        StationListScreen(
                            uiState = uiState,
                            permissionAction = permission,
                            snackbarHostState = snackbarHostState,
                            onAction = {},
                            onPermissionAction = {},
                            onOpenLocationSettings = {},
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().background(Color.Magenta))
            }
        }
        composeRule.runOnIdle { showContent.value = true }
        settleAnimations()
    }

    private fun settleAnimations() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
    }

    private fun captureAndAssertTopBar(name: String) {
        val snapshotPath = "src/test/snapshots/$name"
        composeRule.onRoot().captureRoboImage(snapshotPath)
        assertTopBarChromeCaptured(snapshotPath)
    }

    private fun assertTrailingFilterChipClearance(snapshotPath: String) {
        val bitmap = requireNotNull(
            BitmapFactory.decodeFile(snapshotPath, BitmapFactory.Options().apply { inScaled = false }),
        )
        val railBounds = composeRule.onNodeWithTag(STATION_LIST_FILTER_RAIL_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val clearancePx = with(composeRule.density) { 8.dp.roundToPx() }
        val sampleY = railBounds.center.y.toInt()
        val sampleEnd = bitmap.width
        val fillPixelCount = (sampleEnd - clearancePx until sampleEnd).count { x ->
            bitmap[x, sampleY] == ColorSurfaceRaised.toArgb()
        }

        assertEquals(
            "Expected at least 8dp of clear canvas after the trailing brand filter.",
            0,
            fillPixelCount,
        )
    }

    private fun assertSlimFilterChipVisualHeight(snapshotPath: String) {
        val bitmap = requireNotNull(
            BitmapFactory.decodeFile(snapshotPath, BitmapFactory.Options().apply { inScaled = false }),
        )
        val railBounds = composeRule.onNodeWithTag(STATION_LIST_FILTER_RAIL_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val brandBounds = composeRule.onNodeWithTag(STATION_LIST_BRAND_FILTER_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val expectedVisualHeightPx = with(composeRule.density) { 38.dp.roundToPx() }
        val maxFillHeightPx = (brandBounds.left.toInt() until brandBounds.right.toInt()).maxOf { x ->
            (railBounds.top.toInt() until railBounds.bottom.toInt()).count { y ->
                bitmap[x, y] == ColorSurfaceRaised.toArgb()
            }
        }

        assertEquals(
            "Expected the visible brand filter surface to be 38dp high.",
            expectedVisualHeightPx,
            maxFillHeightPx,
        )
    }

    private fun assertTopBarChromeCaptured(snapshotPath: String) {
        val bitmap = requireNotNull(
            BitmapFactory.decodeFile(snapshotPath, BitmapFactory.Options().apply { inScaled = false }),
        ) {
            "Unable to read recorded snapshot: $snapshotPath"
        }
        val header = composeRule.onNodeWithTag(STATION_LIST_TITLE_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val background = bitmap[1, header.center.y.toInt()]
        val textPixels = (header.left.toInt() until header.right.toInt()).sumOf { x ->
            (header.top.toInt() until header.bottom.toInt()).count { y -> bitmap[x, y] != background }
        }
        assertTrue("Missing heading pixels in $snapshotPath", textPixels > 100)
    }
}
