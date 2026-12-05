package com.animarkode.lida.testing

import com.animarkode.lida.data.WatchRepository
import com.animarkode.lida.data.eventsFor
import com.animarkode.lida.data.model.SaveReceipt
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory [WatchRepository] mirroring LocalWatchRepository's rules. Without a [clock], every write is stamped
 * with the next tick (1, 2, 3...), so the latest write is always the newest.
 */
class FakeWatchRepository(initial: List<WatchItem> = emptyList(), clock: (() -> Long)? = null) : WatchRepository {
    private var ticks = 0L
    private val tick: () -> Long = clock ?: { ++ticks }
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

    override suspend fun save(item: WatchItem): SaveReceipt {
        val previous = getItem(item.id)
        val at = tick()
        put(item.copy(updatedAt = at))
        val written = eventsFor(item, previous, at)
        eventLog.update { it + written }
        return SaveReceipt(itemId = item.id, previous = previous, eventIds = written.map { it.id })
    }

    override suspend fun undo(receipt: SaveReceipt) {
        eventLog.update { list -> list.filterNot { it.id in receipt.eventIds } }
        val previous = receipt.previous
        if (previous == null) delete(receipt.itemId) else put(previous)
    }

    override suspend fun delete(id: String): SaveReceipt? {
        val item = getItem(id) ?: return null
        put(item.copy(deleted = true, updatedAt = tick()))
        return SaveReceipt(itemId = id, previous = item, eventIds = emptyList())
    }

    private fun put(item: WatchItem) = all.update { list -> list.filterNot { it.id == item.id } + item }
}
