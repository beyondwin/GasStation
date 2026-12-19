package com.gasstation.domain.station

import com.gasstation.core.model.Brand
import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.DistanceMeters
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MoneyWon
import com.gasstation.core.model.SearchRadius
import com.gasstation.core.model.SortOrder
import com.gasstation.domain.station.model.Station
import com.gasstation.domain.station.model.StationQuery
import com.gasstation.domain.station.model.StationSearchResult
import com.gasstation.domain.station.model.WatchMutationResult
import com.gasstation.domain.station.model.WatchedStationSummary
import com.gasstation.domain.station.model.WatchlistQuery
import com.gasstation.domain.station.usecase.RefreshNearbyStationsUseCase
import com.gasstation.domain.station.usecase.UpdateWatchStateUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class StationCommandUseCasesTest {
    private val query = StationQuery(
        coordinates = Coordinates(37.498095, 127.027610),
        radius = SearchRadius.KM_3,
        fuelType = FuelType.GASOLINE,
        brandFilter = BrandFilter.ALL,
        sortOrder = SortOrder.DISTANCE,
    )
    private val station = Station(
        id = "station-42",
        name = "Nearby",
        brand = Brand.GSC,
        price = MoneyWon(1_675),
        distance = DistanceMeters(850),
        coordinates = Coordinates(37.498095, 127.027610),
    )

    @Test
    fun `refresh forwards the query and finishes only after the repository does`() = runBlocking {
        val repository = GatedStationRepository()

        val refresh = async(start = CoroutineStart.UNDISPATCHED) { RefreshNearbyStationsUseCase(repository)(query) }

        assertEquals(listOf(query), repository.refreshedQueries)
        assertFalse(refresh.isCompleted)
        repository.gate.complete(Unit)
        assertEquals(Unit, refresh.await())
    }

    @Test
    fun `refresh returns when the repository finishes without suspending`() = runBlocking {
        val repository = GatedStationRepository().apply { gate.complete(Unit) }

        assertEquals(Unit, RefreshNearbyStationsUseCase(repository)(query))
        assertEquals(listOf(query), repository.refreshedQueries)
    }

    @Test
    fun `watch update forwards the station and returns the repository outcome`() = runBlocking {
        val repository = GatedStationRepository().apply { gate.complete(Unit) }

        val result = UpdateWatchStateUseCase(repository)(station, true)

        assertEquals(WatchMutationResult.Superseded, result)
        assertEquals(listOf(station to true), repository.watchUpdates)
    }

    private class GatedStationRepository : StationRepository {
        val gate = CompletableDeferred<Unit>()
        val refreshedQueries = mutableListOf<StationQuery>()
        val watchUpdates = mutableListOf<Pair<Station, Boolean>>()

        override suspend fun refreshNearbyStations(query: StationQuery) {
            refreshedQueries += query
            gate.await()
        }

        override suspend fun updateWatchState(station: Station, watched: Boolean): WatchMutationResult {
            watchUpdates += station to watched
            gate.await()
            return WatchMutationResult.Superseded
        }

        override fun observeNearbyStations(query: StationQuery): Flow<StationSearchResult> = error("not used")

        override fun observeWatchlist(query: WatchlistQuery): Flow<List<WatchedStationSummary>> = error("not used")

        override suspend fun restoreWatchedStation(station: WatchedStationSummary): WatchMutationResult = error("not used")

        override suspend fun removeWatchedStation(stationId: String): WatchMutationResult = error("not used")
    }
}
