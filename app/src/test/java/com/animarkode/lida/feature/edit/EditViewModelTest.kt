package com.animarkode.lida.feature.edit

import androidx.lifecycle.SavedStateHandle
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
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
        title = "Severance", progress = SeriesProgress(season = 1, episode = 3), status = Status.FINISHED,
        updatedAt = 1, platform = "Max",
    )

    private fun newVm(repo: FakeWatchRepository) = EditViewModel(SavedStateHandle(), repo)
    private fun editVm(repo: FakeWatchRepository, id: String) = EditViewModel(SavedStateHandle(mapOf("id" to id)), repo)

    /** The timecode of the current draft; only series and movie drafts have one. */
    private val EditViewModel.time: Int? get() = (uiState.value.draft as TimedDraft).timestampSeconds

    private val berserk = WatchItem(
        title = "Berserk", progress = MangaProgress(volume = 2, chapter = 15, page = 12),
        updatedAt = 1, platform = "Paper",
    )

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
        vm.onPlatformChange("Netflix")
        vm.save()

        assertEquals("Dune", repo.rows.single().title)
        assertTrue(vm.uiState.value.isSaved)
    }

    @Test
    fun save_twiceOnNewItem_createsOneRecord() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("Netflix")
        vm.save()
        vm.save()

        assertEquals(1, repo.rows.size)
    }

    @Test
    fun save_blankTimestamp_storesNull() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("Netflix")
        vm.onTimeClear()
        vm.save()

        assertEquals(SeriesProgress(), repo.rows.single().progress)
    }

    @Test
    fun save_movie_clearsSeasonAndEpisode() {
        val repo = FakeWatchRepository(listOf(severance))
        val vm = editVm(repo, severance.id)
        vm.onKindChange(Kind.MOVIE)
        vm.save()

        val saved = repo.rows.single()
        assertEquals(MovieProgress(), saved.progress)
    }

    @Test
    fun existingId_loadsFields() {
        val vm = editVm(FakeWatchRepository(listOf(severance)), severance.id)
        val state = vm.uiState.value

        assertFalse(state.isNew)
        assertEquals("Severance", state.title)
        assertEquals(SeriesDraft(season = 1, episode = 3, timestampSeconds = null), state.draft)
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
        assertEquals(30, vm.time)
        vm.onTimeShift(300)
        assertEquals(330, vm.time)
    }

    @Test
    fun onTimeShift_clampsAtZeroAndMax() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeShift(-30)
        assertEquals(0, vm.time)
        vm.onTimeShift(Int.MAX_VALUE)
        assertEquals(MAX_TIMESTAMP_SECONDS, vm.time)
    }

    @Test
    fun onTimeClear_resetsToNull() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeShift(60)
        vm.onTimeClear()
        assertNull(vm.time)
    }

    @Test
    fun onTimeFieldChange_setsEachPart() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.HOURS, "1")
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12")
        vm.onTimeFieldChange(TimecodeField.SECONDS, "40")
        assertEquals(4360, vm.time)
    }

    @Test
    fun onTimeFieldChange_capsMinutesSecondsAndHours() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.MINUTES, "75")
        vm.onTimeFieldChange(TimecodeField.SECONDS, "99")
        assertEquals(59 * 60 + 59, vm.time)
        vm.onTimeFieldChange(TimecodeField.HOURS, "99")
        assertEquals(MAX_TIMESTAMP_SECONDS, vm.time)
    }

    @Test
    fun onTimeFieldChange_ignoresNonDigitsAndBlankMeansZero() {
        val vm = newVm(FakeWatchRepository())
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12")
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12a")
        assertEquals(720, vm.time)
        vm.onTimeFieldChange(TimecodeField.MINUTES, "")
        assertEquals(0, vm.time)
    }

    @Test
    fun storedTimestamp_loadsAsSecondsAndSavesBack() {
        val stored = severance.copy(progress = SeriesProgress(season = 1, episode = 3, timestamp = "1:12:40"))
        val repo = FakeWatchRepository(listOf(stored))
        val vm = editVm(repo, stored.id)
        assertEquals(4360, vm.time)
        vm.save()
        assertEquals(SeriesProgress(season = 1, episode = 3, timestamp = "1:12:40"), repo.rows.single().progress)
    }

    @Test
    fun storedInvalidTimestamp_loadsAsNull() {
        val stored = severance.copy(progress = SeriesProgress(season = 1, episode = 3, timestamp = "garbage"))
        val vm = editVm(FakeWatchRepository(listOf(stored)), stored.id)
        assertNull(vm.time)
    }

    @Test
    fun save_storesSelectedStatus() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("Netflix")
        vm.onStatusChange(Status.PLANNED)
        vm.save()
        assertEquals(Status.PLANNED, repo.rows.single().status)
    }

    @Test
    fun newItem_defaultsToWatching() {
        assertEquals(Status.WATCHING, newVm(FakeWatchRepository()).uiState.value.status)
    }

    @Test
    fun onDraftChange_replacesTheDraft() {
        val vm = newVm(FakeWatchRepository())
        vm.onDraftChange(SeriesDraft(season = 2, episode = 5, timestampSeconds = null))
        assertEquals(SeriesDraft(season = 2, episode = 5, timestampSeconds = null), vm.uiState.value.draft)
    }

    @Test
    fun newItem_startsWithAnEmptySeriesDraft() {
        assertEquals(SeriesDraft(null, null, null), newVm(FakeWatchRepository()).uiState.value.draft)
    }

    @Test
    fun onKindChange_toMovie_keepsTheTime() {
        val vm = newVm(FakeWatchRepository())
        vm.onDraftChange(SeriesDraft(season = 2, episode = 5, timestampSeconds = 90))
        vm.onKindChange(Kind.MOVIE)
        assertEquals(MovieDraft(timestampSeconds = 90), vm.uiState.value.draft)
    }

    @Test
    fun onKindChange_toTheSameKind_keepsTheDraft() {
        val vm = newVm(FakeWatchRepository())
        vm.onDraftChange(SeriesDraft(season = 2, episode = 5, timestampSeconds = 90))
        vm.onKindChange(Kind.SERIES)
        assertEquals(SeriesDraft(season = 2, episode = 5, timestampSeconds = 90), vm.uiState.value.draft)
    }

    @Test
    fun load_manga_fillsMangaDraft() {
        val vm = editVm(FakeWatchRepository(listOf(berserk)), berserk.id)
        assertEquals(MangaDraft(volume = 2, chapter = 15, page = 12), vm.uiState.value.draft)
    }

    @Test
    fun save_manga_storesVolumeChapterPage() {
        val repo = FakeWatchRepository(listOf(berserk))
        val vm = editVm(repo, berserk.id)
        vm.onDraftChange(MangaDraft(volume = 3, chapter = 20, page = null))
        vm.save()
        assertEquals(MangaProgress(volume = 3, chapter = 20, page = null), repo.rows.single().progress)
    }

    @Test
    fun save_untouchedManga_keepsItsProgress() {
        val repo = FakeWatchRepository(listOf(berserk))
        editVm(repo, berserk.id).save()
        assertEquals(MangaProgress(volume = 2, chapter = 15, page = 12), repo.rows.single().progress)
    }

    @Test
    fun timeShift_onMangaDraft_doesNothing() {
        val vm = editVm(FakeWatchRepository(listOf(berserk)), berserk.id)
        vm.onTimeShift(60)
        vm.onTimeFieldChange(TimecodeField.MINUTES, "12")
        vm.onTimeClear()
        assertEquals(MangaDraft(volume = 2, chapter = 15, page = 12), vm.uiState.value.draft)
    }

    @Test
    fun save_series_storesSeasonEpisodeAndTimestamp() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Ted Lasso")
        vm.onPlatformChange("Netflix")
        vm.onDraftChange(SeriesDraft(season = 1, episode = 1, timestampSeconds = null))
        vm.onTimeShift(1450)
        vm.save()

        assertEquals(SeriesProgress(season = 1, episode = 1, timestamp = "24:10"), repo.rows.single().progress)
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
            val item = severance.copy(progress = SeriesProgress(season = 1, episode = 3, timestamp = stored))
            val repo = FakeWatchRepository(listOf(item))
            editVm(repo, item.id).save()
            assertEquals(stored, (repo.rows.single().progress as SeriesProgress).timestamp)
        }
    }

    @Test
    fun editedTimestamp_isRewrittenCanonically() {
        val item = severance.copy(progress = SeriesProgress(season = 1, episode = 3, timestamp = "01:05"))
        val repo = FakeWatchRepository(listOf(item))
        val vm = editVm(repo, item.id)
        vm.onTimeShift(60)
        vm.save()
        assertEquals("2:05", (repo.rows.single().progress as SeriesProgress).timestamp)
    }

    @Test
    fun save_blankPlatform_setsErrorAndDoesNotSave() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("   ")
        vm.save()

        assertTrue(vm.uiState.value.platformError)
        assertFalse(vm.uiState.value.titleError)
        assertEquals(1, vm.uiState.value.errorCount)
        assertFalse(vm.uiState.value.isSaved)
        assertTrue(repo.rows.isEmpty())
    }

    @Test
    fun save_blankTitleAndPlatform_countsBothErrors() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.save()

        assertTrue(vm.uiState.value.titleError)
        assertTrue(vm.uiState.value.platformError)
        assertEquals(2, vm.uiState.value.errorCount)
        assertTrue(repo.rows.isEmpty())
    }

    @Test
    fun onPlatformChange_clearsOnlyPlatformError() {
        val vm = newVm(FakeWatchRepository())
        vm.save()
        vm.onPlatformChange("Max")

        assertFalse(vm.uiState.value.platformError)
        assertTrue(vm.uiState.value.titleError)
        assertEquals(1, vm.uiState.value.errorCount)
    }

    @Test
    fun save_trimsPlatform() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("  Apple TV+ ")
        vm.save()
        assertEquals("Apple TV+", repo.rows.single().platform)
    }

    @Test
    fun legacyItemWithoutPlatform_mustGetOneBeforeSaving() {
        val legacy = severance.copy(platform = null)
        val repo = FakeWatchRepository(listOf(legacy))
        val vm = editVm(repo, legacy.id)
        assertEquals("", vm.uiState.value.platform)
        vm.save()
        assertTrue(vm.uiState.value.platformError)
        assertNull(repo.rows.single().platform)

        vm.onPlatformChange("Hulu")
        vm.save()
        assertEquals("Hulu", repo.rows.single().platform)
    }

    @Test
    fun onRatingChange_setsTogglesAndIgnoresOutOfRange() {
        val vm = newVm(FakeWatchRepository())
        vm.onRatingChange(4)
        assertEquals(4, vm.uiState.value.rating)
        vm.onRatingChange(2)
        assertEquals(2, vm.uiState.value.rating)
        vm.onRatingChange(2)
        assertNull(vm.uiState.value.rating)
        vm.onRatingChange(3)
        vm.onRatingChange(0)
        vm.onRatingChange(6)
        vm.onRatingChange(-1)
        assertEquals(3, vm.uiState.value.rating)
    }

    @Test
    fun save_trimsNotes_blankBecomesNull() {
        val repo = FakeWatchRepository()
        val vm = newVm(repo)
        vm.onTitleChange("Dune")
        vm.onPlatformChange("Max")
        vm.onNotesChange("  Skip the recap.  ")
        vm.save()
        assertEquals("Skip the recap.", repo.rows.single().notes)

        val repo2 = FakeWatchRepository()
        val vm2 = newVm(repo2)
        vm2.onTitleChange("Dune")
        vm2.onPlatformChange("Max")
        vm2.onNotesChange("   \n ")
        vm2.save()
        assertNull(repo2.rows.single().notes)
    }

    @Test
    fun existingItem_loadsPlatformRatingNotesAndSavesThemBack() {
        val item = severance.copy(platform = "Apple TV+", rating = 4, notes = "Great")
        val repo = FakeWatchRepository(listOf(item))
        val vm = editVm(repo, item.id)
        val state = vm.uiState.value
        assertEquals("Apple TV+", state.platform)
        assertEquals(4, state.rating)
        assertEquals("Great", state.notes)

        vm.save()
        val saved = repo.rows.single()
        assertEquals("Apple TV+", saved.platform)
        assertEquals(4, saved.rating)
        assertEquals("Great", saved.notes)
    }

    @Test
    fun existingItem_ratingCanBeCleared() {
        val item = severance.copy(rating = 5)
        val repo = FakeWatchRepository(listOf(item))
        val vm = editVm(repo, item.id)
        vm.onRatingChange(5)
        vm.save()
        assertNull(repo.rows.single().rating)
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
