package com.gasstation.feature.stationlist

data class StationListDecisionSummary(
    val count: Int,
    val lowestPriceWon: Int,
    val averagePriceWon: Int?,
    val savingsWon: Int?,
    val isLowestPriceTied: Boolean,
    val lowestStation: StationListItemUiModel? = null,
) {
    fun estimatedSavings(litres: Int): Long? {
        require(litres in listOf(20, 40, 60))
        return savingsWon?.toLong()?.times(litres)
    }

    companion object {
        fun from(items: List<StationListItemUiModel>): StationListDecisionSummary? {
            if (items.isEmpty()) return null
            val lowest = items.minWith(compareBy({ it.priceWon }, { it.distanceMeters }, { it.id }))
            val minimum = lowest.priceWon
            if (items.size == 1) {
                return StationListDecisionSummary(
                    count = 1,
                    lowestPriceWon = minimum,
                    lowestStation = lowest,
                    averagePriceWon = null,
                    savingsWon = null,
                    isLowestPriceTied = false,
                )
            }
            val count = items.size
            val sum = items.sumOf { it.priceWon.toLong() }
            val average = ((sum + count / 2L) / count).toInt()
            return StationListDecisionSummary(
                count = count,
                lowestPriceWon = minimum,
                lowestStation = lowest,
                averagePriceWon = average,
                savingsWon = average - minimum,
                isLowestPriceTied = items.count { it.priceWon == minimum } > 1,
            )
        }
    }
}
