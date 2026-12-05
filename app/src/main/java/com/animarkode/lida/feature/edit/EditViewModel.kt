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
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.TimedDraft
import com.animarkode.lida.feature.edit.progress.startDraft
import com.animarkode.lida.feature.edit.progress.toDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State of the add/edit sheet. Arguments: `id` (edit that item) or `kind` (add one of that kind; Series when
 * missing or unknown). Adding takes a title, platform and notes; editing changes only progress and status.
 */
class EditViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: WatchRepository,
) : ViewModel() {
    private val itemId: String? = savedStateHandle.get<String>("id")
    private var original: WatchItem? = null
    private var isBusy = false

    private val newKind: Kind =
        savedStateHandle.get<String>("kind")?.let { name -> Kind.entries.firstOrNull { it.name == name } } ?: Kind.SERIES

    private val _uiState = MutableStateFlow(
        EditUiState(isNew = itemId == null, isLoaded = itemId == null, draft = newKind.startDraft()),
    )
    val uiState: StateFlow<EditUiState> = _uiState.asStateFlow()

    init {
        if (itemId != null) {
            viewModelScope.launch {
                val item = repository.getItem(itemId) ?: return@launch
                original = item
                val draft = item.progress.toDraft()
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        title = item.title,
                        status = item.status,
                        draft = draft,
                        timeDigits = draft.timeDigits(),
                        platform = item.platform.orEmpty(),
                        notes = item.notes.orEmpty(),
                        originalDraft = draft,
                        originalStatus = item.status,
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value) }

    fun onPlatformChange(value: String) = _uiState.update { it.copy(platform = value) }

    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value) }

    fun onStatusChange(value: Status) = _uiState.update { it.copy(status = value) }

    /** A stepper or clear changed the draft; its timecode field follows the draft. */
    fun onDraftChange(draft: ProgressDraft) = _uiState.update { it.copy(draft = draft, timeDigits = draft.timeDigits()) }

    /** Typed timecode text; see [cleanTimeDigits]. Ignored for drafts without a timecode or when too long. */
    fun onTimeDigits(text: String) = _uiState.update { state ->
        val draft = state.draft as? TimedDraft ?: return@update state
        val digits = cleanTimeDigits(text) ?: return@update state
        state.copy(draft = draft.withTime(digitsToSeconds(digits)), timeDigits = digits)
    }

    /** Puts back the stored progress and status of an existing item. */
    fun onReset() = _uiState.update { state ->
        val draft = state.originalDraft ?: return@update state
        state.copy(draft = draft, timeDigits = draft.timeDigits(), status = state.originalStatus ?: state.status)
    }

    fun save() {
        val state = _uiState.value
        if (isBusy || !state.canSave) return
        isBusy = true
        val stored = original
        val progress = state.draft.toProgress(stored = stored?.progress)
        viewModelScope.launch {
            val result = if (stored == null) {
                val title = state.title.trim()
                val item = WatchItem(
                    title = title,
                    status = state.status,
                    progress = progress,
                    updatedAt = 0,
                    platform = state.platform.trim().ifEmpty { null },
                    notes = state.notes.trim().ifEmpty { null },
                )
                EditResult.Added(title, repository.save(item))
            } else {
                EditResult.Updated(stored.title, repository.save(stored.copy(status = state.status, progress = progress)))
            }
            _uiState.update { it.copy(result = result) }
        }
    }

    fun delete() {
        val item = original ?: return
        if (isBusy) return
        isBusy = true
        viewModelScope.launch {
            val receipt = repository.delete(item.id) ?: return@launch
            _uiState.update { it.copy(result = EditResult.Deleted(item.title, receipt)) }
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

private fun ProgressDraft.timeDigits(): String = secondsToDigits((this as? TimedDraft)?.timestampSeconds)
