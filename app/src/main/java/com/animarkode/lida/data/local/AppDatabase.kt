package com.animarkode.lida.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.animarkode.lida.data.local.entity.MangaProgressEntity
import com.animarkode.lida.data.local.entity.MovieProgressEntity
import com.animarkode.lida.data.local.entity.SeriesProgressEntity
import com.animarkode.lida.data.local.entity.WatchItemEntity
import com.animarkode.lida.data.model.WatchEvent

@Database(
    entities = [
        WatchItemEntity::class,
        MovieProgressEntity::class,
        SeriesProgressEntity::class,
        MangaProgressEntity::class,
        WatchEvent::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchItemDao(): WatchItemDao
    abstract fun watchEventDao(): WatchEventDao
    abstract fun movieProgressDao(): MovieProgressDao
    abstract fun seriesProgressDao(): SeriesProgressDao
    abstract fun mangaProgressDao(): MangaProgressDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "lida.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
