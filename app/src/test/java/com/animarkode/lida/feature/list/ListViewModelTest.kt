package com.animarkode.lida.feature.list

import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.testing.FakeWatchRepository
import com.animarkode.lida.testing.MainDispatcherRule
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun ListViewModel.subscribe(scope: kotlinx.coroutines.CoroutineScope) =
        scope.launch(mainDispatcherRule.dispatcher) { uiState.collect() }

    @Test
    fun initialState_isLoading() {
        assertTrue(ListViewModel(FakeWatchRepository()).uiState.value.isLoading)
    }

    @Test
    fun emitsItemsFromRepository() = runTest {
        val vm = ListViewModel(FakeWatchRepository(listOf(WatchItem(title = "Dune", progress = MovieProgress(), updatedAt = 1))))
        vm.subscribe(backgroundScope)

        assertEquals(listOf("Dune"), vm.uiState.value.items.map { it.title })
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun onAdvance_delegatesToRepository() = runTest {
        val item = WatchItem(title = "Severance", progress = SeriesProgress(season = 1, episode = 1), updatedAt = 1)
        val vm = ListViewModel(FakeWatchRepository(listOf(item)))
        vm.subscribe(backgroundScope)

        vm.onAdvance(item.id)

        assertEquals(SeriesProgress(season = 1, episode = 2), vm.uiState.value.items.single().progress)
    }

    @Test
    fun deletedItems_areNotShown() = runTest {
        val vm = ListViewModel(
            FakeWatchRepository(listOf(WatchItem(title = "Gone", progress = MovieProgress(), updatedAt = 1, deleted = true))),
        )
        vm.subscribe(backgroundScope)

        assertTrue(vm.uiState.value.items.isEmpty())
        assertFalse(vm.uiState.value.isLoading)
    }

    private val mixed = listOf(
        WatchItem(title = "A", progress = SeriesProgress(), status = Status.WATCHING, updatedAt = 1),
        WatchItem(title = "B", progress = MovieProgress(), status = Status.WATCHING, updatedAt = 2),
        WatchItem(title = "C", progress = MovieProgress(), status = Status.PLANNED, updatedAt = 3),
        WatchItem(title = "D", progress = MovieProgress(), status = Status.FINISHED, updatedAt = 4),
    )

    @Test
    fun defaultFilter_isWatching_andItemsAreFiltered() = runTest {
        val vm = ListViewModel(FakeWatchRepository(mixed))
        vm.subscribe(backgroundScope)

        assertEquals(Status.WATCHING, vm.uiState.value.filter)
        assertEquals(listOf("B", "A"), vm.uiState.value.items.map { it.title })
    }

    @Test
    fun onFilterChange_switchesItems() = runTest {
        val vm = ListViewModel(FakeWatchRepository(mixed))
        vm.subscribe(backgroundScope)

        vm.onFilterChange(Status.FINISHED)

        assertEquals(Status.FINISHED, vm.uiState.value.filter)
        assertEquals(listOf("D"), vm.uiState.value.items.map { it.title })
    }

    @Test
    fun counts_arePerStatus_regardlessOfFilter() = runTest {
        val vm = ListViewModel(FakeWatchRepository(mixed))
        vm.subscribe(backgroundScope)
        vm.onFilterChange(Status.PLANNED)

        assertEquals(
            mapOf(Status.WATCHING to 2, Status.PLANNED to 1, Status.FINISHED to 1),
            vm.uiState.value.counts,
        )
    }

    @Test
    fun isEmptyLibrary_trueOnlyWhenNoItemsAtAll() = runTest {
        val empty = ListViewModel(FakeWatchRepository())
        empty.subscribe(backgroundScope)
        assertTrue(empty.uiState.value.isEmptyLibrary)

        val full = ListViewModel(FakeWatchRepository(mixed))
        full.subscribe(backgroundScope)
        full.onFilterChange(Status.FINISHED)
        assertFalse(full.uiState.value.isEmptyLibrary)
    }

    @Test
    fun isEmptyLibrary_falseWhileLoading() {
        assertFalse(ListViewModel(FakeWatchRepository()).uiState.value.isEmptyLibrary)
    }

    @Test
    fun filter_survivesRepositoryEmission() = runTest {
        val series = WatchItem(title = "S", progress = SeriesProgress(season = 1, episode = 1), status = Status.WATCHING, updatedAt = 1)
        val finished = WatchItem(title = "D", progress = MovieProgress(), status = Status.FINISHED, updatedAt = 2)
        val vm = ListViewModel(FakeWatchRepository(listOf(series, finished)))
        vm.subscribe(backgroundScope)
        vm.onFilterChange(Status.FINISHED)

        vm.onAdvance(series.id)

        assertEquals(Status.FINISHED, vm.uiState.value.filter)
        assertEquals(listOf("D"), vm.uiState.value.items.map { it.title })
    }
}
