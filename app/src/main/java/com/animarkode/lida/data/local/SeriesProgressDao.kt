package com.animarkode.lida.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.animarkode.lida.data.local.entity.SeriesProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SeriesProgressDao {
    @Upsert
    suspend fun upsert(progress: SeriesProgressEntity)

    @Query("SELECT * FROM SeriesProgress WHERE itemId = :itemId")
    suspend fun get(itemId: String): SeriesProgressEntity?

    @Query("SELECT * FROM SeriesProgress")
    suspend fun getAll(): List<SeriesProgressEntity>

    @Query("SELECT * FROM SeriesProgress")
    fun observeAll(): Flow<List<SeriesProgressEntity>>
}
