package com.animarkode.lida.data

import androidx.room.withTransaction
import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import kotlinx.coroutines.flow.Flow

class LocalWatchRepository(
    private val db: AppDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : WatchRepository {
    private val items = db.watchItemDao()
    private val events = db.watchEventDao()

    override fun observeItems(): Flow<List<WatchItem>> = items.observeActive()

    override fun observeItem(id: String): Flow<WatchItem?> = items.observeActive(id)

    override suspend fun getItem(id: String): WatchItem? = items.getActive(id)

    override fun observeEventsSince(from: Long): Flow<List<WatchEvent>> = events.observeSince(from)

    override suspend fun save(item: WatchItem) = db.withTransaction {
        val now = clock()
        val previous = items.getActive(item.id)
        items.upsert(item.copy(updatedAt = now))
        if (item.status == Status.FINISHED && previous?.status != Status.FINISHED) {
            events.insert(WatchEvent(itemId = item.id, at = now, type = EventType.FINISHED))
        }
    }

    override suspend fun incrementEpisode(id: String) = db.withTransaction {
        val item = items.getActive(id) ?: return@withTransaction
        val now = clock()
        items.upsert(
            item.copy(
                season = item.season ?: 1,
                episode = (item.episode ?: 0) + 1,
                timestamp = null, // the position belonged to the previous episode
                updatedAt = now,
            ),
        )
        events.insert(WatchEvent(itemId = id, at = now, type = EventType.EPISODE_WATCHED))
    }

    override suspend fun delete(id: String) {
        val item = items.getActive(id) ?: return
        items.upsert(item.copy(deleted = true, updatedAt = clock()))
    }
}
