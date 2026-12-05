package com.animarkode.lida.data

import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import kotlinx.coroutines.flow.Flow

interface WatchRepository {
    /** Active (not deleted) items, most recently updated first. */
    fun observeItems(): Flow<List<WatchItem>>

    /** The active item with [id]; emits null while it is missing or deleted. */
    fun observeItem(id: String): Flow<WatchItem?>

    suspend fun getItem(id: String): WatchItem?

    /** Events with `at >= from` (epoch millis), oldest first. */
    fun observeEventsSince(from: Long): Flow<List<WatchEvent>>

    /**
     * Inserts or replaces [item], stamping `updatedAt` with the current time. Saving a FINISHED item
     * whose stored row is missing or not yet FINISHED also records a FINISHED event.
     */
    suspend fun save(item: WatchItem)

    /**
     * Moves the item one unit forward (episode, chapter) and records the matching event; no-op for a missing
     * or deleted item and for a kind without such a step.
     */
    suspend fun advanceProgress(id: String)

    /** Soft delete: marks the item as deleted. */
    suspend fun delete(id: String)
}
