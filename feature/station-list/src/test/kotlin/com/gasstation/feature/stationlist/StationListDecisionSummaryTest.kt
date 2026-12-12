package com.gasstation.feature.stationlist

import com.gasstation.core.model.Brand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationListDecisionSummaryTest {
    @Test
    fun `empty list has no decision summary`() {
        assertNull(StationListDecisionSummary.from(emptyList()))
    }

    @Test
    fun `single item omits average comparison`() {
        val summary = requireNotNull(StationListDecisionSummary.from(listOf(item(1_712))))
        assertEquals(1, summary.count)
        assertEquals(1_712, summary.lowestPriceWon)
        assertNull(summary.averagePriceWon)
        assertNull(summary.savingsWon)
        assertFalse(summary.isLowestPriceTied)
    }

    @Test
    fun `positive half won average rounds upward`() {
        val summary = requireNotNull(StationListDecisionSummary.from(listOf(item(1_600), item(1_601))))
        assertEquals(1_601, summary.averagePriceWon)
        assertEquals(1, summary.savingsWon)
    }

    @Test
    fun `lowest station is picked by exact metres then id independent of display order`() {
        val a = item(1600).copy(id = "a", distanceMeters = 303)
        val b = a.copy(id = "b")
        val far = a.copy(id = "0", distanceMeters = 304)
        assertEquals(a, StationListDecisionSummary.from(listOf(item(1700), far, b, a))?.lowestStation)
        assertEquals(a, StationListDecisionSummary.from(listOf(a))?.lowestStation)
    }

    @Test
    fun `volume uses the displayed rounded average and never compares one row`() {
        val pair = requireNotNull(StationListDecisionSummary.from(listOf(item(1600), item(1660))))
        assertEquals(1200L, pair.estimatedSavings(40))
        assertEquals(600L, pair.estimatedSavings(20))
        assertEquals(1800L, pair.estimatedSavings(60))
        assertNull(StationListDecisionSummary.from(listOf(item(1600)))?.estimatedSavings(40))
    }

    @Test
    fun `equal minima are reported as a tie`() {
        val summary = requireNotNull(StationListDecisionSummary.from(listOf(item(1_600), item(1_600), item(1_700))))
        assertTrue(summary.isLowestPriceTied)
        assertEquals(1_633, summary.averagePriceWon)
        assertEquals(33, summary.savingsWon)
    }
}

private fun item(priceWon: Int) = StationListItemUiModel(
    id = "station-$priceWon",
    name = "테스트 주유소",
    brand = Brand.GSC,
    brandLabel = "GS칼텍스",
    priceWon = priceWon,
    priceLabel = "${priceWon}원",
    distanceLabel = "0.3km",
    priceNumberLabel = priceWon.toString(),
    priceUnitLabel = "원",
    distanceNumberLabel = "0.3",
    distanceUnitLabel = "km",
    priceHistory = StationListPriceHistoryUiModel.Unavailable,
    isWatched = false,
    latitude = 37.49,
    longitude = 127.02,
)
