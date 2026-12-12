package com.gasstation.feature.watchlist

import java.time.Instant

data class WatchlistSummaryUiModel(
    val count: Int = 0,
    val averagePriceWon: Int? = null,
    val latestSeenAt: Instant? = null,
    val pricedCount: Int = 0,
    val staleCount: Int = 0,
) {
    companion object {
        fun from(items: List<WatchlistItemUiModel>): WatchlistSummaryUiModel {
            if (items.isEmpty()) return WatchlistSummaryUiModel()

            val count = items.size
            val availablePrices = items.mapNotNull(WatchlistItemUiModel::priceWon)
            val average = availablePrices.takeIf { prices -> prices.isNotEmpty() }?.let { prices ->
                ((prices.sumOf(Int::toLong) + prices.size / 2L) / prices.size).toInt()
            }
            return WatchlistSummaryUiModel(
                count = count,
                averagePriceWon = average,
                pricedCount = availablePrices.size,
                staleCount = items.count { it.priceWon != null && it.isStale },
                latestSeenAt = items.filter { it.priceWon != null }.mapNotNull(WatchlistItemUiModel::lastSeenAt).maxOrNull(),
            )
        }
    }
}
