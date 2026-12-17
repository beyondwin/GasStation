package com.gasstation.feature.stationlist

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.gasstation.core.model.Brand
import com.gasstation.domain.location.LocationPermissionState
import com.gasstation.domain.settings.model.UserPreferences
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-rKR-w360dp-h800dp-xhdpi")
abstract class StationListScreenTestCase {
    @get:Rule
    val composeRule = createComposeRule()

    protected fun testStation() = StationListItemUiModel(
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
    )

    protected fun comparisonUiState() = StationListUiState(
        permissionState = LocationPermissionState.PreciseGranted,
        preferences = UserPreferences.default(),
        stations = listOf(
            testStation(),
            testStation().copy(id = "station-2", priceWon = 1_699, priceNumberLabel = "1,699"),
            testStation().copy(id = "station-3", priceWon = 1_701, priceNumberLabel = "1,701"),
        ),
    )
}
