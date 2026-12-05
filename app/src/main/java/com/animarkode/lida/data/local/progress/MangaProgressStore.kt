package com.animarkode.lida.data.local.progress

import com.animarkode.lida.data.local.MangaProgressDao
import com.animarkode.lida.data.local.entity.MangaProgressEntity
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.Progress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MangaProgressStore(private val dao: MangaProgressDao) : ProgressStore {
    override val table = "MangaProgress"

    override fun observeAll(): Flow<Map<String, Progress>> =
        dao.observeAll().map { rows -> rows.associate { it.itemId to it.toProgress() } }

    override suspend fun getAll(): Map<String, Progress> = dao.getAll().associate { it.itemId to it.toProgress() }

    override suspend fun get(itemId: String): Progress? = dao.get(itemId)?.toProgress()

    override suspend fun upsert(itemId: String, progress: Progress) {
        require(progress is MangaProgress) { "MangaProgressStore cannot store $progress" }
        dao.upsert(
            MangaProgressEntity(itemId = itemId, volume = progress.volume, chapter = progress.chapter, page = progress.page),
        )
    }
}

private fun MangaProgressEntity.toProgress() = MangaProgress(volume = volume, chapter = chapter, page = page)
