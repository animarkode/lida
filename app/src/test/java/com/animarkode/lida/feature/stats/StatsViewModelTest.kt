package com.animarkode.lida.feature.stats

import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.progress.SeriesProgress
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

class StatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.of("Europe/Kyiv")
    private fun at(year: Int, month: Int, day: Int) = LocalDateTime.of(year, month, day, 12, 0).atZone(zone).toInstant().toEpochMilli()
    private val now = at(2026, 3, 18)

    private val show = WatchItem(id = "s", title = "Severance", progress = SeriesProgress(1, 1), updatedAt = 1)

    private fun StatsViewModel.subscribe(scope: CoroutineScope) =
        scope.launch(mainDispatcherRule.dispatcher) { uiState.collect() }

    private fun repoWithEvents() = FakeWatchRepository(listOf(show), clock = { now }).apply {
        addEvent(WatchEvent(itemId = "s", at = at(2026, 3, 17), type = EventType.EPISODE_WATCHED))
        addEvent(WatchEvent(itemId = "s", at = at(2026, 1, 10), type = EventType.EPISODE_WATCHED))
    }

    @Test
    fun startsLoadingThenShowsTheMonth() = runTest {
        val vm = StatsViewModel(repoWithEvents(), { now }, zone)
        assertTrue(vm.uiState.value.isLoading)
        vm.subscribe(backgroundScope)

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(StatsPeriod.MONTH, state.period)
        assertEquals(1, state.stats.totals.episodes)
    }

    @Test
    fun onPeriodChange_recomputes() = runTest {
        val vm = StatsViewModel(repoWithEvents(), { now }, zone)
        vm.subscribe(backgroundScope)

        vm.onPeriodChange(StatsPeriod.YEAR)

        assertEquals(StatsPeriod.YEAR, vm.uiState.value.period)
        assertEquals(2, vm.uiState.value.stats.totals.episodes)
    }

    @Test
    fun savingProgress_updatesStats() = runTest {
        val repo = repoWithEvents()
        val vm = StatsViewModel(repo, { now }, zone)
        vm.subscribe(backgroundScope)

        repo.save(show.copy(progress = SeriesProgress(1, 3)))

        assertEquals(StatsPeriod.MONTH, vm.uiState.value.period)
        assertEquals(1 + 2, vm.uiState.value.stats.totals.episodes)
    }
}
