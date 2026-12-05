package com.animarkode.lida.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.animarkode.lida.LidaApp
import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class HomeViewModel(
    private val repository: WatchRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    /**
     * The month start is recomputed from [clock] every time the items flow emits, so an app that stays
     * open across a month boundary rolls over on the next change. Without any change the stats stay
     * stale until then (accepted: Home has no timer).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = repository.observeItems()
        .flatMapLatest { items ->
            val monthStart = monthStartMillis()
            repository.observeEventsSince(monthStart).map { events -> build(items, events) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onAdvance(id: String) {
        viewModelScope.launch { repository.advanceProgress(id) }
    }

    private fun monthStartMillis(): Long =
        Instant.ofEpochMilli(clock()).atZone(zone).toLocalDate().withDayOfMonth(1)
            .atStartOfDay(zone).toInstant().toEpochMilli()

    private fun build(items: List<WatchItem>, events: List<WatchEvent>): HomeUiState {
        val watching = items.filter { it.status == Status.WATCHING }.sortedByDescending { it.updatedAt }
        val byId = items.associateBy { it.id } // active items only: events of deleted items drop out
        val live = events.filter { it.itemId in byId }
        // A title finished, reopened and finished again in the same month still counts once.
        val finished = live.filter { it.type == EventType.FINISHED }.distinctBy { it.itemId }
        return HomeUiState(
            tabs = Kind.entries.associateWith { kind -> homeTab(watching.filter { it.kind == kind }) },
            initialKind = watching.firstOrNull()?.kind ?: Kind.MOVIE,
            stats = MonthStats(
                episodes = live.count { it.type == EventType.EPISODE_WATCHED },
                chapters = live.count { it.type == EventType.CHAPTER_READ },
                finished = finished.size,
                movies = finished.count { byId.getValue(it.itemId).kind == Kind.MOVIE },
            ),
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
