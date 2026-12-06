package com.animarkode.lida.feature.home

import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.emptyProgress
import com.animarkode.lida.testing.FakeWatchRepository
import com.animarkode.lida.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun item(title: String, updatedAt: Long, status: Status = Status.WATCHING, kind: Kind = Kind.SERIES, deleted: Boolean = false) =
        WatchItem(title = title, progress = kind.emptyProgress(), status = status, updatedAt = updatedAt, deleted = deleted)

    private fun vm(repo: FakeWatchRepository) = HomeViewModel(repo)

    private fun HomeViewModel.subscribe(scope: CoroutineScope) =
        scope.launch(mainDispatcherRule.dispatcher) { uiState.collect() }

    @Test
    fun initialState_isLoading() {
        assertTrue(vm(FakeWatchRepository()).uiState.value.isLoading)
    }

    @Test
    fun tabs_groupWatchingItemsByKind() = runTest {
        val repo = FakeWatchRepository(
            listOf(
                item("Show", 1, kind = Kind.SERIES),
                item("Dune", 2, kind = Kind.MOVIE),
                item("Berserk", 3, kind = Kind.MANGA),
                item("Other show", 4, kind = Kind.SERIES),
                item("Planned", 9, status = Status.PLANNED, kind = Kind.SERIES),
            ),
        )
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        val tabs = vm.uiState.value.tabs
        assertEquals(listOf("Other show", "Show"), tabs.getValue(Kind.SERIES).titles())
        assertEquals(listOf("Dune"), tabs.getValue(Kind.MOVIE).titles())
        assertEquals(listOf("Berserk"), tabs.getValue(Kind.MANGA).titles())
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun tabs_heroIsLatestOfThatKind() = runTest {
        val repo = FakeWatchRepository(
            listOf(
                item("Old", 1),
                item("Newest", 3),
                item("Newer movie", 5, kind = Kind.MOVIE),
                item("Planned", 9, status = Status.PLANNED),
                item("Middle", 2),
                item("Done", 8, status = Status.FINISHED),
            ),
        )
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        val series = vm.uiState.value.tabs.getValue(Kind.SERIES)
        assertEquals("Newest", series.hero?.title)
        assertEquals(listOf("Middle", "Old"), series.upNext.map { it.title })
    }

    @Test
    fun initialKind_isKindOfLatestWatching() = runTest {
        val repo = FakeWatchRepository(
            listOf(
                item("Show", 1, kind = Kind.SERIES),
                item("Berserk", 3, kind = Kind.MANGA),
                item("Dune", 2, kind = Kind.MOVIE),
                item("Finished movie", 9, status = Status.FINISHED, kind = Kind.MOVIE),
            ),
        )
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(Kind.MANGA, vm.uiState.value.initialKind)
    }

    @Test
    fun initialKind_withNothingWatching_isMovie() = runTest {
        val vm = vm(FakeWatchRepository(listOf(item("Planned", 1, status = Status.PLANNED, kind = Kind.MANGA))))
        vm.subscribe(backgroundScope)

        assertEquals(Kind.MOVIE, vm.uiState.value.initialKind)
    }

    @Test
    fun tabs_containEveryKind_evenWhenEmpty() = runTest {
        val vm = vm(FakeWatchRepository(listOf(item("Show", 1, kind = Kind.SERIES))))
        vm.subscribe(backgroundScope)

        val tabs = vm.uiState.value.tabs
        assertEquals(Kind.entries.toSet(), tabs.keys)
        assertEquals(HomeTab(), tabs.getValue(Kind.MOVIE))
        assertEquals(HomeTab(), tabs.getValue(Kind.MANGA))
    }

    private fun HomeTab.titles() = listOfNotNull(hero?.title) + upNext.map { it.title }

    @Test
    fun emptyState_hasEmptyTabs() = runTest {
        val vm = vm(FakeWatchRepository())
        vm.subscribe(backgroundScope)

        assertTrue(vm.uiState.value.tabs.values.all { it.hero == null && it.upNext.isEmpty() })
        assertFalse(vm.uiState.value.isLoading)
    }
}
