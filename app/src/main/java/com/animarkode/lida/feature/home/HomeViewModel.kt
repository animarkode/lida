package com.animarkode.lida.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.animarkode.lida.LidaApp
import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(repository: WatchRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = repository.observeItems()
        .map(::build)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun build(items: List<WatchItem>): HomeUiState {
        val watching = items.filter { it.status == Status.WATCHING }.sortedByDescending { it.updatedAt }
        return HomeUiState(
            tabs = Kind.entries.associateWith { kind -> homeTab(watching.filter { it.kind == kind }) },
            initialKind = watching.firstOrNull()?.kind ?: Kind.MOVIE,
            isLoading = false,
        )
    }

    /** [watching] must already be sorted newest first. */
    private fun homeTab(watching: List<WatchItem>) = HomeTab(hero = watching.firstOrNull(), upNext = watching.drop(1))

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HomeViewModel((this[APPLICATION_KEY] as LidaApp).container.watchRepository)
            }
        }
    }
}
