package com.animarkode.lida.data

import androidx.room.withTransaction
import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.local.entity.WatchItemEntity
import com.animarkode.lida.data.local.progress.ProgressStore
import com.animarkode.lida.data.local.progress.progressStores
import com.animarkode.lida.data.model.SaveReceipt
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.emptyProgress
import com.animarkode.lida.data.model.progress.gainedSince
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

class LocalWatchRepository(
    private val db: AppDatabase,
    private val stores: Map<Kind, ProgressStore> = db.progressStores(),
    private val clock: () -> Long = System::currentTimeMillis,
) : WatchRepository {
    init {
        require(stores.keys == Kind.entries.toSet()) { "Every kind needs a progress store; got ${stores.keys}" }
    }

    private val items = db.watchItemDao()
    private val events = db.watchEventDao()

    /** Items and every progress table: a write to any of them re-reads the snapshot. */
    private val observedTables = arrayOf(WATCH_ITEM_TABLE) + stores.values.map { it.table }

    override fun observeItems(): Flow<List<WatchItem>> = observeSnapshot {
        val progress = stores.mapValues { (_, store) -> store.getAll() }
        items.getAllActive().map { it.toWatchItem(progress[it.kind]?.get(it.id)) }
    }

    override fun observeItem(id: String): Flow<WatchItem?> = observeSnapshot { getItem(id) }

    override suspend fun getItem(id: String): WatchItem? {
        val entity = items.getActive(id) ?: return null
        return entity.toWatchItem(stores.getValue(entity.kind).get(id))
    }

    /**
     * Re-runs [read] in one transaction whenever an observed table changes, so an item and its
     * progress always come from the same database state (two combined flows could pair a new
     * item with stale progress).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observeSnapshot(read: suspend () -> T): Flow<T> =
        db.invalidationTracker.createFlow(*observedTables).mapLatest { db.withTransaction { read() } }

    override fun observeEventsSince(from: Long): Flow<List<WatchEvent>> = events.observeSince(from)

    override suspend fun save(item: WatchItem): SaveReceipt = db.withTransaction {
        val now = clock()
        val stored = items.getActive(item.id)
        val previous = stored?.let { getItem(it.id) }
        items.upsert(item.copy(updatedAt = now).toEntity())
        stores.getValue(item.kind).upsert(item.id, item.progress)
        val written = eventsFor(item, previous, now)
        events.insertAll(written)
        SaveReceipt(itemId = item.id, previous = previous, eventIds = written.map { it.id })
    }

    override suspend fun undo(receipt: SaveReceipt) {
        db.withTransaction {
            events.deleteByIds(receipt.eventIds)
            val previous = receipt.previous
            if (previous == null) {
                delete(receipt.itemId)
            } else {
                items.upsert(previous.toEntity())
                stores.getValue(previous.kind).upsert(previous.id, previous.progress)
            }
        }
    }

    override suspend fun delete(id: String): SaveReceipt? = db.withTransaction {
        val previous = getItem(id) ?: return@withTransaction null
        items.upsert(previous.copy(deleted = true, updatedAt = clock()).toEntity())
        SaveReceipt(itemId = id, previous = previous, eventIds = emptyList())
    }
}

private const val WATCH_ITEM_TABLE = "WatchItem"

/** Shared with the test fake: the events one save of [item] over [previous] records at [now]. */
internal fun eventsFor(item: WatchItem, previous: WatchItem?, now: Long): List<WatchEvent> {
    val gained = previous?.let { item.progress.gainedSince(it.progress) }
    val types = buildList {
        if (gained != null) repeat(gained.count) { add(gained.type) }
        if (item.status == Status.FINISHED && previous?.status != Status.FINISHED) add(EventType.FINISHED)
    }
    return types.map { WatchEvent(itemId = item.id, at = now, type = it) }
}

private fun WatchItemEntity.toWatchItem(progress: Progress?) = WatchItem(
    id = id,
    title = title,
    tmdbId = tmdbId,
    status = status,
    progress = progress ?: kind.emptyProgress(),
    updatedAt = updatedAt,
    deleted = deleted,
    platform = platform,
    notes = notes,
)

private fun WatchItem.toEntity() = WatchItemEntity(
    id = id,
    title = title,
    tmdbId = tmdbId,
    kind = kind,
    status = status,
    updatedAt = updatedAt,
    deleted = deleted,
    platform = platform,
    notes = notes,
)
