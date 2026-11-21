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
import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.Status
import com.animarkode.lida.data.model.WatchItem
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
                        season = item.season,
                        episode = item.episode,
                        timestampSeconds = item.timestamp?.let(::parseTimestamp),
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = false) }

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

    /** Typed value for one h/m/s box: non-digits are ignored, blank is 0, minutes and seconds cap at 59. */
    internal fun onTimeFieldChange(unit: TimecodeField, text: String) {
        if (!text.all(Char::isDigit)) return
        val value = text.takeLast(2).toIntOrNull() ?: 0
        _uiState.update {
            val p = splitTimestamp(it.timestampSeconds ?: 0)
            val next = when (unit) {
                TimecodeField.HOURS -> p.copy(hours = value)
                TimecodeField.MINUTES -> p.copy(minutes = minOf(value, 59))
                TimecodeField.SECONDS -> p.copy(seconds = minOf(value, 59))
            }
            it.copy(timestampSeconds = next.hours * 3600 + next.minutes * 60 + next.seconds)
        }
    }

    fun onTimeClear() = _uiState.update { it.copy(timestampSeconds = null) }

    fun save() {
        if (isSaving) return
        val state = _uiState.value
        val title = state.title.trim()
        if (title.isEmpty()) {
            _uiState.update { it.copy(titleError = true) }
            return
        }
        val isSeries = state.kind == Kind.SERIES
        val base = original ?: WatchItem(title = title, kind = state.kind, updatedAt = 0)
        val item = base.copy(
            title = title,
            kind = state.kind,
            status = state.status,
            season = if (isSeries) state.season else null,
            episode = if (isSeries) state.episode else null,
            timestamp = keepStoredFormat(base.timestamp, state.timestampSeconds),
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

/** Keeps the stored string while the time is unchanged (so "01:05" is not rewritten as "1:05"). */
private fun keepStoredFormat(stored: String?, seconds: Int?): String? =
    if (stored != null && seconds != null && parseTimestamp(stored) == seconds) stored
    else seconds?.let(::formatTimestamp)
