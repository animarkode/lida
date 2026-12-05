package com.animarkode.lida.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** No cascade: items are soft-deleted, so their progress row stays. */
@Entity(
    tableName = "MovieProgress",
    foreignKeys = [ForeignKey(entity = WatchItemEntity::class, parentColumns = ["id"], childColumns = ["itemId"])],
)
data class MovieProgressEntity(
    @PrimaryKey val itemId: String,
    val timestamp: String?,
)
