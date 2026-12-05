package com.animarkode.lida.data

import androidx.room.withTransaction
import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.local.entity.WatchItemEntity
import com.animarkode.lida.data.local.progress.ProgressStore
import com.animarkode.lida.data.local.progress.progressStores
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.emptyProgress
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

    override suspend fun save(item: WatchItem) = db.withTransaction {
        val now = clock()
        val previous = items.getActive(item.id)
        items.upsert(item.copy(updatedAt = now).toEntity())
        stores.getValue(item.kind).upsert(item.id, item.progress)
        if (item.status == Status.FINISHED && previous?.status != Status.FINISHED) {
            events.insert(WatchEvent(itemId = item.id, at = now, type = EventType.FINISHED))
        }
    }

    override suspend fun advanceProgress(id: String) = db.withTransaction {
        val item = getItem(id) ?: return@withTransaction
        val advance = item.progress.advanced() ?: return@withTransaction
        val now = clock()
        stores.getValue(item.kind).upsert(id, advance.progress)
        items.upsert(item.copy(updatedAt = now).toEntity())
        events.insert(WatchEvent(itemId = id, at = now, type = advance.event))
    }

    override suspend fun delete(id: String) {
        val item = items.getActive(id) ?: return
        items.upsert(item.copy(deleted = true, updatedAt = clock()))
    }
}

private const val WATCH_ITEM_TABLE = "WatchItem"

private fun WatchItemEntity.toWatchItem(progress: Progress?) = WatchItem(
    id = id,
    title = title,
    tmdbId = tmdbId,
    status = status,
    progress = progress ?: kind.emptyProgress(),
    updatedAt = updatedAt,
    deleted = deleted,
    platform = platform,
    rating = rating,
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
    rating = rating,
    notes = notes,
)
