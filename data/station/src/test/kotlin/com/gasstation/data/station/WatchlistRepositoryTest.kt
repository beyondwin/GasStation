package com.gasstation.data.station

import com.gasstation.core.database.station.StationCacheDao
import com.gasstation.core.database.station.StationCacheEntity
import com.gasstation.core.database.station.StationCacheSnapshotEntity
import com.gasstation.core.database.station.WatchedStationDao
import com.gasstation.core.database.station.WatchedStationEntity
import com.gasstation.core.model.Brand
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.DistanceMeters
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MoneyWon
import com.gasstation.core.observability.CrashReporter
import com.gasstation.domain.station.StationEventLogger
import com.gasstation.domain.station.model.Station
import com.gasstation.domain.station.model.StationEvent
import com.gasstation.domain.station.model.StationPriceDelta
import com.gasstation.domain.station.model.WatchMutationResult
import com.gasstation.domain.station.model.WatchlistQuery
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistRepositoryTest {
    private val now = Instant.parse("2026-04-18T03:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    @Test
    fun `empty five km snapshot cannot roll watch price back to three km`() = runBlocking {
        val old = cachedStation("A", "Saved", "GSC", 1700, 37.5, 127.0, now.minusSeconds(60))
        val latest = old.copy(radiusMeters = 5000, priceWon = 1600, fetchedAtEpochMillis = now.toEpochMilli())
        val first = history("A", priceWon = 1700, fetchedAt = now.minusSeconds(60))
        val second = history("A", priceWon = 1600, fetchedAt = now)
        suspend fun summary(rows: List<StationCacheEntity>, includeSecond: Boolean) = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(rows),
            watchedStationDao = RecordingWatchedStationDao(listOf(watched("A", now))),
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = if (includeSecond) listOf(first, second) else listOf(first),
            ),
        ).observeWatchlist(watchlistQuery(Coordinates(37.5, 127.0))).first().single()

        assertEquals(1700, summary(listOf(old), false).price?.value)
        val updated = summary(listOf(old, latest), true)
        assertEquals(1600, updated.price?.value)
        assertEquals(StationPriceDelta.Decreased(100), updated.priceDelta)
        assertEquals(updated, summary(listOf(old), true))
    }

    @Test
    fun `price and time are inseparable and delta needs the immediately preceding valid row`() {
        val saved = watched("A", now)
        val cache = cachedStation("A", "A", "GSC", 1600, 37.5, 127.0, now)
        val same = history("A", priceWon = 1650, fetchedAt = now)
        val invalid = history("A", priceWon = -1, fetchedAt = now.minusSeconds(1))
        val previous = history("A", priceWon = 1700, fetchedAt = now.minusSeconds(2))
        fun summary(price: Int, vararg rows: com.gasstation.core.database.station.StationPriceHistoryEntity) =
            requireNotNull(saved.toWatchedSummary(Coordinates(37.5, 127.0), cache.copy(priceWon = price), rows.toList()))
        assertEquals(1600, summary(1600, same).price?.value)
        assertEquals(StationPriceDelta.Unavailable, summary(1600, same, invalid, previous).priceDelta)
        assertEquals(StationPriceDelta.Decreased(50), summary(-1, same, same, previous).priceDelta)
        assertEquals(1700, summary(-1, invalid, previous).price?.value)
        assertEquals(null, summary(-1, invalid).lastSeenAt)
        assertEquals(null, summary(-1, invalid).price)
    }

    @Test
    fun `watchlist prices age separately without writes and missing prices never become stale`() = runTest {
        val repo = repository(
            watchedStationDao = RecordingWatchedStationDao(listOf(watched("A", now), watched("B", now), watched("C", now))),
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history("A", priceWon = 1600, fetchedAt = now.minusSeconds(300)),
                    history("B", priceWon = 1650, fetchedAt = now.minusSeconds(299)),
                ),
            ),
        )
        val emissions = repo.observeWatchlist(WatchlistQuery(null, FuelType.GASOLINE)).take(3).toList()
        assertEquals(
            listOf(emptyList(), listOf("A"), listOf("A", "B")),
            emissions.map { rows -> rows.filter { it.isStale }.map { it.id } },
        )
        assertEquals(1001L, testScheduler.currentTime)
    }

    @Test
    fun `watchlist without origin keeps price and undo restores saved order without a distance`() = runBlocking {
        val dao = RecordingWatchedStationDao(listOf(watched("A", now.minusSeconds(20)), watched("B", now)))
        val repo = repository(
            watchedStationDao = dao,
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(history = listOf(history("A", priceWon = 1600, fetchedAt = now))),
        )
        val query = WatchlistQuery(null, FuelType.GASOLINE)
        val saved = repo.observeWatchlist(query).first().last()
        assertEquals(null, saved.distance)
        assertEquals(1600, saved.price?.value)
        repo.removeWatchedStation(saved.id)
        repo.restoreWatchedStation(saved)
        assertEquals(listOf("B", "A"), repo.observeWatchlist(query).first().map { it.id })
        assertEquals(now.minusSeconds(20), repo.observeWatchlist(query).first().last().watchedAt)
    }

    @Test
    fun `watchlist uses requested fuel and never substitutes newer other fuel`() = runBlocking {
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-1",
                        name = "Gasoline snapshot",
                        brandCode = "GSC",
                        priceWon = 1_700,
                        latitude = 37.498095,
                        longitude = 127.027610,
                        fetchedAt = now.minusSeconds(60),
                        fuelType = "GASOLINE",
                    ),
                    cachedStation(
                        stationId = "station-1",
                        name = "Diesel snapshot",
                        brandCode = "GSC",
                        priceWon = 1_520,
                        latitude = 37.498095,
                        longitude = 127.027610,
                        fetchedAt = now.minusSeconds(10),
                        fuelType = "DIESEL",
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-1",
                        watchedAt = now,
                        name = "Saved",
                        brandCode = "GSC",
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            WatchlistQuery(
                origin = Coordinates(37.498095, 127.027610),
                fuelType = FuelType.GASOLINE,
            ),
        ).first().single()

        assertEquals(1_700, item.price?.value)
    }

    @Test
    fun `watchlist retains saved identity when selected fuel has no price`() = runBlocking {
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-1",
                        name = "Other Fuel Identity",
                        brandCode = "HDO",
                        priceWon = 1_700,
                        latitude = 37.400000,
                        longitude = 127.100000,
                        fetchedAt = now.minusSeconds(10),
                        fuelType = "GASOLINE",
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-1",
                        name = "Saved Without Diesel",
                        brandCode = "RTX",
                        latitude = 37.498095,
                        longitude = 127.027610,
                        watchedAt = now,
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            WatchlistQuery(
                origin = Coordinates(37.500000, 127.030000),
                fuelType = FuelType.DIESEL,
            ),
        ).first().single()

        assertEquals("station-1", item.id)
        assertEquals("Saved Without Diesel", item.name)
        assertEquals(Brand.RTX, item.brand)
        assertEquals(Coordinates(37.498095, 127.027610), item.coordinates)
        assertEquals(null, item.price)
        assertEquals(StationPriceDelta.Unavailable, item.priceDelta)
        assertEquals(null, item.lastSeenAt)
    }

    @Test
    fun `watchlist preserves watched time order independent of nearby filters and sort`() = runBlocking {
        val repository = repository(
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(stationId = "older", watchedAt = now.minusSeconds(30)),
                    watched(stationId = "newer", watchedAt = now.minusSeconds(5)),
                ),
            ),
        )

        val items = repository.observeWatchlist(
            WatchlistQuery(
                origin = Coordinates(37.498095, 127.027610),
                fuelType = FuelType.PREMIUM_GASOLINE,
            ),
        ).first()

        assertEquals(listOf("newer", "older"), items.map { it.id })
    }

    @Test
    fun `removeWatchedStation deletes saved row by stable id`() = runBlocking {
        val watchedStationDao = RecordingWatchedStationDao(
            watchedStations = listOf(watched(stationId = "station-1", watchedAt = now)),
        )
        val repository = repository(watchedStationDao = watchedStationDao)

        repository.removeWatchedStation("station-1")

        assertTrue(watchedStationDao.currentWatchedStations().isEmpty())
        assertEquals(listOf("station-1"), watchedStationDao.deletedStationIds)
    }

    @Test
    fun `observeWatchlist returns watched stations sorted by watched time with latest known pricing`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-1",
                        priceWon = 1_680,
                        fetchedAt = now.minusSeconds(30),
                    ),
                    history(
                        stationId = "station-1",
                        priceWon = 1_710,
                        fetchedAt = now.minusSeconds(330),
                    ),
                    history(
                        stationId = "station-2",
                        priceWon = 1_590,
                        fetchedAt = now.minusSeconds(90),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-2",
                        name = "Fallback Two",
                        brandCode = "SKE",
                        latitude = 37.499095,
                        longitude = 127.028610,
                        watchedAt = now.minusSeconds(10),
                    ),
                    watched(
                        stationId = "station-1",
                        name = "Fallback One",
                        brandCode = "GSC",
                        latitude = 37.497095,
                        longitude = 127.026610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val items = repository.observeWatchlist(watchlistQuery(origin)).first()

        assertEquals(listOf("station-1", "station-2"), items.map { it.id })
        assertEquals(StationPriceDelta.Decreased(30), items[0].priceDelta)
        assertEquals(StationPriceDelta.Unavailable, items[1].priceDelta)
        assertEquals(now.minusSeconds(30), items[0].lastSeenAt)
        assertEquals(now.minusSeconds(90), items[1].lastSeenAt)
        assertEquals("Fallback One", items[0].name)
        assertEquals(1_590, items[1].price?.value)
        assertTrue(items.all { requireNotNull(it.distance).value >= 0 })
    }

    @Test
    fun `observeWatchlist falls back to latest cached snapshot when history is missing`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-3",
                        name = "Cached Snapshot",
                        brandCode = "HDO",
                        priceWon = 1_620,
                        latitude = 37.500095,
                        longitude = 127.025610,
                        fetchedAt = now.minusSeconds(45),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-3",
                        name = "Watched Fallback",
                        brandCode = "HDO",
                        latitude = 37.490095,
                        longitude = 127.015610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(watchlistQuery(origin)).first().single()

        assertEquals("station-3", item.id)
        assertEquals("Cached Snapshot", item.name)
        assertEquals(1_620, item.price?.value)
        assertEquals(StationPriceDelta.Unavailable, item.priceDelta)
        assertEquals(now.minusSeconds(45), item.lastSeenAt)
    }

    @Test
    fun `observeWatchlist builds summary from dao selected latest cache row`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-3",
                        name = "DAO Selected Snapshot",
                        brandCode = "RTX",
                        priceWon = 1_590,
                        latitude = 37.500095,
                        longitude = 127.025610,
                        fetchedAt = now.minusSeconds(45),
                        fuelType = "DIESEL",
                    ),
                ),
            ),
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-3",
                        fuelType = "DIESEL",
                        priceWon = 1_630,
                        fetchedAt = now.minusSeconds(120),
                    ),
                    history(
                        stationId = "station-3",
                        fuelType = "GASOLINE",
                        priceWon = 1_700,
                        fetchedAt = now.minusSeconds(30),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-3",
                        name = "Watched Fallback",
                        brandCode = "GSC",
                        latitude = 37.490095,
                        longitude = 127.015610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            watchlistQuery(origin, FuelType.DIESEL),
        ).first().single()

        assertEquals("DAO Selected Snapshot", item.name)
        assertEquals(Brand.RTX, item.brand)
        assertEquals(1_590, item.price?.value)
        assertEquals(StationPriceDelta.Decreased(40), item.priceDelta)
        assertEquals(now.minusSeconds(45), item.lastSeenAt)
    }

    @Test
    fun `observeWatchlist history fallback stays within one fuel type context`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-4",
                        fuelType = "GASOLINE",
                        priceWon = 1_690,
                        fetchedAt = now.minusSeconds(600),
                    ),
                    history(
                        stationId = "station-4",
                        fuelType = "DIESEL",
                        priceWon = 1_540,
                        fetchedAt = now.minusSeconds(90),
                    ),
                    history(
                        stationId = "station-4",
                        fuelType = "DIESEL",
                        priceWon = 1_560,
                        fetchedAt = now.minusSeconds(390),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-4",
                        name = "History Only",
                        brandCode = "RTX",
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            watchlistQuery(origin, FuelType.DIESEL),
        ).first().single()

        assertEquals(1_540, item.price?.value)
        assertEquals(StationPriceDelta.Decreased(20), item.priceDelta)
        assertEquals(now.minusSeconds(90), item.lastSeenAt)
    }

    @Test
    fun `observeWatchlist ignores invalid cached row when computing history fallback delta`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-invalid",
                        name = "Invalid Cached Snapshot",
                        brandCode = "GSC",
                        priceWon = -1,
                        latitude = 37.500095,
                        longitude = 127.025610,
                        fetchedAt = now.minusSeconds(10),
                    ),
                ),
            ),
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-invalid",
                        priceWon = 1_680,
                        fetchedAt = now.minusSeconds(30),
                    ),
                    history(
                        stationId = "station-invalid",
                        priceWon = 1_660,
                        fetchedAt = now.minusSeconds(330),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-invalid",
                        name = "Watched Fallback",
                        brandCode = "GSC",
                        latitude = 37.497095,
                        longitude = 127.026610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(watchlistQuery(origin)).first().single()

        assertEquals("Watched Fallback", item.name)
        assertEquals(1_680, item.price?.value)
        assertEquals(StationPriceDelta.Increased(20), item.priceDelta)
        assertEquals(now.minusSeconds(30), item.lastSeenAt)
    }

    @Test
    fun `watchlist keeps valid cache row when preceding history price is invalid`() = runBlocking {
        val repository = repository(
            stationCacheDao = RecordingWatchlistStationCacheDao(
                cachedStations = listOf(
                    cachedStation(
                        stationId = "station-cache-current",
                        name = "Valid Current Cache",
                        brandCode = "GSC",
                        priceWon = 1_700,
                        latitude = 37.498095,
                        longitude = 127.027610,
                        fetchedAt = now.minusSeconds(10),
                    ),
                ),
            ),
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-cache-current",
                        priceWon = -1,
                        fetchedAt = now.minusSeconds(30),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-cache-current",
                        watchedAt = now,
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            watchlistQuery(Coordinates(37.498095, 127.027610)),
        ).first().single()

        assertEquals("station-cache-current", item.id)
        assertEquals(1_700, item.price?.value)
        assertEquals(StationPriceDelta.Unavailable, item.priceDelta)
    }

    @Test
    fun `watchlist keeps valid history row when older history price is invalid`() = runBlocking {
        val repository = repository(
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-history-current",
                        priceWon = 1_680,
                        fetchedAt = now.minusSeconds(30),
                    ),
                    history(
                        stationId = "station-history-current",
                        priceWon = -1,
                        fetchedAt = now.minusSeconds(330),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-history-current",
                        watchedAt = now,
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(
            watchlistQuery(Coordinates(37.498095, 127.027610)),
        ).first().single()

        assertEquals("station-history-current", item.id)
        assertEquals(1_680, item.price?.value)
        assertEquals(StationPriceDelta.Unavailable, item.priceDelta)
    }

    @Test
    fun `observeWatchlist retains watched entries with no last known snapshot or history`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-4",
                        name = "Unknown Station",
                        brandCode = "GSC",
                        latitude = 37.490095,
                        longitude = 127.015610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        val item = repository.observeWatchlist(watchlistQuery(origin)).first().single()

        assertEquals("station-4", item.id)
        assertEquals("Unknown Station", item.name)
        assertEquals(null, item.price)
        assertEquals(StationPriceDelta.Unavailable, item.priceDelta)
    }

    @Test
    fun `observeWatchlist drops watched entries whose fallback coordinates are out of range`() = runBlocking {
        val origin = Coordinates(37.498095, 127.027610)
        val repository = repository(
            stationPriceHistoryDao = RecordingStationPriceHistoryDao(
                history = listOf(
                    history(
                        stationId = "station-bad",
                        priceWon = 1_680,
                        fetchedAt = now.minusSeconds(30),
                    ),
                ),
            ),
            watchedStationDao = RecordingWatchedStationDao(
                watchedStations = listOf(
                    watched(
                        stationId = "station-bad",
                        name = "Out Of Range",
                        brandCode = "GSC",
                        latitude = 200.0,
                        longitude = 127.026610,
                        watchedAt = now.minusSeconds(5),
                    ),
                ),
            ),
        )

        assertTrue(repository.observeWatchlist(watchlistQuery(origin)).first().isEmpty())
    }

    @Test
    fun `updateWatchState commits insert and delete watched rows`() = runBlocking {
        val watchedStationDao = RecordingWatchedStationDao()
        val repository = repository(watchedStationDao = watchedStationDao)
        val station = Station(
            id = "station-1",
            name = "Watched Station",
            brand = Brand.GSC,
            price = MoneyWon(1_680),
            distance = DistanceMeters(120),
            coordinates = Coordinates(37.498095, 127.027610),
        )

        assertEquals(WatchMutationResult.Committed, repository.updateWatchState(station = station, watched = true))

        val watchedRow = watchedStationDao.currentWatchedStations().single()

        assertEquals("station-1", watchedRow.stationId)
        assertEquals("Watched Station", watchedRow.name)
        assertEquals("GSC", watchedRow.brandCode)
        assertEquals(now.toEpochMilli(), watchedRow.watchedAtEpochMillis)

        assertEquals(WatchMutationResult.Committed, repository.updateWatchState(station = station, watched = false))

        assertTrue(watchedStationDao.currentWatchedStations().isEmpty())
        assertEquals(listOf("station-1"), watchedStationDao.deletedStationIds)
    }

    @Test
    fun `repeated ON commits while preserving first timestamp metadata and order`() = runBlocking {
        val watchedStationDao = RecordingWatchedStationDao()
        val first = station("station-1", "Original")

        assertEquals(
            WatchMutationResult.Committed,
            repository(watchedStationDao = watchedStationDao, clock = Clock.fixed(now, ZoneOffset.UTC))
                .updateWatchState(first, watched = true),
        )
        assertEquals(
            WatchMutationResult.Committed,
            repository(
                watchedStationDao = watchedStationDao,
                clock = Clock.fixed(now.plusSeconds(5), ZoneOffset.UTC),
            )
                .updateWatchState(station("station-2", "Second"), watched = true),
        )
        assertEquals(
            WatchMutationResult.Committed,
            repository(
                watchedStationDao = watchedStationDao,
                clock = Clock.fixed(now.plusSeconds(10), ZoneOffset.UTC),
            )
                .updateWatchState(first.copy(name = "Replacement"), watched = true),
        )

        val rows = watchedStationDao.currentWatchedStations()
        assertEquals(listOf("station-2", "station-1"), rows.map { it.stationId })
        assertEquals(now.toEpochMilli(), rows.single { it.stationId == "station-1" }.watchedAtEpochMillis)
        assertEquals("Original", rows.single { it.stationId == "station-1" }.name)
    }

    @Test
    fun `ON then newer OFF finishes unwatched when ON commit is active`() = runTest(timeout = 10.seconds) {
        val dao = ControllableWatchedStationDao(blockInsertFor = "station-1")
        val repository = repository(watchedStationDao = dao)
        val on = async { repository.updateWatchState(station("station-1"), watched = true) }
        dao.operationEntered.await()
        val off = async { repository.updateWatchState(station("station-1"), watched = false) }
        runCurrent()

        dao.releaseOperation.complete(Unit)

        assertEquals(WatchMutationResult.Committed, on.await())
        assertEquals(WatchMutationResult.Committed, off.await())
        assertTrue(dao.currentRows().isEmpty())
    }

    @Test
    fun `OFF then newer ON finishes watched when delete commit is active`() = runTest(timeout = 10.seconds) {
        val dao = ControllableWatchedStationDao(
            initial = listOf(watched("station-1", now)),
            blockDeleteFor = "station-1",
        )
        val repository = repository(watchedStationDao = dao)
        val off = async { repository.removeWatchedStation("station-1") }
        dao.operationEntered.await()
        val on = async { repository.updateWatchState(station("station-1"), watched = true) }
        runCurrent()

        dao.releaseOperation.complete(Unit)

        assertEquals(WatchMutationResult.Committed, off.await())
        assertEquals(WatchMutationResult.Committed, on.await())
        assertEquals(listOf("station-1"), dao.currentRows().map { it.stationId })
    }

    @Test
    fun `different station mutation progresses while another station commit is active`() = runTest(timeout = 10.seconds) {
        val dao = ControllableWatchedStationDao(blockInsertFor = "station-1")
        val repository = repository(watchedStationDao = dao)
        val first = async { repository.updateWatchState(station("station-1"), watched = true) }
        dao.operationEntered.await()
        val second = async { repository.updateWatchState(station("station-2"), watched = true) }
        runCurrent()

        assertTrue(second.isCompleted)
        assertEquals(WatchMutationResult.Committed, second.await())
        dao.releaseOperation.complete(Unit)
        assertEquals(WatchMutationResult.Committed, first.await())
    }

    @Test
    fun `queued older intent is superseded without DAO action when newer intent registers`() = runTest(timeout = 10.seconds) {
        val dao = ControllableWatchedStationDao(blockInsertFor = "station-1")
        val repository = repository(watchedStationDao = dao)
        val active = async { repository.updateWatchState(station("station-1"), watched = true) }
        dao.operationEntered.await()
        val older = async { repository.updateWatchState(station("station-1"), watched = false) }
        val newer = async { repository.updateWatchState(station("station-1"), watched = true) }
        runCurrent()

        dao.releaseOperation.complete(Unit)

        assertEquals(WatchMutationResult.Committed, active.await())
        assertEquals(WatchMutationResult.Superseded, older.await())
        assertEquals(WatchMutationResult.Committed, newer.await())
        assertTrue(dao.deletedStationIds.isEmpty())
        assertEquals(listOf("station-1"), dao.currentRows().map { it.stationId })
    }

    @Test
    fun `DAO failure propagates and later same-station mutation commits`() = runTest(timeout = 10.seconds) {
        val dao = FailOnceWatchedStationDao()
        val repository = repository(watchedStationDao = dao)

        val failure = runCatching { repository.updateWatchState(station("station-1"), watched = true) }.exceptionOrNull()

        assertEquals("forced insert failure", failure?.message)
        assertEquals(WatchMutationResult.Committed, repository.updateWatchState(station("station-1"), watched = true))
        assertEquals(listOf("station-1"), dao.currentRows().map { it.stationId })
    }

    private fun repository(
        stationCacheDao: StationCacheDao = EmptyStationCacheDao(),
        stationPriceHistoryDao: RecordingStationPriceHistoryDao = RecordingStationPriceHistoryDao(),
        watchedStationDao: WatchedStationDao = RecordingWatchedStationDao(),
        clock: Clock = this.clock,
    ) = DefaultStationRepository(
        stationCacheDao = stationCacheDao,
        stationBucketSnapshotObserver = RecordingStationBucketSnapshotObserver(stationCacheDao),
        stationPriceHistoryDao = stationPriceHistoryDao,
        watchedStationDao = watchedStationDao,
        remoteDataSource = NoOpStationRemoteDataSource,
        cachePolicy = StationCachePolicy(),
        retryPolicy = StationRetryPolicy(RecordingStationEventLogger()),
        stationEventLogger = RecordingStationEventLogger(),
        crashReporter = NoOpCrashReporter,
        transactionRunner = ImmediateDatabaseTransactionRunner(),
        clock = clock,
        freshnessTicker = StationFreshnessTicker(StationCachePolicy(), clock),
        latestRefreshGate = LatestRefreshGate(),
        latestWatchIntentGate = LatestWatchIntentGate(),
    )

    private fun station(stationId: String, name: String = "Station $stationId") = Station(
        id = stationId,
        name = name,
        brand = Brand.GSC,
        price = MoneyWon(1_680),
        distance = DistanceMeters(120),
        coordinates = Coordinates(37.498095, 127.027610),
    )

    private class ControllableWatchedStationDao(
        initial: List<WatchedStationEntity> = emptyList(),
        private val blockInsertFor: String? = null,
        private val blockDeleteFor: String? = null,
    ) : WatchedStationDao {
        private val rows = initial.toMutableList()
        val operationEntered = CompletableDeferred<Unit>()
        val releaseOperation = CompletableDeferred<Unit>()
        val deletedStationIds = mutableListOf<String>()

        override suspend fun insertIfAbsent(entity: WatchedStationEntity): Long {
            if (entity.stationId == blockInsertFor && !operationEntered.isCompleted) {
                operationEntered.complete(Unit)
                releaseOperation.await()
            }
            if (rows.any { it.stationId == entity.stationId }) return -1L
            rows += entity
            return rows.size.toLong()
        }

        override suspend fun delete(stationId: String) {
            if (stationId == blockDeleteFor && !operationEntered.isCompleted) {
                operationEntered.complete(Unit)
                releaseOperation.await()
            }
            deletedStationIds += stationId
            rows.removeAll { it.stationId == stationId }
        }

        override fun observeWatchedStationIds(): Flow<List<String>> = flowOf(currentRows().map { it.stationId })
        override fun observeWatchedStations(): Flow<List<WatchedStationEntity>> = flowOf(currentRows())
        fun currentRows(): List<WatchedStationEntity> = rows.sortedWith(
            compareByDescending<WatchedStationEntity> { it.watchedAtEpochMillis }.thenBy { it.stationId },
        )
    }

    private class FailOnceWatchedStationDao : WatchedStationDao {
        private val rows = mutableListOf<WatchedStationEntity>()
        private var shouldFail = true

        override suspend fun insertIfAbsent(entity: WatchedStationEntity): Long {
            if (shouldFail) {
                shouldFail = false
                error("forced insert failure")
            }
            rows += entity
            return rows.size.toLong()
        }

        override suspend fun delete(stationId: String) {
            rows.removeAll { it.stationId == stationId }
        }

        override fun observeWatchedStationIds(): Flow<List<String>> = flowOf(currentRows().map { it.stationId })
        override fun observeWatchedStations(): Flow<List<WatchedStationEntity>> = flowOf(currentRows())
        fun currentRows(): List<WatchedStationEntity> = rows.toList()
    }

    private fun watchlistQuery(origin: Coordinates, fuelType: FuelType = FuelType.GASOLINE) =
        WatchlistQuery(origin = origin, fuelType = fuelType)

    private object NoOpStationRemoteDataSource : StationRemoteDataSource {
        override suspend fun fetchStations(query: com.gasstation.domain.station.model.StationQuery): RemoteStationFetchResult {
            error("refreshNearbyStations is not used in watchlist repository tests")
        }
    }

    private object NoOpCrashReporter : CrashReporter {
        override fun recordNonFatal(throwable: Throwable, metadata: Map<String, String>) = Unit
        override fun log(message: String) = Unit
    }

    private class RecordingStationEventLogger : StationEventLogger {
        val events = mutableListOf<StationEvent>()

        override fun log(event: StationEvent) {
            events += event
        }
    }

    private open class EmptyStationCacheDao : StationCacheDao() {
        override fun observeStations(
            latitudeBucket: Int,
            longitudeBucket: Int,
            radiusMeters: Int,
            fuelType: String,
        ): Flow<List<StationCacheEntity>> = flowOf(emptyList())

        override fun observeSnapshot(
            latitudeBucket: Int,
            longitudeBucket: Int,
            radiusMeters: Int,
            fuelType: String,
        ): Flow<StationCacheSnapshotEntity?> = flowOf(null)

        override suspend fun readStations(
            latitudeBucket: Int,
            longitudeBucket: Int,
            radiusMeters: Int,
            fuelType: String,
        ): List<StationCacheEntity> = emptyList()

        override suspend fun readSnapshot(
            latitudeBucket: Int,
            longitudeBucket: Int,
            radiusMeters: Int,
            fuelType: String,
        ): StationCacheSnapshotEntity? = null

        override fun observeLatestStationsByIds(stationIds: List<String>): Flow<List<StationCacheEntity>> = flowOf(emptyList())

        override fun observeLatestStationsByIdsAndFuelType(stationIds: List<String>, fuelType: String): Flow<List<StationCacheEntity>> =
            flowOf(emptyList())

        override suspend fun upsertAll(entities: List<StationCacheEntity>) = Unit

        override suspend fun upsertSnapshot(snapshot: StationCacheSnapshotEntity) = Unit

        override suspend fun deleteStations(latitudeBucket: Int, longitudeBucket: Int, radiusMeters: Int, fuelType: String) = Unit

        override suspend fun pruneStationsOlderThan(cutoffEpochMillis: Long) = Unit

        override suspend fun pruneSnapshotsOlderThan(cutoffEpochMillis: Long) = Unit
    }

    private class RecordingWatchlistStationCacheDao(private val cachedStations: List<StationCacheEntity>) : EmptyStationCacheDao() {
        override fun observeLatestStationsByIds(stationIds: List<String>): Flow<List<StationCacheEntity>> = flowOf(
            cachedStations.filter { it.stationId in stationIds },
        )

        override fun observeLatestStationsByIdsAndFuelType(stationIds: List<String>, fuelType: String): Flow<List<StationCacheEntity>> =
            flowOf(
                cachedStations
                    .filter { it.stationId in stationIds && it.fuelType == fuelType }
                    .groupBy { it.stationId }
                    .values
                    .map { rows ->
                        rows.sortedWith(
                            compareByDescending<StationCacheEntity> { it.fetchedAtEpochMillis }
                                .thenBy { it.radiusMeters }
                                .thenBy { it.latitudeBucket }
                                .thenBy { it.longitudeBucket },
                        ).first()
                    },
            )
    }

    private fun cachedStation(
        stationId: String,
        name: String,
        brandCode: String,
        priceWon: Int,
        latitude: Double,
        longitude: Double,
        fetchedAt: Instant,
        fuelType: String = "GASOLINE",
        radiusMeters: Int = 3_000,
        latitudeBucket: Int = 0,
        longitudeBucket: Int = 0,
    ) = StationCacheEntity(
        latitudeBucket = latitudeBucket,
        longitudeBucket = longitudeBucket,
        radiusMeters = radiusMeters,
        fuelType = fuelType,
        stationId = stationId,
        brandCode = brandCode,
        name = name,
        priceWon = priceWon,
        latitude = latitude,
        longitude = longitude,
        fetchedAtEpochMillis = fetchedAt.toEpochMilli(),
    )
}
