package com.gasstation.feature.stationlist

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.gasstation.core.model.Brand
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MapProvider
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import com.gasstation.domain.station.model.MapLaunchOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import java.time.Instant

class StationListScreenTest : StationListScreenTestCase() {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `external map final failure shows Korean resource snackbar`() {
        assertExternalMapFailureSnackbar("지도 앱을 열지 못했어요")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp-xhdpi")
    fun `external map final failure shows English resource snackbar`() {
        assertExternalMapFailureSnackbar("Could not open the map app.")
    }

    @Test
    fun `results transition to preference failure keeps outgoing result snapshot safe`() {
        var uiState by mutableStateOf(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                stations = listOf(testStation()),
                preferences = UserPreferences.default(),
            ),
        )

        composeRule.setContent {
            StationListScreen(
                uiState = uiState,
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }
        composeRule.onNodeWithTag(STATION_LIST_FILTER_RAIL_TAG).assertExists()

        composeRule.runOnUiThread {
            uiState = uiState.copy(
                preferences = null,
                preferenceLoadFailed = true,
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("검색 조건을 읽지 못했어요").assertExists()
    }

    @Test
    fun `initial loading renders five flat skeleton rows`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isLoading = true,
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onAllNodesWithTag("station-list-skeleton-row", useUnmergedTree = true).assertCountEquals(5)
    }

    @Test
    fun `loading keeps rendered station list visible while showing top refresh rail`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isLoading = true,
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

        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("가격 갱신 중").assertExists()
        composeRule.onNodeWithText("주변 주유소를 찾고 있어요").assertDoesNotExist()
    }

    @Test
    fun `cached refresh rail begins below the query context`() {
        setCachedRefreshContent(fontScale = 1f)

        assertRefreshRailBeginsBelowQueryContext()
    }

    @Test
    fun `cached refresh rail begins below the query context at two times font scale`() {
        setCachedRefreshContent(fontScale = 2f)

        assertRefreshRailBeginsBelowQueryContext()
    }

    @Test
    fun `refreshing keeps rendered station list visible without overlay loading card`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isRefreshing = true,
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

        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("가격 갱신 중").assertExists()
        composeRule.onNodeWithText("기존 가격을 먼저 보여드려요.").assertExists()
        composeRule.onNodeWithText("새로고침 중입니다.").assertDoesNotExist()
        composeRule.onNodeWithText("주변 주유소를 찾고 있어요").assertDoesNotExist()
    }

    @Test
    fun `refreshing state wins over loading overlay when cached results are visible`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isLoading = true,
                    isRefreshing = true,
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

        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("가격 갱신 중").assertExists()
        composeRule.onNodeWithText("주변 주유소를 찾고 있어요").assertDoesNotExist()
    }

    @Test
    fun `blocking failure renders retryable failure card instead of empty results copy`() {
        val actions = mutableListOf<StationListAction>()

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    blockingFailure = StationListFailureReason.LocationTimedOut,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("위치 확인이 늦어지고 있어요").assertExists()
        composeRule.onNodeWithText("주변 주유소가 없습니다.").assertDoesNotExist()
        composeRule.onNodeWithText("다시 시도").performClick()

        assertEquals(listOf(StationListAction.RetryClicked), actions)
    }

    @Test
    fun `observation failure keeps cached rows and exposes accessible refresh guidance`() {
        assertObservationFailureWithCache(listOf(testStation()))
        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `observation failure keeps successful empty snapshot retryable`() {
        assertObservationFailureWithCache(emptyList())
        composeRule.onNodeWithText("조건에 맞는 주유소가 없어요").assertExists()
    }

    @Test
    fun `initial observation failure shows working retry action`() {
        val actions = mutableListOf<StationListAction>()
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    observationFailed = true,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("목록 변경을 확인하지 못했어요").assertIsDisplayed()
        composeRule.onNodeWithText("다시 시도").performClick()
        assertEquals(listOf(StationListAction.RetryClicked), actions)
    }

    @Test
    fun `cached results stay visible when blocking failure is null`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("위치 확인이 늦어지고 있어요").assertDoesNotExist()
    }

    @Test
    fun `cached results stay visible when blocking failure exists`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    blockingFailure = StationListFailureReason.RefreshFailed,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_CARD_TITLE_TAG, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("테스트 주유소").assertExists()
        composeRule.onNodeWithText("응답이 늦어지고 있어요").assertDoesNotExist()
        composeRule.onNodeWithText("인터넷 연결을 확인해 주세요.").assertDoesNotExist()
    }

    @Test
    fun `stale and approximate banners render as guidance without hiding cached results`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.ApproximateGranted,
                    isStale = true,
                    lastUpdatedAt = Instant.parse("2026-04-18T00:30:00Z"),
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("대략적인 위치 기준이에요").assertExists()
        composeRule.onNodeWithText("정확한 위치를 허용하면 오차가 줄어요.").assertExists()
        composeRule.onNodeWithText("저장된 가격이에요").assertExists()
        composeRule.onNodeWithText("테스트 주유소").assertExists()
    }

    @Test
    fun `location failure shows generic location failure copy`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    blockingFailure = StationListFailureReason.LocationFailed,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("현재 위치를 찾지 못했어요").assertExists()
        composeRule.onNodeWithText("위치 권한과 설정을 확인하세요.").assertExists()
        composeRule.onNodeWithText("주변 주유소가 없습니다.").assertDoesNotExist()
    }

    @Test
    fun `denied permission with stale coordinates still shows permission required state`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    currentCoordinates = com.gasstation.core.model.Coordinates(37.498095, 127.02761),
                    permissionState = LocationPermissionState.Denied,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("위치 권한이 필요해요").assertExists()
        composeRule.onNodeWithText("테스트 주유소").assertDoesNotExist()
    }

    @Test
    fun `앱 설정에서 허용 action opens app settings callback`() {
        var appSettingsOpened = false

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.Denied,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                permissionAction = PermissionAction.OpenAppSettings,
                onAction = {},
                onPermissionAction = { appSettingsOpened = true },
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("앱 설정 열기").performClick()

        assertTrue(appSettingsOpened)
    }

    @Test
    fun `permission request waits for explicit action across recomposition`() {
        var isLoading by mutableStateOf(false)
        var permissionRequestCount = 0

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.Denied,
                    isLoading = isLoading,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                permissionAction = PermissionAction.Request,
                onAction = {},
                onPermissionAction = { permissionRequestCount += 1 },
                onOpenLocationSettings = {},
            )
        }

        composeRule.runOnIdle { isLoading = true }
        composeRule.waitForIdle()

        assertEquals(0, permissionRequestCount)

        composeRule.onNodeWithText("위치 권한 요청").performClick()

        assertEquals(1, permissionRequestCount)
    }

    @Test
    fun `permission required state wins over initial loading guidance`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.Denied,
                    isLoading = true,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("위치 권한이 필요해요").assertExists()
        composeRule.onNodeWithText("주변 주유소를 찾고 있어요").assertDoesNotExist()
    }

    @Test
    fun `denied permission without bypass shows permission required instead of stale failure`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.Denied,
                    blockingFailure = StationListFailureReason.LocationFailed,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("위치 권한이 필요해요").assertExists()
        composeRule.onNodeWithText(
            "주변 주유소까지 거리를 계산해요.",
        ).assertExists()
        composeRule.onNodeWithText("현재 위치를 찾지 못했어요").assertDoesNotExist()
    }

    @Test
    fun `gps required state renders location settings guidance and opens settings`() {
        var locationSettingsOpened = false

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isGpsEnabled = false,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = { locationSettingsOpened = true },
            )
        }

        composeRule.onNodeWithText("위치 서비스가 꺼져 있어요").assertExists()
        composeRule.onNodeWithText(
            "주변 검색을 위해 위치를 켜 주세요.",
        ).assertExists()
        composeRule.onNodeWithText("위치 설정 열기").performClick()

        assertTrue(locationSettingsOpened)
    }

    @Test
    fun `gps required state wins over initial loading guidance`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isGpsEnabled = false,
                    isLoading = true,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("위치 서비스가 꺼져 있어요").assertExists()
        composeRule.onNodeWithText("주변 주유소를 찾고 있어요").assertDoesNotExist()
    }

    @Test
    fun `refresh timeout shows slow server failure copy`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    blockingFailure = StationListFailureReason.RefreshTimedOut,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("응답이 늦어지고 있어요").assertExists()
        composeRule.onNodeWithText("잠시 후 다시 검색해 주세요.").assertExists()
        composeRule.onNodeWithText("주변 주유소가 없습니다.").assertDoesNotExist()
    }

    @Test
    fun `refresh failure shows generic network failure copy`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    blockingFailure = StationListFailureReason.RefreshFailed,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("가격을 불러오지 못했어요").assertExists()
        composeRule.onNodeWithText("인터넷 연결을 확인해 주세요.").assertExists()
        composeRule.onNodeWithText("주변 주유소가 없습니다.").assertDoesNotExist()
    }

    @Test
    fun `top bar exposes only the refresh action`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    preferences = UserPreferences.default(),
                    hasCachedSnapshot = true,
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithContentDescription("새로고침").assertExists()
        composeRule.onAllNodesWithContentDescription("북마크").assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription("설정").assertCountEquals(0)
    }

    @Test
    fun `station list exposes stable benchmark tags without changing copy`() {
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onAllNodesWithContentDescription("북마크").assertCountEquals(0)
        composeRule.onAllNodesWithTag(STATION_LIST_WATCHLIST_ACTION_TAG, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithContentDescription("테스트 주유소 관심 해제").assertExists()
        composeRule.onNodeWithContentDescription("1,689원, 0.3km, 테스트 주유소, GS칼텍스, 휘발유, 변동 없음").assertExists()
        composeRule.onNodeWithTag(STATION_LIST_WATCH_TOGGLE_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `empty results state renders empty guidance and retry action`() {
        val actions = mutableListOf<StationListAction>()

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    hasCachedSnapshot = true,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("조건에 맞는 주유소가 없어요").assertExists()
        composeRule.onNodeWithText("반경을 넓히거나 필터를 바꿔 보세요.").assertExists()
        composeRule.onNodeWithText("다시 시도").performClick()

        assertEquals(listOf(StationListAction.RetryClicked), actions)
    }

    @Test
    fun `empty custom search offers one atomic reset`() {
        val actions = mutableListOf<StationListAction>()

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    hasCachedSnapshot = true,
                    preferences = UserPreferences.default().copy(fuelType = FuelType.DIESEL),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithText("조건에 맞는 주유소가 없어요").assertExists()
        composeRule.onNodeWithText("반경을 넓히거나 필터를 바꿔 보세요.").assertExists()
        composeRule.onNodeWithText("조건 초기화").performClick()

        assertEquals(listOf(StationListAction.ResetSearchFiltersRequested), actions)
    }

    @Test
    fun `pull to refresh on populated results requests refresh`() {
        val actions = mutableListOf<StationListAction>()

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    stations = listOf(testStation()),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_PULL_REFRESH_TAG, useUnmergedTree = true)
            .performTouchInput { swipeDown() }

        assertEquals(listOf(StationListAction.RefreshRequested), actions)
        composeRule.onNodeWithTag(STATION_LIST_ROOT_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `pull to refresh on empty results requests refresh`() {
        val actions = mutableListOf<StationListAction>()

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    hasCachedSnapshot = true,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_PULL_REFRESH_TAG, useUnmergedTree = true)
            .performTouchInput { swipeDown() }

        assertEquals(listOf(StationListAction.RefreshRequested), actions)
    }

    @Test
    fun `first content callback waits during initial loading`() {
        var callbackCount = 0

        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    isLoading = true,
                    stations = emptyList(),
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
                onFirstContentDrawn = { callbackCount += 1 },
            )
        }

        composeRule.waitForIdle()

        assertEquals(0, callbackCount)
    }

    @Test
    fun `first content callback fires once after usable station content appears`() {
        var callbackCount = 0
        var uiState by mutableStateOf(
            StationListUiState(
                permissionState = LocationPermissionState.PreciseGranted,
                isLoading = true,
                stations = emptyList(),
                preferences = UserPreferences.default(),
            ),
        )

        composeRule.setContent {
            StationListScreen(
                uiState = uiState,
                snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                onAction = {},
                onPermissionAction = {},
                onOpenLocationSettings = {},
                onFirstContentDrawn = { callbackCount += 1 },
            )
        }

        composeRule.waitForIdle()
        assertEquals(0, callbackCount)

        composeRule.runOnUiThread {
            uiState = uiState.copy(
                isLoading = false,
                stations = listOf(testStation()),
            )
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            uiState = uiState.copy(isRefreshing = true)
        }
        composeRule.waitForIdle()

        assertEquals(1, callbackCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun assertExternalMapFailureSnackbar(expectedMessage: String) = runTest {
        val snackbarHostState = SnackbarHostState()
        val command = StationListUiCommand(
            id = 17L,
            payload = StationListCommandPayload.OpenExternalMap(
                stationId = "station-1",
                provider = MapProvider.NAVER_MAP,
                stationName = "강남주유소",
                originLatitude = 37.498095,
                originLongitude = 127.027610,
                latitude = 37.499095,
                longitude = 127.128610,
            ),
        )
        val acknowledgements = mutableListOf<Long>()

        val showJob = launch {
            handleAndAcknowledgeStationListCommand(
                command = command,
                handle = { payload ->
                    openExternalMapOrShowFailure(
                        command = payload as StationListCommandPayload.OpenExternalMap,
                        onOpenExternalMap = { MapLaunchOutcome.Failed },
                        snackbarHostState = snackbarHostState,
                        resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources,
                    )
                },
                acknowledge = acknowledgements::add,
            )
        }
        runCurrent()

        assertEquals(
            expectedMessage,
            snackbarHostState.currentSnackbarData?.visuals?.message,
        )
        assertTrue(acknowledgements.isEmpty())
        snackbarHostState.currentSnackbarData?.dismiss()
        showJob.join()
        assertEquals(listOf(17L), acknowledgements)
    }

    private fun assertObservationFailureWithCache(stations: List<StationListItemUiModel>) {
        val actions = mutableListOf<StationListAction>()
        composeRule.setContent {
            StationListScreen(
                uiState = StationListUiState(
                    permissionState = LocationPermissionState.PreciseGranted,
                    observationFailed = true,
                    hasCachedSnapshot = true,
                    stations = stations,
                    preferences = UserPreferences.default(),
                ),
                snackbarHostState = SnackbarHostState(),
                onAction = actions::add,
                onPermissionAction = {},
                onOpenLocationSettings = {},
            )
        }

        composeRule.onNodeWithTag(STATION_LIST_OBSERVATION_FAILURE_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("목록 변경을 확인하지 못했어요").assertExists()
        composeRule.onNodeWithText(if (stations.isEmpty()) "이전 결과 0곳" else "이전 가격을 표시해요.").assertExists()
        if (stations.isEmpty()) {
            composeRule.onNodeWithTag("station-list-retry-observation").assertDoesNotExist()
        }
        composeRule.onNodeWithText("다시 시도").performClick()
        assertEquals(listOf(StationListAction.RetryClicked), actions)
        actions.clear()
        composeRule.onNodeWithContentDescription("새로고침").performClick()
        assertEquals(listOf(StationListAction.RefreshRequested), actions)
    }

    private fun setCachedRefreshContent(fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                StationListScreen(
                    uiState = comparisonUiState().copy(
                        currentAddressLabel = "서울특별시 강남구 역삼동",
                        isRefreshing = true,
                    ),
                    snackbarHostState = androidx.compose.material3.SnackbarHostState(),
                    onAction = {},
                    onPermissionAction = {},
                    onOpenLocationSettings = {},
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertRefreshRailBeginsBelowQueryContext() {
        val railBounds = composeRule
            .onNodeWithTag(STATION_LIST_REFRESH_RAIL_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val queryBounds = composeRule
            .onNodeWithTag(STATION_LIST_QUERY_CONTEXT_TAG, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "Expected refresh rail below the query context " +
                "(railBottom=${railBounds.bottom}, queryTop=${queryBounds.top}).",
            railBounds.top >= queryBounds.bottom,
        )
    }
}
