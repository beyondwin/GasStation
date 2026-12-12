package com.gasstation.data.station

import com.gasstation.core.database.station.StationCacheEntity
import com.gasstation.core.database.station.StationPriceHistoryEntity
import com.gasstation.core.database.station.WatchedStationEntity
import com.gasstation.core.model.Brand
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.MoneyWon
import com.gasstation.core.model.distanceTo
import com.gasstation.domain.station.model.StationPriceDelta
import com.gasstation.domain.station.model.WatchedStationSummary
import java.time.Instant

internal fun WatchedStationEntity.toWatchedSummary(
    origin: Coordinates?,
    cachedStation: StationCacheEntity?,
    history: List<StationPriceHistoryEntity>,
): WatchedStationSummary? {
    val savedCoordinates = Coordinates.ofOrNull(latitude, longitude) ?: return null
    val validCachePrice = cachedStation?.priceWon?.let(MoneyWon::ofOrNull)
    val validCacheCoordinates = cachedStation?.let {
        Coordinates.ofOrNull(it.latitude, it.longitude)
    }
    val historyRows = history.sortedByDescending { it.fetchedAtEpochMillis }
    val latestHistory = historyRows.firstNotNullOfOrNull { row ->
        MoneyWon.ofOrNull(row.priceWon)?.let { PriceObservation(it, row.fetchedAtEpochMillis) }
    }
    val cached = cachedStation?.let { row ->
        validCachePrice?.let { PriceObservation(it, row.fetchedAtEpochMillis) }
    }
    val current = when {
        cached == null -> latestHistory
        latestHistory == null -> cached
        cached.time >= latestHistory.time -> cached
        else -> latestHistory
    }
    val coordinates = validCacheCoordinates ?: savedCoordinates
    val useCachedIdentity = validCachePrice != null && validCacheCoordinates != null

    return WatchedStationSummary(
        id = stationId,
        name = cachedStation?.name?.takeIf { useCachedIdentity } ?: name,
        brand = cachedStation?.brandCode?.takeIf { useCachedIdentity }?.let(Brand::fromCode)
            ?: Brand.fromCode(brandCode),
        price = current?.price,
        distance = origin?.distanceTo(coordinates),
        watchedAt = Instant.ofEpochMilli(watchedAtEpochMillis),
        coordinates = coordinates,
        priceDelta = current?.let { observation ->
            val previous = historyRows.firstOrNull { it.fetchedAtEpochMillis < observation.time }
            StationPriceDelta.from(
                previousPriceWon = previous?.priceWon?.let(MoneyWon::ofOrNull)?.value,
                currentPriceWon = observation.price.value,
            )
        } ?: StationPriceDelta.Unavailable,
        lastSeenAt = current?.time?.let(Instant::ofEpochMilli),
    )
}

private data class PriceObservation(val price: MoneyWon, val time: Long)
