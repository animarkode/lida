package com.animarkode.lida.testing

import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [WatchRepository] mirroring LocalWatchRepository's rules. */
class FakeWatchRepository(initial: List<WatchItem> = emptyList()) : WatchRepository {
    private var now = 0L
    private val all = MutableStateFlow(initial)
    private val eventLog = MutableStateFlow<List<WatchEvent>>(emptyList())

    /** Every recorded event, in insertion order. */
    val events: List<WatchEvent> get() = eventLog.value

    /** Test hook: records an event at an explicit time. */
    fun addEvent(event: WatchEvent) = eventLog.update { it + event }

    /** Every stored row, deleted ones included. */
    val rows: List<WatchItem> get() = all.value

    override fun observeItems(): Flow<List<WatchItem>> =
        all.map { list -> list.filterNot { it.deleted }.sortedByDescending { it.updatedAt } }

    override fun observeItem(id: String): Flow<WatchItem?> =
        all.map { list -> list.firstOrNull { it.id == id && !it.deleted } }

    override suspend fun getItem(id: String): WatchItem? =
        all.value.firstOrNull { it.id == id && !it.deleted }

    override fun observeEventsSince(from: Long): Flow<List<WatchEvent>> =
        eventLog.map { list -> list.filter { it.at >= from }.sortedBy { it.at } }

    override suspend fun save(item: WatchItem) {
        val previous = getItem(item.id)
        val at = ++now
        put(item.copy(updatedAt = at))
        if (item.status == Status.FINISHED && previous?.status != Status.FINISHED) {
            addEvent(WatchEvent(itemId = item.id, at = at, type = EventType.FINISHED))
        }
    }

    override suspend fun incrementEpisode(id: String) {
        val item = getItem(id) ?: return
        val at = ++now
        put(item.copy(season = item.season ?: 1, episode = (item.episode ?: 0) + 1, timestamp = null, updatedAt = at))
        addEvent(WatchEvent(itemId = id, at = at, type = EventType.EPISODE_WATCHED))
    }

    override suspend fun delete(id: String) {
        val item = getItem(id) ?: return
        put(item.copy(deleted = true, updatedAt = ++now))
    }

    private fun put(item: WatchItem) = all.update { list -> list.filterNot { it.id == item.id } + item }
}
