package com.animarkode.lida.feature.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.animarkode.lida.LidaApp
import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EditViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: WatchRepository,
) : ViewModel() {
    private val itemId: String? = savedStateHandle.get<String>("id")
    private var original: WatchItem? = null
    private var isSaving = false

    private val _uiState = MutableStateFlow(EditUiState(isNew = itemId == null))
    val uiState: StateFlow<EditUiState> = _uiState.asStateFlow()

    init {
        if (itemId != null) {
            viewModelScope.launch {
                val item = repository.getItem(itemId) ?: return@launch
                original = item
                _uiState.update {
                    it.copy(
                        title = item.title,
                        kind = item.kind,
                        status = item.status,
                        season = (item.progress as? SeriesProgress)?.season,
                        episode = (item.progress as? SeriesProgress)?.episode,
                        timestampSeconds = item.storedTimestamp()?.let(::parseTimestamp),
                        platform = item.platform.orEmpty(),
                        rating = item.rating,
                        notes = item.notes.orEmpty(),
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = false) }

    fun onPlatformChange(value: String) = _uiState.update { it.copy(platform = value, platformError = false) }

    /** Tapping the current rating clears it; values outside 1..5 are ignored. */
    fun onRatingChange(value: Int) {
        if (value !in 1..5) return
        _uiState.update { it.copy(rating = if (it.rating == value) null else value) }
    }

    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value) }

    fun onKindChange(value: Kind) = _uiState.update { it.copy(kind = value) }

    fun onStatusChange(value: Status) = _uiState.update { it.copy(status = value) }

    fun onSeasonIncrement() = _uiState.update { it.copy(season = (it.season ?: 0) + 1) }

    fun onSeasonDecrement() = _uiState.update { s -> s.season?.let { s.copy(season = maxOf(1, it - 1)) } ?: s }

    fun onEpisodeIncrement() = _uiState.update { it.copy(episode = (it.episode ?: 0) + 1) }

    fun onEpisodeDecrement() = _uiState.update { s -> s.episode?.let { s.copy(episode = maxOf(1, it - 1)) } ?: s }

    /** Adds [deltaSeconds] to the timecode (unset counts as 0), clamped to the valid range. */
    fun onTimeShift(deltaSeconds: Int) = _uiState.update {
        val total = ((it.timestampSeconds ?: 0).toLong() + deltaSeconds).coerceIn(0L, MAX_TIMESTAMP_SECONDS.toLong())
        it.copy(timestampSeconds = total.toInt())
    }

    /** Typed value for one h/m/s box; see [applyTimeField]. */
    internal fun onTimeFieldChange(field: TimecodeField, text: String) = _uiState.update {
        it.copy(timestampSeconds = applyTimeField(it.timestampSeconds, field, text))
    }

    fun onTimeClear() = _uiState.update { it.copy(timestampSeconds = null) }

    fun save() {
        if (isSaving) return
        val state = _uiState.value
        val title = state.title.trim()
        val platform = state.platform.trim()
        if (title.isEmpty() || platform.isEmpty()) {
            _uiState.update { it.copy(titleError = title.isEmpty(), platformError = platform.isEmpty()) }
            return
        }
        val timestamp = keepStoredFormat(original?.storedTimestamp(), state.timestampSeconds)
        val progress = when (state.kind) {
            Kind.SERIES -> SeriesProgress(season = state.season, episode = state.episode, timestamp = timestamp)
            Kind.MOVIE -> MovieProgress(timestamp = timestamp)
            Kind.MANGA -> MangaProgress()
        }
        val base = original ?: WatchItem(title = title, progress = progress, updatedAt = 0)
        val item = base.copy(
            title = title,
            status = state.status,
            progress = progress,
            platform = platform,
            rating = state.rating,
            notes = state.notes.trim().ifEmpty { null },
        )
        isSaving = true
        viewModelScope.launch {
            repository.save(item)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun delete() {
        val id = itemId ?: return
        viewModelScope.launch {
            repository.delete(id)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                EditViewModel(
                    createSavedStateHandle(),
                    (this[APPLICATION_KEY] as LidaApp).container.watchRepository,
                )
            }
        }
    }
}

/** Transitional until Task 4: the timecode of a series or movie, null for other kinds. */
private fun WatchItem.storedTimestamp(): String? = when (val p = progress) {
    is SeriesProgress -> p.timestamp
    is MovieProgress -> p.timestamp
    is MangaProgress -> null
}

/** Keeps the stored string while the time is unchanged (so "01:05" is not rewritten as "1:05"). */
private fun keepStoredFormat(stored: String?, seconds: Int?): String? =
    if (stored != null && seconds != null && parseTimestamp(stored) == seconds) stored
    else seconds?.let(::formatTimestamp)
