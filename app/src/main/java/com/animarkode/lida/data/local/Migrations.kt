package com.animarkode.lida.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Moves each item's progress out of `WatchItem` into the table of its kind, then drops the progress
 * columns from `WatchItem`. Every row is kept, deleted ones included. CREATE statements are copied from
 * the exported schema `3.json`.
 */
val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        createProgressTables(db)
        copyProgress(db)
        dropProgressColumnsFromWatchItem(db)
    }
}

private fun createProgressTables(db: SupportSQLiteDatabase) {
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS `MovieProgress` (`itemId` TEXT NOT NULL, `timestamp` TEXT, PRIMARY KEY(`itemId`), " +
            "FOREIGN KEY(`itemId`) REFERENCES `WatchItem`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
    )
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS `SeriesProgress` (`itemId` TEXT NOT NULL, `season` INTEGER, `episode` INTEGER, " +
            "`timestamp` TEXT, PRIMARY KEY(`itemId`), " +
            "FOREIGN KEY(`itemId`) REFERENCES `WatchItem`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
    )
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS `MangaProgress` (`itemId` TEXT NOT NULL, `volume` INTEGER, `chapter` INTEGER, " +
            "`page` INTEGER, PRIMARY KEY(`itemId`), " +
            "FOREIGN KEY(`itemId`) REFERENCES `WatchItem`(`id`) ON UPDATE NO ACTION ON DELETE NO ACTION )",
    )
}

private fun copyProgress(db: SupportSQLiteDatabase) {
    db.execSQL(
        "INSERT INTO SeriesProgress (itemId, season, episode, timestamp) " +
            "SELECT id, season, episode, timestamp FROM WatchItem WHERE kind = 'SERIES'",
    )
    db.execSQL("INSERT INTO MovieProgress (itemId, timestamp) SELECT id, timestamp FROM WatchItem WHERE kind = 'MOVIE'")
}

/** SQLite cannot drop columns portably on API 29, so the table is rebuilt. */
private fun dropProgressColumnsFromWatchItem(db: SupportSQLiteDatabase) {
    db.execSQL(
        "CREATE TABLE IF NOT EXISTS `WatchItem_new` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `tmdbId` INTEGER, " +
            "`kind` TEXT NOT NULL, `status` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, " +
            "`platform` TEXT, `rating` INTEGER, `notes` TEXT, PRIMARY KEY(`id`))",
    )
    val columns = "id, title, tmdbId, kind, status, updatedAt, deleted, platform, rating, notes"
    db.execSQL("INSERT INTO WatchItem_new ($columns) SELECT $columns FROM WatchItem")
    db.execSQL("DROP TABLE WatchItem")
    db.execSQL("ALTER TABLE WatchItem_new RENAME TO WatchItem")
}
