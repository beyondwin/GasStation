package com.gasstation.domain.station

import com.gasstation.core.model.Brand
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.FuelType
import com.gasstation.domain.station.model.Station
import com.gasstation.domain.station.model.StationPriceDelta
import com.gasstation.domain.station.model.StationQuery
import com.gasstation.domain.station.model.StationSearchResult
import com.gasstation.domain.station.model.WatchMutationResult
import com.gasstation.domain.station.model.WatchedStationSummary
import com.gasstation.domain.station.model.WatchlistQuery
import com.gasstation.domain.station.usecase.RemoveWatchedStationUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoveWatchedStationUseCaseTest {
    @Test
    fun `remove use case forwards the station id and repository outcome`() = runBlocking {
        val repository = RecordingStationRepository(WatchMutationResult.Superseded)

        val result = RemoveWatchedStationUseCase(repository)("station-42")

        assertEquals(WatchMutationResult.Superseded, result)
        assertEquals(listOf("station-42"), repository.removedStationIds)
    }

    @Test
    fun `undo forwards saved timestamp without requiring a location or selected fuel price`() = runBlocking {
        val query = WatchlistQuery(origin = null, fuelType = FuelType.DIESEL)
        val saved = WatchedStationSummary(
            id = "station-42",
            name = "Saved",
            brand = Brand.GSC,
            price = null,
            distance = null,
            coordinates = Coordinates(37.5, 127.0),
            priceDelta = StationPriceDelta.Unavailable,
            lastSeenAt = null,
            watchedAt = Instant.parse("2026-04-18T03:00:00Z"),
        )
        val repository = RecordingStationRepository(WatchMutationResult.Superseded)
        assertEquals(null, query.origin)
        assertEquals(FuelType.DIESEL, query.fuelType)
        assertEquals(WatchMutationResult.Superseded, RemoveWatchedStationUseCase(repository).undo(saved))
        assertEquals(saved, repository.restored)
        assertEquals(emptyList(), repository.removedStationIds)
    }

    private class RecordingStationRepository(private val removeResult: WatchMutationResult) : StationRepository {
        var restored: WatchedStationSummary? = null
        val removedStationIds = mutableListOf<String>()

        override fun observeNearbyStations(query: StationQuery): Flow<StationSearchResult> = emptyFlow()

        override fun observeWatchlist(query: WatchlistQuery): Flow<List<WatchedStationSummary>> = emptyFlow()

        override suspend fun refreshNearbyStations(query: StationQuery) = Unit

        override suspend fun updateWatchState(station: Station, watched: Boolean): WatchMutationResult = WatchMutationResult.Committed

        override suspend fun restoreWatchedStation(station: WatchedStationSummary): WatchMutationResult {
            restored = station
            return removeResult
        }

        override suspend fun removeWatchedStation(stationId: String): WatchMutationResult {
            removedStationIds += stationId
            return removeResult
        }
    }
}
