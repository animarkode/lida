package com.animarkode.lida.data.local.progress

import com.animarkode.lida.data.local.SeriesProgressDao
import com.animarkode.lida.data.local.entity.SeriesProgressEntity
import com.animarkode.lida.data.model.progress.Progress
import com.animarkode.lida.data.model.progress.SeriesProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SeriesProgressStore(private val dao: SeriesProgressDao) : ProgressStore {
    override val table = "SeriesProgress"

    override fun observeAll(): Flow<Map<String, Progress>> =
        dao.observeAll().map { rows -> rows.associate { it.itemId to it.toProgress() } }

    override suspend fun getAll(): Map<String, Progress> = dao.getAll().associate { it.itemId to it.toProgress() }

    override suspend fun get(itemId: String): Progress? = dao.get(itemId)?.toProgress()

    override suspend fun upsert(itemId: String, progress: Progress) {
        require(progress is SeriesProgress) { "SeriesProgressStore cannot store $progress" }
        dao.upsert(
            SeriesProgressEntity(
                itemId = itemId,
                season = progress.season,
                episode = progress.episode,
                timestamp = progress.timestamp,
            ),
        )
    }
}

private fun SeriesProgressEntity.toProgress() = SeriesProgress(season = season, episode = episode, timestamp = timestamp)
