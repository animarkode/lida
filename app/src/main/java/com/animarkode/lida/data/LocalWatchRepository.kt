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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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

    /** Progress of every stored row, keyed by kind and then item id. */
    private val allProgress: Flow<Map<Kind, Map<String, Progress>>> =
        combine(stores.values.map { it.observeAll() }) { perStore -> stores.keys.zip(perStore).toMap() }

    override fun observeItems(): Flow<List<WatchItem>> =
        combine(items.observeActive(), allProgress) { entities, progress ->
            entities.map { it.toWatchItem(progress[it.kind]?.get(it.id)) }
        }

    override fun observeItem(id: String): Flow<WatchItem?> =
        combine(items.observeActive(id), allProgress) { entity, progress ->
            entity?.toWatchItem(progress[entity.kind]?.get(entity.id))
        }

    override suspend fun getItem(id: String): WatchItem? {
        val entity = items.getActive(id) ?: return null
        return entity.toWatchItem(stores.getValue(entity.kind).get(id))
    }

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
