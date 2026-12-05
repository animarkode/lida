package com.animarkode.lida.data.local.progress

import com.animarkode.lida.data.model.progress.Progress
import kotlinx.coroutines.flow.Flow

/** Reads and writes the progress of one kind, keyed by item id. */
interface ProgressStore {
    /** The Room table holding this kind's rows; observers watch it for changes. */
    val table: String

    /** Every stored progress row of this kind, deleted items included. */
    fun observeAll(): Flow<Map<String, Progress>>

    /** Every stored progress row of this kind, read once; deleted items included. */
    suspend fun getAll(): Map<String, Progress>

    suspend fun get(itemId: String): Progress?

    /** Inserts or replaces the progress of [itemId]; throws if [progress] belongs to another kind. */
    suspend fun upsert(itemId: String, progress: Progress)
}
