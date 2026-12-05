package com.animarkode.lida.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.animarkode.lida.data.model.WatchEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchEventDao {
    @Insert
    suspend fun insert(event: WatchEvent)

    @Insert
    suspend fun insertAll(events: List<WatchEvent>)

    /** Only for undoing a save moments after it wrote these events. */
    @Query("DELETE FROM WatchEvent WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT * FROM WatchEvent WHERE itemId = :itemId ORDER BY at")
    suspend fun getForItem(itemId: String): List<WatchEvent>

    @Query("SELECT * FROM WatchEvent WHERE at >= :from ORDER BY at")
    fun observeSince(from: Long): Flow<List<WatchEvent>>
}
