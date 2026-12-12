package com.gasstation.feature.settings

import com.gasstation.core.model.BrandFilter
import com.gasstation.core.model.FuelType
import com.gasstation.core.model.MapProvider
import com.gasstation.core.model.SearchRadius
import com.gasstation.core.model.SortOrder
import com.gasstation.domain.settings.SettingsRepository
import com.gasstation.domain.settings.model.UserPreferences
import com.gasstation.domain.settings.usecase.ObserveUserPreferencesUseCase
import com.gasstation.domain.settings.usecase.UpdateBrandFilterUseCase
import com.gasstation.domain.settings.usecase.UpdateFuelTypeUseCase
import com.gasstation.domain.settings.usecase.UpdateMapProviderUseCase
import com.gasstation.domain.settings.usecase.UpdatePreferredSortOrderUseCase
import com.gasstation.domain.settings.usecase.UpdateSearchRadiusUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Test
    fun `settings exposes loading without default selections before first emission`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository()
            val viewModel = settingsViewModel(repository)

            advanceUntilIdle()

            assertEquals(SettingsUiState.Loading, viewModel.uiState.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `read failure restores persisted selections only when retry succeeds`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val expected = UserPreferences.default().copy(fuelType = FuelType.DIESEL)
            val repository = ControllableSettingsRepository(initial = expected, failFirstRead = true)
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()
            assertEquals(SettingsUiState.LoadFailed, viewModel.uiState.value)

            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.GASOLINE))
            viewModel.onAction(SettingsAction.RetryLoad)
            assertEquals(SettingsUiState.Loading, viewModel.uiState.value)
            advanceUntilIdle()

            assertEquals(SettingsUiState.Ready(expected), viewModel.uiState.value)
            assertEquals(0, repository.updateCallCount)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `read failure during save keeps choices locked and resumes observation after commit`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val initial = UserPreferences.default()
            val repository = ControllableSettingsRepository(initial)
            val write = repository.suspendWrites()
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()
            val choice = SettingsAction.FuelTypeSelected(FuelType.DIESEL)
            viewModel.onAction(choice)
            runCurrent()
            repository.interruptRead()
            runCurrent()
            assertEquals(SettingsUiState.Ready(initial, choice), viewModel.uiState.value)
            viewModel.onAction(SettingsAction.MapProviderSelected(MapProvider.NAVER_MAP))
            write.release.complete(Unit)
            advanceUntilIdle()

            assertEquals(1, repository.updateCallCount)
            assertEquals(SettingsUiState.Ready(initial.copy(fuelType = FuelType.DIESEL)), viewModel.uiState.value)
            assertEquals(2, repository.subscriptions)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `failed pending choice returns to committed value and admits retry`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(UserPreferences.default())
            val write = repository.suspendWrites()
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()
            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            runCurrent()
            val pending = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(FuelType.GASOLINE, pending.preferences.fuelType)
            assertEquals("DIESEL", pending.optionsFor(SettingsSection.FuelType).single { it.isSelected }.key)
            write.release.completeExceptionally(IllegalStateException("store unavailable"))
            advanceUntilIdle()
            assertEquals(SettingsUiState.Ready(UserPreferences.default()), viewModel.uiState.value)

            repository.suspendWrites().release.complete(Unit)
            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            advanceUntilIdle()
            assertEquals(2, repository.updateCallCount)
            assertEquals(SettingsUiState.Ready(UserPreferences.default().copy(fuelType = FuelType.DIESEL)), viewModel.uiState.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `successful selection emits completion after committed state is ready`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(UserPreferences.default())
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            val effects = mutableListOf<SettingsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(effects::add)
            }
            viewModel.onAction(SettingsAction.SortOrderSelected(SortOrder.PRICE))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(SortOrder.PRICE, ready.preferences.sortOrder)
            assertEquals(null, ready.savingSection)
            assertEquals(listOf(SettingsEffect.SelectionSaved(SettingsSection.SortOrder, 1)), effects)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `failed selection keeps prior value and emits failure without completion`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(
                initial = UserPreferences.default(),
                updateFailure = IllegalStateException("write failed"),
            )
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            val effects = mutableListOf<SettingsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(effects::add)
            }
            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(FuelType.GASOLINE, ready.preferences.fuelType)
            assertEquals(listOf(SettingsEffect.SaveFailed(SettingsSection.FuelType, 1)), effects)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `successful selection produced without collector is delivered once after reattachment`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(UserPreferences.default())
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.SortOrderSelected(SortOrder.PRICE))
            advanceUntilIdle()

            val firstAttachment = mutableListOf<SettingsEffect>()
            val firstCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(firstAttachment::add)
            }
            runCurrent()

            assertEquals(
                listOf(SettingsEffect.SelectionSaved(SettingsSection.SortOrder, 1)),
                firstAttachment,
            )

            viewModel.effectHandled(firstAttachment.single())
            firstCollector.cancel()
            val secondAttachment = mutableListOf<SettingsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(secondAttachment::add)
            }
            runCurrent()

            assertEquals(emptyList<SettingsEffect>(), secondAttachment)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `failed selection produced without collector is delivered once after reattachment`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(
                initial = UserPreferences.default(),
                updateFailure = IllegalStateException("write failed"),
            )
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            advanceUntilIdle()

            val firstAttachment = mutableListOf<SettingsEffect>()
            val firstCollector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(firstAttachment::add)
            }
            runCurrent()

            assertEquals(listOf(SettingsEffect.SaveFailed(SettingsSection.FuelType, 1)), firstAttachment)

            viewModel.effectHandled(firstAttachment.single())
            firstCollector.cancel()
            val secondAttachment = mutableListOf<SettingsEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.pendingEffect.filterNotNull().collect(secondAttachment::add)
            }
            runCurrent()

            assertEquals(emptyList<SettingsEffect>(), secondAttachment)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `late acknowledgement cannot clear a second failure for the same option`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(UserPreferences.default(), updateFailure = IllegalStateException())
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()
            val choice = SettingsAction.FuelTypeSelected(FuelType.DIESEL)
            viewModel.onAction(choice)
            advanceUntilIdle()
            val first = checkNotNull(viewModel.pendingEffect.value)
            viewModel.onAction(choice)
            advanceUntilIdle()
            viewModel.effectHandled(first)
            assertEquals(SettingsEffect.SaveFailed(SettingsSection.FuelType, 2), viewModel.pendingEffect.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `preference writes admit only one immediate action while first is suspended`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = ControllableSettingsRepository(UserPreferences.default())
            val suspendedWrite = repository.suspendWrites()
            val viewModel = settingsViewModel(repository)
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.SortOrderSelected(SortOrder.PRICE))
            assertEquals(
                SettingsSection.SortOrder,
                (viewModel.uiState.value as SettingsUiState.Ready).savingSection,
            )
            val pending = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(SortOrder.DISTANCE, pending.preferences.sortOrder)
            assertEquals(SettingsAction.SortOrderSelected(SortOrder.PRICE), pending.pendingSelection)
            viewModel.onAction(SettingsAction.RetryLoad)
            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            runCurrent()

            assertEquals(1, repository.updateCallCount)
            suspendedWrite.release.complete(Unit)
            advanceUntilIdle()

            val afterFirst = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(SortOrder.PRICE, afterFirst.preferences.sortOrder)
            assertEquals(FuelType.GASOLINE, afterFirst.preferences.fuelType)
            assertEquals(null, afterFirst.savingSection)

            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            advanceUntilIdle()

            val afterSecond = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(2, repository.updateCallCount)
            assertEquals(FuelType.DIESEL, afterSecond.preferences.fuelType)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `changing sort order persists selection`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = FakeSettingsRepository(UserPreferences.default())
            val viewModel = SettingsViewModel(
                observeUserPreferences = ObserveUserPreferencesUseCase(repository),
                updatePreferredSortOrder = UpdatePreferredSortOrderUseCase(repository),
                updateFuelType = UpdateFuelTypeUseCase(repository),
                updateSearchRadius = UpdateSearchRadiusUseCase(repository),
                updateBrandFilter = UpdateBrandFilterUseCase(repository),
                updateMapProvider = UpdateMapProviderUseCase(repository),
            )
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.SortOrderSelected(SortOrder.PRICE))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(SortOrder.PRICE, ready.preferences.sortOrder)
            assertEquals(SortOrder.PRICE, repository.current.sortOrder)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `changing brand filter persists special legacy-mapped selection`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = FakeSettingsRepository(UserPreferences.default())
            val viewModel = SettingsViewModel(
                observeUserPreferences = ObserveUserPreferencesUseCase(repository),
                updatePreferredSortOrder = UpdatePreferredSortOrderUseCase(repository),
                updateFuelType = UpdateFuelTypeUseCase(repository),
                updateSearchRadius = UpdateSearchRadiusUseCase(repository),
                updateBrandFilter = UpdateBrandFilterUseCase(repository),
                updateMapProvider = UpdateMapProviderUseCase(repository),
            )
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.BrandFilterSelected(BrandFilter.ETC))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(BrandFilter.ETC, ready.preferences.brandFilter)
            assertEquals(BrandFilter.ETC, repository.current.brandFilter)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `changing fuel type persists selection`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = FakeSettingsRepository(UserPreferences.default())
            val viewModel = SettingsViewModel(
                observeUserPreferences = ObserveUserPreferencesUseCase(repository),
                updatePreferredSortOrder = UpdatePreferredSortOrderUseCase(repository),
                updateFuelType = UpdateFuelTypeUseCase(repository),
                updateSearchRadius = UpdateSearchRadiusUseCase(repository),
                updateBrandFilter = UpdateBrandFilterUseCase(repository),
                updateMapProvider = UpdateMapProviderUseCase(repository),
            )
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.FuelTypeSelected(FuelType.DIESEL))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(FuelType.DIESEL, ready.preferences.fuelType)
            assertEquals(FuelType.DIESEL, repository.current.fuelType)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `changing radius and map provider persists both selections`() = runTest(dispatcher) {
        Dispatchers.setMain(dispatcher)
        try {
            val repository = FakeSettingsRepository(UserPreferences.default())
            val viewModel = SettingsViewModel(
                observeUserPreferences = ObserveUserPreferencesUseCase(repository),
                updatePreferredSortOrder = UpdatePreferredSortOrderUseCase(repository),
                updateFuelType = UpdateFuelTypeUseCase(repository),
                updateSearchRadius = UpdateSearchRadiusUseCase(repository),
                updateBrandFilter = UpdateBrandFilterUseCase(repository),
                updateMapProvider = UpdateMapProviderUseCase(repository),
            )
            advanceUntilIdle()

            viewModel.onAction(SettingsAction.SearchRadiusSelected(SearchRadius.KM_5))
            advanceUntilIdle()
            viewModel.onAction(SettingsAction.MapProviderSelected(MapProvider.NAVER_MAP))
            advanceUntilIdle()

            val ready = viewModel.uiState.value as SettingsUiState.Ready
            assertEquals(SearchRadius.KM_5, ready.preferences.searchRadius)
            assertEquals(MapProvider.NAVER_MAP, ready.preferences.mapProvider)
            assertEquals(SearchRadius.KM_5, repository.current.searchRadius)
            assertEquals(MapProvider.NAVER_MAP, repository.current.mapProvider)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

internal fun settingsViewModel(repository: SettingsRepository) = SettingsViewModel(
    observeUserPreferences = ObserveUserPreferencesUseCase(repository),
    updatePreferredSortOrder = UpdatePreferredSortOrderUseCase(repository),
    updateFuelType = UpdateFuelTypeUseCase(repository),
    updateSearchRadius = UpdateSearchRadiusUseCase(repository),
    updateBrandFilter = UpdateBrandFilterUseCase(repository),
    updateMapProvider = UpdateMapProviderUseCase(repository),
)

internal class ControllableSettingsRepository(
    initial: UserPreferences? = null,
    private val updateFailure: Exception? = null,
    private var failFirstRead: Boolean = false,
) : SettingsRepository {
    private val state = MutableSharedFlow<UserPreferences>(replay = 1).apply {
        initial?.let(::tryEmit)
    }

    private var current = initial
    private var suspendedWrite: SuspendedSettingsWrite? = null

    var updateCallCount: Int = 0
        private set

    var subscriptions: Int = 0
        private set

    private var interruptNextEmission = false

    fun interruptRead() {
        interruptNextEmission = true
        state.tryEmit(requireNotNull(current))
    }

    override fun observeUserPreferences(): Flow<UserPreferences> = flow {
        subscriptions += 1
        if (failFirstRead) {
            failFirstRead = false
            error("Read failure")
        }
        state.collect {
            if (interruptNextEmission) {
                interruptNextEmission = false
                error("Read interrupted")
            }
            emit(it)
        }
    }

    override suspend fun updateUserPreferences(transform: (UserPreferences) -> UserPreferences): UserPreferences {
        updateCallCount += 1
        updateFailure?.let { throw it }
        suspendedWrite?.let { write ->
            write.started.complete(Unit)
            write.release.await()
        }
        return transform(requireNotNull(current)).also { committed ->
            current = committed
            state.emit(committed)
        }
    }

    fun suspendWrites(): SuspendedSettingsWrite = SuspendedSettingsWrite(
        started = CompletableDeferred(),
        release = CompletableDeferred(),
    ).also { suspendedWrite = it }
}

internal data class SuspendedSettingsWrite(val started: CompletableDeferred<Unit>, val release: CompletableDeferred<Unit>)

private class FakeSettingsRepository(initial: UserPreferences) : SettingsRepository {
    private val state = MutableStateFlow(initial)

    val current: UserPreferences
        get() = state.value

    override fun observeUserPreferences(): Flow<UserPreferences> = state

    override suspend fun updateUserPreferences(transform: (UserPreferences) -> UserPreferences): UserPreferences {
        state.value = transform(state.value)
        return state.value
    }
}
