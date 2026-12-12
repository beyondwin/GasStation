package com.gasstation.feature.watchlist

import androidx.lifecycle.SavedStateHandle
import com.gasstation.core.model.Brand
import com.gasstation.core.model.Coordinates
import com.gasstation.core.model.DistanceMeters
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MoneyWon
import com.gasstation.domain.settings.model.UserPreferences
import com.gasstation.domain.settings.usecase.ObserveUserPreferencesUseCase
import com.gasstation.domain.station.StationEventLogger
import com.gasstation.domain.station.StationRepository
import com.gasstation.domain.station.model.MapLaunchOutcome
import com.gasstation.domain.station.model.Station
import com.gasstation.domain.station.model.StationEvent
import com.gasstation.domain.station.model.StationFreshness
import com.gasstation.domain.station.model.StationPriceDelta
import com.gasstation.domain.station.model.StationQuery
import com.gasstation.domain.station.model.StationSearchResult
import com.gasstation.domain.station.model.WatchMutationResult
import com.gasstation.domain.station.model.WatchedStationSummary
import com.gasstation.domain.station.model.WatchlistQuery
import com.gasstation.domain.station.usecase.ObserveWatchlistUseCase
import com.gasstation.domain.station.usecase.RemoveWatchedStationUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() = Dispatchers.setMain(dispatcher)

    @After
    fun teardown() = Dispatchers.resetMain()

    @Test
    fun `missing or invalid origin omits distance and directions log each outcome once`() = runTest(dispatcher) {
        val row = summary().copy(distance = null)
        val preferences = UserPreferences.default()
        for (args in listOf(emptyMap(), mapOf("latitude" to "37.5"), mapOf("latitude" to "bad", "longitude" to "127"))) {
            val logger = RecordingStationEventLogger()
            val repo = RecordingWatchlistRepository(listOf(row))
            val vm = WatchlistViewModel(
                ObserveWatchlistUseCase(repo),
                ObserveUserPreferencesUseCase { flowOf(preferences) },
                RemoveWatchedStationUseCase(repo),
                SavedStateHandle(args),
                logger,
            )
            advanceUntilIdle()
            assertNull(repo.queries.single().origin)
            val item = vm.uiState.value.stations.single()
            assertNull(item.distanceLabel)
            assertNull(item.distanceNumberLabel)
            assertNull(item.distanceUnitLabel)
            for (outcome in MapLaunchOutcome.entries) {
                logger.events.clear()
                assertEquals(outcome, vm.launchMap(item) { outcome })
                assertEquals(
                    listOf(
                        StationEvent.ExternalMapRequested(item.id, preferences.mapProvider),
                        StationEvent.ExternalMapFinished(preferences.mapProvider, outcome),
                    ),
                    logger.events,
                )
            }
        }
    }

    @Test
    fun `only the current removal notice can dismiss undo and unknown removals are ignored`() = runTest(dispatcher) {
        val repo = RecordingWatchlistRepository(listOf(summary(), summary().copy(id = "second")))
        val vm = watchlistViewModel(repo, MutableStateFlow(UserPreferences.default()))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.RemoveClicked("missing"))
        vm.onAction(WatchlistAction.RemoveClicked("second"))
        advanceUntilIdle()
        val id = requireNotNull(vm.uiState.value.pendingUndoId)
        vm.onAction(WatchlistAction.UndoDismissed(id - 1))
        vm.onAction(WatchlistAction.UndoRemoval(id - 1))
        assertEquals(id, vm.uiState.value.pendingUndoId)
        vm.onAction(WatchlistAction.UndoDismissed(id))
        vm.onAction(WatchlistAction.UndoRemoval(id))
        advanceUntilIdle()
        assertNull(vm.uiState.value.pendingUndoId)
        assertEquals(listOf("second"), repo.removedStationIds)
        assertEquals("station-1", vm.uiState.value.stations.single().id)
    }

    @Test
    fun `watchlist remains loading until fuel preference is ready`() = runTest(dispatcher) {
        val preferences = MutableSharedFlow<UserPreferences>()
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(repository, preferences)

        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.loadFailed)
        assertNull(viewModel.uiState.value.fuelType)
        assertEquals(emptyList<WatchlistQuery>(), repository.queries)
    }

    @Test
    fun `watchlist exposes selected fuel summaries after preferences are ready`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(repository, MutableStateFlow(UserPreferences.default()))
        val collectionJob = collect(viewModel)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(FuelType.GASOLINE, viewModel.uiState.value.fuelType)
        assertEquals("station-1", viewModel.uiState.value.stations.single().id)
        assertEquals(FuelType.GASOLINE, repository.queries.single().fuelType)
        collectionJob.cancel()
    }

    @Test
    fun `watchlist re-queries every row when selected fuel changes`() = runTest(dispatcher) {
        val preferences = MutableStateFlow(UserPreferences.default())
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(repository, preferences)
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        preferences.value = preferences.value.copy(fuelType = FuelType.DIESEL)
        advanceUntilIdle()

        assertEquals(
            listOf(FuelType.GASOLINE, FuelType.DIESEL),
            repository.queries.map { it.fuelType },
        )
        assertEquals(FuelType.DIESEL, viewModel.uiState.value.fuelType)
        collectionJob.cancel()
    }

    @Test
    fun `failed fuel preferences expose retryable load failure`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(emptyList())
        val viewModel = watchlistViewModel(
            repository = repository,
            observePreferences = ObserveUserPreferencesUseCase {
                flow { error("settings failed") }
            },
        )
        val collectionJob = collect(viewModel)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.loadFailed)
        assertNull(viewModel.uiState.value.fuelType)
        assertEquals(emptyList<WatchlistQuery>(), repository.queries)
        collectionJob.cancel()
    }

    @Test
    fun `retry restarts failed fuel preference observation`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary()))
        var attempts = 0
        val viewModel = watchlistViewModel(
            repository = repository,
            observePreferences = ObserveUserPreferencesUseCase {
                attempts += 1
                if (attempts == 1) flow { error("settings failed") } else flowOf(UserPreferences.default())
            },
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(WatchlistAction.RetryLoad)
        advanceUntilIdle()

        assertEquals(2, attempts)
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.loadFailed)
        assertEquals(FuelType.GASOLINE, viewModel.uiState.value.fuelType)
        assertEquals("station-1", viewModel.uiState.value.stations.single().id)
        collectionJob.cancel()
    }

    @Test
    fun `watchlist logs compare viewed once after data is displayed`() = runTest(dispatcher) {
        val analytics = RecordingStationEventLogger()
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = analytics,
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        repository.summaries.value = listOf(summary(name = "Updated"))
        advanceUntilIdle()

        assertEquals(listOf(StationEvent.CompareViewed(count = 1)), analytics.events)
        collectionJob.cancel()
    }

    @Test
    fun `watchlist still displays summaries when compare viewed logging fails`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = ThrowingStationEventLogger(),
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        assertEquals("station-1", viewModel.uiState.value.stations.single().id)
        collectionJob.cancel()
    }

    @Test
    fun `remove action uses saved identity even when selected fuel price is unavailable`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(
            listOf(summary(price = null, priceDelta = StationPriceDelta.Unavailable)),
        )
        val analytics = RecordingStationEventLogger()
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = analytics,
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertEquals(listOf("station-1"), repository.removedStationIds)
        assertEquals(emptyList<WatchlistItemUiModel>(), viewModel.uiState.value.stations)
        assertEquals(0, viewModel.uiState.value.summary.count)
        assertEquals(
            listOf(
                StationEvent.CompareViewed(count = 1),
                StationEvent.WatchToggled(stationId = "station-1", watched = false),
            ),
            analytics.events,
        )
        collectionJob.cancel()
    }

    @Test
    fun `remove still succeeds when watch toggled logging fails`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary()))
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = ThrowingStationEventLogger(),
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()

        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertEquals(listOf("station-1"), repository.removedStationIds)
        assertEquals(0, viewModel.uiState.value.summary.count)
        collectionJob.cancel()
    }

    @Test
    fun `superseded remove is silent`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(
            initial = listOf(summary()),
            removeResult = WatchMutationResult.Superseded,
        )
        val analytics = RecordingStationEventLogger()
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = analytics,
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()
        analytics.events.clear()

        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertEquals(listOf("station-1"), repository.removedStationIds)
        assertTrue(analytics.events.isEmpty())
        collectionJob.cancel()
    }

    @Test
    fun `failed removal preserves rows and feedback until acknowledged and permits retry`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(
            initial = listOf(summary()),
            removeFailure = IllegalStateException("disk write failed"),
        )
        val analytics = RecordingStationEventLogger()
        val viewModel = watchlistViewModel(repository, MutableStateFlow(UserPreferences.default()), analytics)
        advanceUntilIdle()
        analytics.events.clear()
        val originalRows = viewModel.uiState.value.stations

        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertEquals(originalRows, viewModel.uiState.value.stations)
        assertEquals(1, viewModel.uiState.value.summary.count)
        assertFalse(viewModel.uiState.value.loadFailed)
        assertTrue(analytics.events.isEmpty())
        val firstFailure = checkNotNull(viewModel.uiState.value.pendingRemovalFailureId)

        repository.summaries.value = listOf(summary(name = "Updated"))
        advanceUntilIdle()
        assertEquals(firstFailure, viewModel.uiState.value.pendingRemovalFailureId)
        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()
        val latestFailure = checkNotNull(viewModel.uiState.value.pendingRemovalFailureId)
        assertTrue(latestFailure > firstFailure)
        viewModel.onAction(WatchlistAction.RemovalFailureHandled(firstFailure))
        assertEquals(latestFailure, viewModel.uiState.value.pendingRemovalFailureId)
        viewModel.onAction(WatchlistAction.RemovalFailureHandled(latestFailure))
        assertNull(viewModel.uiState.value.pendingRemovalFailureId)

        repository.removeFailure = null
        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.stations.isEmpty())
        assertEquals(listOf(StationEvent.WatchToggled("station-1", false)), analytics.events)
        assertNull(viewModel.uiState.value.pendingRemovalFailureId)
    }

    @Test
    fun `cancelled remove is not logged as success`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(
            initial = listOf(summary()),
            removeFailure = CancellationException("cancel remove"),
        )
        val analytics = RecordingStationEventLogger()
        val viewModel = watchlistViewModel(
            repository = repository,
            preferences = MutableStateFlow(UserPreferences.default()),
            analytics = analytics,
        )
        val collectionJob = collect(viewModel)
        advanceUntilIdle()
        analytics.events.clear()

        viewModel.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()

        assertTrue(analytics.events.isEmpty())
        assertNull(viewModel.uiState.value.pendingRemovalFailureId)
        collectionJob.cancel()
    }

    @Test
    fun `price order keeps missing prices last and saved order can be restored`() = runTest(dispatcher) {
        val rows = listOf(summary(price = null), summary().copy(id = "2"), summary(price = MoneyWon(1500)).copy(id = "3"))
        val vm = watchlistViewModel(RecordingWatchlistRepository(rows), MutableStateFlow(UserPreferences.default()))
        advanceUntilIdle()
        assertEquals(rows.map { it.id }, vm.uiState.value.stations.map { it.id })
        vm.onAction(WatchlistAction.ToggleSort)
        assertEquals(listOf("3", "2", "station-1"), vm.uiState.value.stations.map { it.id })
        vm.onAction(WatchlistAction.ToggleSort)
        assertEquals(rows.map { it.id }, vm.uiState.value.stations.map { it.id })
    }

    @Test
    fun `undo missing price then remove again respects last action and rejects old undo`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary(price = null)))
        val vm = watchlistViewModel(repository, MutableStateFlow(UserPreferences.default()))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()
        val undo = WatchlistAction.UndoRemoval(requireNotNull(vm.uiState.value.pendingUndoId))
        vm.onAction(undo)
        advanceUntilIdle()
        assertNull(vm.uiState.value.stations.single().priceWon)
        vm.onAction(WatchlistAction.RemoveClicked("station-1"))
        vm.onAction(undo)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.stations.isEmpty())
    }

    @Test
    fun `remove immediately after undo wins even before restored rows arrive`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary(price = null)))
        val vm = watchlistViewModel(repository, MutableStateFlow(UserPreferences.default()))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.UndoRemoval(requireNotNull(vm.uiState.value.pendingUndoId)))
        vm.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.stations.isEmpty())
    }

    @Test
    fun `failed undo reports restoration failure and keeps the saved list unchanged`() = runTest(dispatcher) {
        val repository = RecordingWatchlistRepository(listOf(summary(price = null)), restoreFailure = IllegalStateException())
        val vm = watchlistViewModel(repository, MutableStateFlow(UserPreferences.default()))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.RemoveClicked("station-1"))
        advanceUntilIdle()
        vm.onAction(WatchlistAction.UndoRemoval(requireNotNull(vm.uiState.value.pendingUndoId)))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.stations.isEmpty())
        assertTrue(vm.uiState.value.restoreFailed)
        vm.onAction(WatchlistAction.RemovalFailureHandled(requireNotNull(vm.uiState.value.pendingRemovalFailureId)))
        assertFalse(vm.uiState.value.restoreFailed)
    }

    private fun kotlinx.coroutines.test.TestScope.collect(viewModel: WatchlistViewModel) =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collectLatest { }
        }
}

private fun watchlistViewModel(
    repository: RecordingWatchlistRepository,
    preferences: Flow<UserPreferences>,
    analytics: StationEventLogger = RecordingStationEventLogger(),
): WatchlistViewModel = watchlistViewModel(
    repository = repository,
    observePreferences = ObserveUserPreferencesUseCase { preferences },
    analytics = analytics,
)

private fun watchlistViewModel(
    repository: RecordingWatchlistRepository,
    observePreferences: ObserveUserPreferencesUseCase,
    analytics: StationEventLogger = RecordingStationEventLogger(),
): WatchlistViewModel = WatchlistViewModel(
    observeWatchlist = ObserveWatchlistUseCase(repository),
    observeUserPreferences = observePreferences,
    removeWatchedStation = RemoveWatchedStationUseCase(repository),
    savedStateHandle = SavedStateHandle(
        mapOf("latitude" to "37.498095", "longitude" to "127.027610"),
    ),
    stationEventLogger = analytics,
)

private fun summary(
    name: String = "Gangnam First",
    price: MoneyWon? = MoneyWon(1_680),
    priceDelta: StationPriceDelta = StationPriceDelta.Unchanged,
) = WatchedStationSummary(
    id = "station-1",
    name = name,
    brand = Brand.GSC,
    price = price,
    distance = DistanceMeters(300),
    coordinates = Coordinates(37.498095, 127.027610),
    priceDelta = priceDelta,
    lastSeenAt = null,
)

private class RecordingStationEventLogger : StationEventLogger {
    val events = mutableListOf<StationEvent>()

    override fun log(event: StationEvent) {
        events += event
    }
}

private class ThrowingStationEventLogger : StationEventLogger {
    override fun log(event: StationEvent): Unit = throw IllegalStateException("analytics failed")
}

private class RecordingWatchlistRepository(
    initial: List<WatchedStationSummary>,
    private val removeResult: WatchMutationResult = WatchMutationResult.Committed,
    var removeFailure: Throwable? = null,
    var restoreFailure: Throwable? = null,
) : StationRepository {
    val summaries = MutableStateFlow(initial)
    val queries = mutableListOf<WatchlistQuery>()
    val removedStationIds = mutableListOf<String>()

    override fun observeNearbyStations(query: StationQuery): Flow<StationSearchResult> = flowOf(
        StationSearchResult(
            stations = emptyList(),
            freshness = StationFreshness.Stale,
            fetchedAt = null,
            hasCachedSnapshot = false,
        ),
    )

    override fun observeWatchlist(query: WatchlistQuery): Flow<List<WatchedStationSummary>> {
        queries += query
        return summaries
    }

    override suspend fun refreshNearbyStations(query: StationQuery) = Unit

    override suspend fun updateWatchState(station: Station, watched: Boolean): WatchMutationResult = WatchMutationResult.Committed

    override suspend fun restoreWatchedStation(station: WatchedStationSummary): WatchMutationResult {
        restoreFailure?.let { throw it }
        summaries.value = listOf(station)
        return WatchMutationResult.Committed
    }

    override suspend fun removeWatchedStation(stationId: String): WatchMutationResult {
        removedStationIds += stationId
        removeFailure?.let { throw it }
        if (removeResult == WatchMutationResult.Superseded) return removeResult
        summaries.value = summaries.value.filterNot { it.id == stationId }
        return removeResult
    }
}
