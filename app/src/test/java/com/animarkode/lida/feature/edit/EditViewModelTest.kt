package com.animarkode.lida.feature.edit

import androidx.lifecycle.SavedStateHandle
import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.testing.FakeWatchRepository
import com.animarkode.lida.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val severance = WatchItem(
        title = "Severance", kind = Kind.SERIES, status = Status.FINISHED,
        season = 1, episode = 3, updatedAt = 1,
    )

    private fun newVm(repo: FakeWatchRepository) = EditViewModel(SavedStateHandle(), repo)
    private fun editVm(repo: FakeWatchRepository, id: String) = EditViewModel(SavedStateHandle(mapOf("id" to id)), repo)

    @Test
    fun save_blankTitle_setsErrorAndDoesNotSave() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("   ")
        vm.save()

        assertTrue(vm.uiState.value.titleError)
        assertFalse(vm.uiState.value.isSaved)
        assertTrue(repo.rows.isEmpty())
    }

    @Test
    fun save_trimsTitle() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("  Dune ")
        vm.save()

        assertEquals("Dune", repo.rows.single().title)
        assertTrue(vm.uiState.value.isSaved)
    }

    @Test
    fun save_twiceOnNewItem_createsOneRecord() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.save()
        vm.save()

        assertEquals(1, repo.rows.size)
    }

    @Test
    fun save_blankTimestamp_storesNull() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onTimeClear()
        vm.save()

        assertNull(repo.rows.single().timestamp)
    }

    @Test
    fun save_movie_clearsSeasonAndEpisode() {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.onKindChange(Kind.MOVIE)
        vm.save()

        val saved = repo.rows.single()
        assertEquals(Kind.MOVIE, saved.kind)
        assertNull(saved.season)
        assertNull(saved.episode)
    }

    @Test
    fun existingId_loadsFields() {
        val vm = editVm(FakeWatchRepository(listOf(severance)), severance.id)
        val state = vm.uiState.value

        assertFalse(state.isNew)
        assertEquals("Severance", state.title)
        assertEquals(Kind.SERIES, state.kind)
        assertEquals(1, state.season)
        assertEquals(3, state.episode)
        assertEquals(Status.FINISHED, state.status)
    }

    @Test
    fun existingEdit_keepsIdAndStatus() {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.onTitleChange("Severance S2")
        vm.save()

        val saved = repo.rows.single()
        assertEquals(severance.id, saved.id)
        assertEquals(Status.FINISHED, saved.status)
        assertEquals("Severance S2", saved.title)
    }

    @Test
    fun onTimeShift_fromNull_startsAtZero() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeShift(30)
        assertEquals(30, vm.uiState.value.timestampSeconds)
        vm.onTimeShift(300)
        assertEquals(330, vm.uiState.value.timestampSeconds)
    }

    @Test
    fun onTimeShift_clampsAtZeroAndMax() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeShift(-30)
        assertEquals(0, vm.uiState.value.timestampSeconds)
        vm.onTimeShift(Int.MAX_VALUE)
        assertEquals(MAX_TIMESTAMP_SECONDS, vm.uiState.value.timestampSeconds)
    }

    @Test
    fun onTimeClear_resetsToNull() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeShift(60)
        vm.onTimeClear()
        assertNull(vm.uiState.value.timestampSeconds)
    }

    @Test
    fun onTimeFieldChange_setsEachPart() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.HOURS, "1")
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12")
        vm.onTimeFieldChange(TimecodeField.SECONDS, "40")
        assertEquals(4360, vm.uiState.value.timestampSeconds)
    }

    @Test
    fun onTimeFieldChange_capsMinutesSecondsAndHours() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.MINUTES, "75")
        vm.onTimeFieldChange(TimecodeField.SECONDS, "99")
        assertEquals(59 * 60 + 59, vm.uiState.value.timestampSeconds)
        vm.onTimeFieldChange(TimecodeField.HOURS, "99")
        assertEquals(MAX_TIMESTAMP_SECONDS, vm.uiState.value.timestampSeconds)
    }

    @Test
    fun onTimeFieldChange_ignoresNonDigitsAndBlankMeansZero() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12")
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12a")
        assertEquals(720, vm.uiState.value.timestampSeconds)
        vm.onTimeFieldChange(TimecodeField.MINUTES, "")
        assertEquals(0, vm.uiState.value.timestampSeconds)
    }

    @Test
    fun storedTimestamp_loadsAsSecondsAndSavesBack() {
        val stored = severance.copy(timestamp = "1:12:40")
        val repo = FakeWatchRepository(listOf(stored))
        val vm = editVm(repo, stored.id)
        assertEquals(4360, vm.uiState.value.timestampSeconds)
        vm.save()
        assertEquals("1:12:40", repo.rows.single().timestamp)
    }

    @Test
    fun storedInvalidTimestamp_loadsAsNull() {
        val stored = severance.copy(timestamp = "garbage")
        val vm = editVm(FakeWatchRepository(listOf(stored)), stored.id)
        assertNull(vm.uiState.value.timestampSeconds)
    }

    @Test
    fun save_storesSelectedStatus() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onStatusChange(Status.PLANNED)
        vm.save()
        assertEquals(Status.PLANNED, repo.rows.single().status)
    }

    @Test
    fun newItem_defaultsToWatching() {
        assertEquals(Status.WATCHING, newVm(FakeWatchRepository()).uiState.value.status)
    }

    @Test
    fun seasonStepper_incrementsFromNullAndStopsAtOne() {
        val vm = newVm(FakeWatchRepository())
        vm.onSeasonDecrement()
        assertNull(vm.uiState.value.season)
        vm.onSeasonIncrement()
        assertEquals(1, vm.uiState.value.season)
        vm.onSeasonIncrement()
        assertEquals(2, vm.uiState.value.season)
        vm.onSeasonDecrement()
        vm.onSeasonDecrement()
        assertEquals(1, vm.uiState.value.season)
    }

    @Test
    fun episodeStepper_incrementsFromNullAndStopsAtOne() {
        val vm = newVm(FakeWatchRepository())
        vm.onEpisodeDecrement()
        assertNull(vm.uiState.value.episode)
        vm.onEpisodeIncrement()
        vm.onEpisodeIncrement()
        assertEquals(2, vm.uiState.value.episode)
        vm.onEpisodeDecrement()
        vm.onEpisodeDecrement()
        assertEquals(1, vm.uiState.value.episode)
    }

    @Test
    fun save_series_storesSeasonEpisodeAndTimestamp() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Ted Lasso")
        vm.onSeasonIncrement()
        vm.onEpisodeIncrement()
        vm.onTimeShift(1450)
        vm.save()

        val saved = repo.rows.single()
        assertEquals(1, saved.season)
        assertEquals(1, saved.episode)
        assertEquals("24:10", saved.timestamp)
    }

    @Test
    fun onStatusChange_overridesExistingItemStatus() {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.onStatusChange(Status.WATCHING)
        vm.save()
        assertEquals(Status.WATCHING, repo.rows.single().status)
    }

    @Test
    fun untouchedTimestamp_isSavedExactlyAsStored() {
        listOf("01:05", "75:30").forEach { stored ->
            val item = severance.copy(timestamp = stored)
            val repo = FakeWatchRepository(listOf(item))
            editVm(repo, item.id).save()
            assertEquals(stored, repo.rows.single().timestamp)
        }
    }

    @Test
    fun editedTimestamp_isRewrittenCanonically() {
        val item = severance.copy(timestamp = "01:05")
        val repo = FakeWatchRepository(listOf(item))
        val vm = editVm(repo, item.id)
        vm.onTimeShift(60)
        vm.save()
        assertEquals("2:05", repo.rows.single().timestamp)
    }

    @Test
    fun delete_marksSaved() = runTest {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.delete()

        assertTrue(vm.uiState.value.isSaved)
        assertTrue(repo.observeItems().first().isEmpty())
    }
}
