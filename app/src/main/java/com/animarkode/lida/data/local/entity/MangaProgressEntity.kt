package com.animarkode.lida.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** No cascade: items are soft-deleted, so their progress row stays. */
@Entity(
    tableName = "MangaProgress",
    foreignKeys = [ForeignKey(entity = WatchItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"])],
)
data class MangaProgressEntity(
    @PrimaryKey val itemId: String,
    val volume: Int?,
    val chapter: Int?,
    val page: Int?,
)
