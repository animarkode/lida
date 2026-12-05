package com.animarkode.lida.data

import com.animarkode.lida.data.model.SaveReceipt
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
     * Inserts or replaces [item], stamping `updatedAt` with the current time. Moving an existing item's progress
     * forward records one event per episode or chapter gained; saving a FINISHED item whose stored row is missing
     * or not yet FINISHED also records a FINISHED event.
     */
    suspend fun save(item: WatchItem): SaveReceipt

    /** Reverts the save behind [receipt]: restores the previous item (a new one is soft-deleted) and drops its events. */
    suspend fun undo(receipt: SaveReceipt)

    /** Soft delete: marks the item as deleted. Null when it is missing or already deleted. */
    suspend fun delete(id: String): SaveReceipt?
}
