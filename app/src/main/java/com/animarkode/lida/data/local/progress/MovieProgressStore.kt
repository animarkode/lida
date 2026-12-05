package com.animarkode.lida.data.local.progress

import com.animarkode.lida.data.local.MovieProgressDao
import com.animarkode.lida.data.local.entity.MovieProgressEntity
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.Progress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MovieProgressStore(private val dao: MovieProgressDao) : ProgressStore {
    override val table = "MovieProgress"

    override fun observeAll(): Flow<Map<String, Progress>> =
        dao.observeAll().map { rows -> rows.associate { it.itemId to it.toProgress() } }

    override suspend fun getAll(): Map<String, Progress> = dao.getAll().associate { it.itemId to it.toProgress() }

    override suspend fun get(itemId: String): Progress? = dao.get(itemId)?.toProgress()

    override suspend fun upsert(itemId: String, progress: Progress) {
        require(progress is MovieProgress) { "MovieProgressStore cannot store $progress" }
        dao.upsert(MovieProgressEntity(itemId = itemId, timestamp = progress.timestamp))
    }
}

private fun MovieProgressEntity.toProgress() = MovieProgress(timestamp = timestamp)
