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
import com.animarkode.lida.data.model.progress.emptyProgress
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.TimedDraft
import com.animarkode.lida.feature.edit.progress.toDraft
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
                        status = item.status,
                        draft = item.progress.toDraft(),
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

    /** Switches to an empty draft of [value]; the timecode survives a switch between timed kinds. */
    fun onKindChange(value: Kind) = _uiState.update { state ->
        val current = state.draft
        if (current.kind == value) return@update state
        val next = value.emptyProgress().toDraft()
        val carried = if (next is TimedDraft && current is TimedDraft) next.withTime(current.timestampSeconds) else next
        state.copy(draft = carried)
    }

    fun onDraftChange(draft: ProgressDraft) = _uiState.update { it.copy(draft = draft) }

    fun onStatusChange(value: Status) = _uiState.update { it.copy(status = value) }

    /** Adds [deltaSeconds] to the timecode (unset counts as 0), clamped to the valid range. */
    fun onTimeShift(deltaSeconds: Int) = updateTime { seconds ->
        ((seconds ?: 0).toLong() + deltaSeconds).coerceIn(0L, MAX_TIMESTAMP_SECONDS.toLong()).toInt()
    }

    /** Typed value for one h/m/s box; see [applyTimeField]. */
    internal fun onTimeFieldChange(field: TimecodeField, text: String) = updateTime { applyTimeField(it, field, text) }

    fun onTimeClear() = updateTime { null }

    /** Changes the timecode of a timed draft; drafts without one are left alone. */
    private fun updateTime(change: (Int?) -> Int?) = _uiState.update { state ->
        val draft = state.draft as? TimedDraft ?: return@update state
        state.copy(draft = draft.withTime(change(draft.timestampSeconds)))
    }

    fun save() {
        if (isSaving) return
        val state = _uiState.value
        val title = state.title.trim()
        val platform = state.platform.trim()
        if (title.isEmpty() || platform.isEmpty()) {
            _uiState.update { it.copy(titleError = title.isEmpty(), platformError = platform.isEmpty()) }
            return
        }
        val progress = state.draft.toProgress(stored = original?.progress)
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
