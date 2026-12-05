package com.animarkode.lida.feature.home

import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.SeriesProgress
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
import java.time.LocalDateTime
import java.time.ZoneId

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.of("Europe/Kyiv")
    private fun millis(year: Int, month: Int, day: Int, hour: Int = 12) =
        LocalDateTime.of(year, month, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Fixed "now": 15 Mar 2026, noon. Month starts 1 Mar 2026 00:00 in [zone]. */
    private val nowMillis = millis(2026, 3, 15)

    private fun item(title: String, updatedAt: Long, status: Status = Status.WATCHING, kind: Kind = Kind.SERIES, deleted: Boolean = false) =
        WatchItem(title = title, progress = kind.emptyProgress(), status = status, updatedAt = updatedAt, deleted = deleted)

    private fun vm(repo: FakeWatchRepository, clock: () -> Long = { nowMillis }) = HomeViewModel(repo, clock, zone)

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
    fun emptyState_hasEmptyTabsAndZeroStats() = runTest {
        val vm = vm(FakeWatchRepository(listOf(item("Planned", 1, status = Status.PLANNED))))
        vm.subscribe(backgroundScope)

        assertTrue(vm.uiState.value.tabs.values.all { it == HomeTab() })
        assertEquals(MonthStats(), vm.uiState.value.stats)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun stats_excludeLastDayOfPreviousMonth_includeFirstInstantOfThisMonth() = runTest {
        val series = item("Show", 1)
        val repo = FakeWatchRepository(listOf(series))
        repo.addEvent(WatchEvent(itemId = series.id, at = millis(2026, 2, 28, 23) + 59 * 60_000, type = EventType.EPISODE_WATCHED))
        repo.addEvent(WatchEvent(itemId = series.id, at = millis(2026, 3, 1, 0), type = EventType.EPISODE_WATCHED))
        repo.addEvent(WatchEvent(itemId = series.id, at = millis(2026, 3, 14), type = EventType.EPISODE_WATCHED))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(2, vm.uiState.value.stats.episodes)
    }

    @Test
    fun stats_countMoviesSeparatelyFromFinishedSeries() = runTest {
        val movie = item("Dune", 1, status = Status.FINISHED, kind = Kind.MOVIE)
        val show = item("Show", 2, status = Status.FINISHED, kind = Kind.SERIES)
        val repo = FakeWatchRepository(listOf(movie, show))
        repo.addEvent(WatchEvent(itemId = movie.id, at = millis(2026, 3, 5), type = EventType.FINISHED))
        repo.addEvent(WatchEvent(itemId = show.id, at = millis(2026, 3, 6), type = EventType.FINISHED))
        repo.addEvent(WatchEvent(itemId = show.id, at = millis(2026, 3, 2), type = EventType.EPISODE_WATCHED))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(MonthStats(episodes = 1, finished = 2, movies = 1), vm.uiState.value.stats)
    }

    @Test
    fun stats_countATitleFinishedTwiceInTheSameMonthOnce_episodesStayPerEvent() = runTest {
        val movie = item("Dune", 1, status = Status.FINISHED, kind = Kind.MOVIE)
        val repo = FakeWatchRepository(listOf(movie))
        // finished -> watching -> finished again, all in March
        repo.addEvent(WatchEvent(itemId = movie.id, at = millis(2026, 3, 2), type = EventType.FINISHED))
        repo.addEvent(WatchEvent(itemId = movie.id, at = millis(2026, 3, 9), type = EventType.FINISHED))
        repo.addEvent(WatchEvent(itemId = movie.id, at = millis(2026, 3, 3), type = EventType.EPISODE_WATCHED))
        repo.addEvent(WatchEvent(itemId = movie.id, at = millis(2026, 3, 4), type = EventType.EPISODE_WATCHED))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(MonthStats(episodes = 2, finished = 1, movies = 1), vm.uiState.value.stats)
    }

    @Test
    fun stats_countsChapterReadEvents() = runTest {
        val manga = item("Berserk", 1, kind = Kind.MANGA)
        val repo = FakeWatchRepository(listOf(manga))
        repo.addEvent(WatchEvent(itemId = manga.id, at = millis(2026, 2, 27), type = EventType.CHAPTER_READ))
        repo.addEvent(WatchEvent(itemId = manga.id, at = millis(2026, 3, 3), type = EventType.CHAPTER_READ))
        repo.addEvent(WatchEvent(itemId = manga.id, at = millis(2026, 3, 4), type = EventType.CHAPTER_READ))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(MonthStats(episodes = 0, chapters = 2, finished = 0, movies = 0), vm.uiState.value.stats)
    }

    @Test
    fun stats_ignoreEventsOfDeletedItems() = runTest {
        val gone = item("Gone", 1, deleted = true)
        val kept = item("Kept", 2)
        val repo = FakeWatchRepository(listOf(gone, kept))
        repo.addEvent(WatchEvent(itemId = gone.id, at = millis(2026, 3, 3), type = EventType.EPISODE_WATCHED))
        repo.addEvent(WatchEvent(itemId = kept.id, at = millis(2026, 3, 3), type = EventType.EPISODE_WATCHED))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        assertEquals(1, vm.uiState.value.stats.episodes)
    }

    @Test
    fun monthStart_followsTheClockWhenFlowsEmit() = runTest {
        val series = item("Show", 1)
        val repo = FakeWatchRepository(listOf(series))
        repo.addEvent(WatchEvent(itemId = series.id, at = millis(2026, 3, 20), type = EventType.EPISODE_WATCHED))
        var clock = nowMillis
        val vm = vm(repo) { clock }
        vm.subscribe(backgroundScope)
        assertEquals(1, vm.uiState.value.stats.episodes)

        clock = millis(2026, 4, 1, 1) // month rolled over while the app stayed open
        repo.advanceProgress(series.id) // any emission re-reads the clock; its event is at the fake's tiny counter
        assertEquals(0, vm.uiState.value.stats.episodes)
    }

    @Test
    fun onAdvance_delegatesToRepository() = runTest {
        val series = item("Show", 1)
        val repo = FakeWatchRepository(listOf(series))
        val vm = vm(repo)
        vm.subscribe(backgroundScope)

        vm.onAdvance(series.id)

        assertEquals(SeriesProgress(season = 1, episode = 1), repo.rows.single().progress)
    }
}
