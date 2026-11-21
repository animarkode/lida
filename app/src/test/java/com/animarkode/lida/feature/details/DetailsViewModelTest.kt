package com.animarkode.lida.feature.details

import androidx.lifecycle.SavedStateHandle
import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.testing.FakeWatchRepository
import com.animarkode.lida.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val severance = WatchItem(title = "Severance", kind = Kind.SERIES, season = 1, episode = 1, updatedAt = 1)

    private fun vm(repo: FakeWatchRepository, id: String) =
        DetailsViewModel(SavedStateHandle(mapOf("id" to id)), repo)

    private fun DetailsViewModel.subscribe(scope: CoroutineScope) =
        scope.launch(mainDispatcherRule.dispatcher) { uiState.collect() }

    @Test
    fun initialState_isLoading() {
        assertEquals(DetailsUiState.Loading, vm(FakeWatchRepository(listOf(severance)), severance.id).uiState.value)
    }

    @Test
    fun loadsTheItem() = runTest {
        val vm = vm(FakeWatchRepository(listOf(severance)), severance.id)
        vm.subscribe(backgroundScope)

        assertEquals(DetailsUiState.Content(severance), vm.uiState.value)
    }

    @Test
    fun reactsToRepositoryUpdates() = runTest {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = vm(repo, severance.id)
        vm.subscribe(backgroundScope)

        repo.save(severance.copy(title = "Severance S2"))

        assertEquals("Severance S2", (vm.uiState.value as DetailsUiState.Content).item.title)
    }

    @Test
    fun becomesMissingAfterDelete() = runTest {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = vm(repo, severance.id)
        vm.subscribe(backgroundScope)

        repo.delete(severance.id)

        assertEquals(DetailsUiState.Missing, vm.uiState.value)
    }

    @Test
    fun unknownId_isMissing() = runTest {
        val vm = vm(FakeWatchRepository(), "nope")
        vm.subscribe(backgroundScope)

        assertEquals(DetailsUiState.Missing, vm.uiState.value)
    }

    @Test
    fun onIncrementEpisode_delegatesToRepository() = runTest {
        val vm = vm(FakeWatchRepository(listOf(severance)), severance.id)
        vm.subscribe(backgroundScope)

        vm.onIncrementEpisode()

        assertTrue((vm.uiState.value as DetailsUiState.Content).item.episode == 2)
    }
}
