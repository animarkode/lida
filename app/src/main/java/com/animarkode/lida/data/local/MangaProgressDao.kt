package com.animarkode.lida.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.animarkode.lida.data.local.entity.MangaProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MangaProgressDao {
    @Upsert
    suspend fun upsert(progress: MangaProgressEntity)

    @Query("SELECT * FROM MangaProgress WHERE itemId = :itemId")
    suspend fun get(itemId: String): MangaProgressEntity?

    @Query("SELECT * FROM MangaProgress")
    suspend fun getAll(): List<MangaProgressEntity>

    @Query("SELECT * FROM MangaProgress")
    fun observeAll(): Flow<List<MangaProgressEntity>>
}
