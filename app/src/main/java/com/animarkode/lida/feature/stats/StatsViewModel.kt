package com.animarkode.lida.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.animarkode.lida.LidaApp
import com.animarkode.lida.data.WatchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.MONTH,
    val stats: Stats = Stats(),
    val isLoading: Boolean = true,
)

/**
 * Reads the whole event log (it stays small: one row per episode, chapter or finish) and recomputes on every
 * change and period switch, taking "now" from [clock] each time.
 */
class StatsViewModel(
    repository: WatchRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val period = MutableStateFlow(StatsPeriod.MONTH)

    val uiState: StateFlow<StatsUiState> =
        combine(period, repository.observeItems(), repository.observeEventsSince(0)) { selected, items, events ->
            StatsUiState(selected, computeStats(selected, items, events, clock(), zone), isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun onPeriodChange(value: StatsPeriod) {
        period.value = value
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { StatsViewModel((this[APPLICATION_KEY] as LidaApp).container.watchRepository) }
        }
    }
}
