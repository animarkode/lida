package com.animarkode.lida.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.animarkode.lida.LidaApp
import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.model.SaveReceipt
import kotlinx.coroutines.launch

/** Undoes a save or delete from the app-wide snackbar, after the sheet that made it has closed. */
class UndoViewModel(private val repository: WatchRepository) : ViewModel() {
    fun undo(receipt: SaveReceipt) {
        viewModelScope.launch { repository.undo(receipt) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { UndoViewModel((this[APPLICATION_KEY] as LidaApp).container.watchRepository) }
        }
    }
}
