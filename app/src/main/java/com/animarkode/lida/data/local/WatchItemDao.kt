package com.animarkode.lida.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.animarkode.lida.data.local.entity.WatchItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchItemDao {
    @Query("SELECT * FROM WatchItem WHERE deleted = 0 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<WatchItemEntity>>

    @Query("SELECT * FROM WatchItem WHERE deleted = 0 ORDER BY updatedAt DESC")
    suspend fun getAllActive(): List<WatchItemEntity>

    @Query("SELECT * FROM WatchItem WHERE id = :id AND deleted = 0")
    suspend fun getActive(id: String): WatchItemEntity?

    @Query("SELECT * FROM WatchItem WHERE id = :id AND deleted = 0")
    fun observeActive(id: String): Flow<WatchItemEntity?>

    @Upsert
    suspend fun upsert(item: WatchItemEntity)
}
