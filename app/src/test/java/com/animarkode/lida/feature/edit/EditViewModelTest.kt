package com.animarkode.lida.feature.edit

import androidx.lifecycle.SavedStateHandle
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.feature.edit.progress.MangaDraft
import com.animarkode.lida.feature.edit.progress.MovieDraft
import com.animarkode.lida.feature.edit.progress.SeriesDraft
import com.animarkode.lida.feature.edit.progress.TimedDraft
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
        title = "Severance", progress = SeriesProgress(season = 1, episode = 3), status = Status.WATCHING,
        updatedAt = 1, platform = "Apple TV+", notes = "Great",
    )
    private val berserk = WatchItem(title = "Berserk", progress = MangaProgress(volume = 2, chapter = 15, page = 12), updatedAt = 1)

    private fun newVm(repo: FakeWatchRepository, kind: String? = null) =
        EditViewModel(SavedStateHandle(if (kind == null) emptyMap() else mapOf("kind" to kind)), repo)

    private fun editVm(repo: FakeWatchRepository, id: String) = EditViewModel(SavedStateHandle(mapOf("id" to id)), repo)

    private val EditViewModel.state get() = uiState.value
    private val EditViewModel.time: Int? get() = (state.draft as TimedDraft).timestampSeconds

    // Adding

    @Test
    fun newItem_startsAtTheFirstEpisodeAndWatching() {
        val vm = newVm(FakeWatchRepository())
        assertTrue(vm.state.isNew)
        assertEquals(SeriesDraft(1, 1, null), vm.state.draft)
        assertEquals(Status.WATCHING, vm.state.status)
    }

    @Test
    fun newItem_kindFromRoute_setsItsDraft() {
        assertEquals(MangaDraft(1, 1, null), newVm(FakeWatchRepository(), "MANGA").state.draft)
        assertEquals(MovieDraft(null), newVm(FakeWatchRepository(), "MOVIE").state.draft)
        assertEquals(SeriesDraft(1, 1, null), newVm(FakeWatchRepository(), "COMIC").state.draft)
    }

    @Test
    fun add_isBlockedUntilTheTitleIsNotBlank() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        assertFalse(vm.state.canSave)
        vm.onTitleChange("   ")
        vm.save()
        assertTrue(repo.rows.isEmpty())

        vm.onTitleChange("Dune")
        assertTrue(vm.state.canSave)
    }

    @Test
    fun add_trimsTextAndLeavesBlankPlatformAndNotesNull() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo, "MOVIE")
        vm.onTitleChange("  Dune ")
        vm.onPlatformChange("  ")
        vm.onNotesChange("  Skip the recap.  ")
        vm.save()

        val saved = repo.rows.single()
        assertEquals("Dune", saved.title)
        assertNull(saved.platform)
        assertEquals("Skip the recap.", saved.notes)
    }

    @Test
    fun add_reportsTheResultWithAReceiptThatUndoes() = runTest {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Ted Lasso")
        vm.save()
        vm.save()

        val result = vm.state.result as EditResult.Added
        assertEquals("Ted Lasso", result.title)
        assertEquals(1, repo.rows.size)
        repo.undo(result.receipt)
        assertTrue(repo.observeItems().first().isEmpty())
    }

    // Editing

    @Test
    fun edit_loadsTheItem() {
        val vm = editVm(FakeWatchRepository(listOf(severance)), severance.id)
        assertFalse(vm.state.isNew)
        assertEquals("Severance", vm.state.title)
        assertEquals(SeriesDraft(1, 3, null), vm.state.draft)
        assertEquals(Status.WATCHING, vm.state.status)
    }

    @Test
    fun edit_isBlockedUntilProgressOrStatusChanges_andResetRestoresThem() {
        val vm = editVm(FakeWatchRepository(listOf(severance)), severance.id)
        assertFalse(vm.state.changed)
        assertFalse(vm.state.canSave)

        vm.onDraftChange(SeriesDraft(1, 4, null))
        vm.onStatusChange(Status.STOPPED)
        assertTrue(vm.state.changed)
        assertTrue(vm.state.canSave)
        assertEquals(SeriesDraft(1, 3, null), vm.state.originalDraft)

        vm.onReset()
        assertEquals(SeriesDraft(1, 3, null), vm.state.draft)
        assertEquals(Status.WATCHING, vm.state.status)
        assertFalse(vm.state.changed)
    }

    @Test
    fun edit_savesProgressAndStatus_keepsEverythingElse_andRecordsEpisodes() {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.onDraftChange(SeriesDraft(1, 5, null))
        vm.onStatusChange(Status.FINISHED)
        vm.save()

        val saved = repo.rows.single()
        assertEquals(severance.copy(progress = SeriesProgress(1, 5), status = Status.FINISHED, updatedAt = saved.updatedAt), saved)
        assertEquals(
            listOf(EventType.EPISODE_WATCHED, EventType.EPISODE_WATCHED, EventType.FINISHED),
            repo.events.map { it.type },
        )
        assertEquals("Severance", (vm.state.result as EditResult.Updated).title)
    }

    @Test
    fun edit_manga_savesVolumeChapterPage() {
        val repo = FakeWatchRepository(listOf(berserk))
        val vm = editVm(repo, berserk.id)
        vm.onDraftChange(MangaDraft(3, 20, null))
        vm.save()
        assertEquals(MangaProgress(3, 20, null), repo.rows.single().progress)
    }

    @Test
    fun edit_untouchedTimestampKeepsItsStoredFormat() {
        val item = severance.copy(progress = SeriesProgress(1, 3, "01:05"))
        val repo = FakeWatchRepository(listOf(item))
        val vm = editVm(repo, item.id)
        vm.onStatusChange(Status.STOPPED)
        vm.save()
        assertEquals("01:05", (repo.rows.single().progress as SeriesProgress).timestamp)
    }

    @Test
    fun delete_softDeletesAndReturnsAnUndoableReceipt() = runTest {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.delete()

        val result = vm.state.result as EditResult.Deleted
        assertTrue(repo.observeItems().first().isEmpty())
        repo.undo(result.receipt)
        assertEquals(listOf("Severance"), repo.observeItems().first().map { it.title })
    }

    // Timecode

    @Test
    fun onTimeDigits_readsTheLastTwoDigitsAsSeconds() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeDigits("11240")
        assertEquals("11240", vm.state.timeDigits)
        assertEquals(4360, vm.time)
    }

    @Test
    fun onTimeDigits_dropsNonDigitsAndLeadingZeros_andCapsAtSixDigits() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeDigits("0:24:10")
        assertEquals("2410", vm.state.timeDigits)
        assertEquals(1450, vm.time)
        vm.onTimeDigits("1234567")
        assertEquals("2410", vm.state.timeDigits)
    }

    @Test
    fun onTimeDigits_blankClearsTheTime() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeDigits("2410")
        vm.onTimeDigits("")
        assertNull(vm.time)
    }

    @Test
    fun storedTimestamp_loadsAsDigits() {
        val item = severance.copy(progress = SeriesProgress(1, 3, "1:12:40"))
        val vm = editVm(FakeWatchRepository(listOf(item)), item.id)
        assertEquals("11240", vm.state.timeDigits)
        assertEquals(4360, vm.time)
    }

    @Test
    fun onReset_restoresTheTimeDigits() {
        val item = severance.copy(progress = SeriesProgress(1, 3, "24:10"))
        val vm = editVm(FakeWatchRepository(listOf(item)), item.id)
        vm.onTimeDigits("3000")
        vm.onReset()
        assertEquals("2410", vm.state.timeDigits)
    }
}
