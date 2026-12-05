package com.animarkode.lida.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.animarkode.lida.data.local.entity.MovieProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieProgressDao {
    @Upsert
    suspend fun upsert(progress: MovieProgressEntity)

    @Query("SELECT * FROM MovieProgress WHERE itemId = :itemId")
    suspend fun get(itemId: String): MovieProgressEntity?

    @Query("SELECT * FROM MovieProgress")
    suspend fun getAll(): List<MovieProgressEntity>

    @Query("SELECT * FROM MovieProgress")
    fun observeAll(): Flow<List<MovieProgressEntity>>
}
