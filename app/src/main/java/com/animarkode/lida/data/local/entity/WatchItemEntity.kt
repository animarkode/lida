package com.animarkode.lida.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status

/** The kind-independent columns of a watch item; its progress lives in the table of its [kind]. */
@Entity(tableName = "WatchItem")
data class WatchItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val tmdbId: Int?,
    val kind: Kind,
    val status: Status,
    val updatedAt: Long,
    val deleted: Boolean,
    val platform: String?,
    /** 1-5, null = unrated. */
    val rating: Int?,
    val notes: String?,
)
