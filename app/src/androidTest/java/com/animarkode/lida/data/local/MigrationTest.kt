package com.animarkode.lida.data.local

import android.database.Cursor
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.animarkode.lida.data.LocalWatchRepository
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.SeriesProgress
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    private fun createV1WithData() {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO WatchItem (id, title, tmdbId, kind, status, season, episode, timestamp, updatedAt, deleted) " +
                    "VALUES ('item-1', 'Severance', 95396, 'SERIES', 'WATCHING', 3, 7, '24:10', 1234, 0)",
            )
            execSQL("INSERT INTO WatchEvent (id, itemId, at, type) VALUES ('event-1', 'item-1', 99, 'EPISODE_WATCHED')")
            close()
        }
    }

    private fun createV2WithData() {
        helper.createDatabase(dbName, 2).apply {
            val columns = "id, title, tmdbId, kind, status, season, episode, timestamp, updatedAt, deleted, platform, rating, notes"
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('s1', 'Severance', 95396, 'SERIES', 'WATCHING', 3, 7, '24:10', 10, 0, 'Apple TV', 5, 'great')")
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('s2', 'Shogun', NULL, 'SERIES', 'PLANNED', NULL, NULL, NULL, 20, 0, NULL, NULL, NULL)")
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('s3', 'Lost', 4607, 'SERIES', 'FINISHED', 1, 2, NULL, 30, 1, 'Netflix', 2, 'meh')")
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('m1', 'Dune', 693134, 'MOVIE', 'WATCHING', NULL, NULL, '1:02:03', 40, 0, 'Max', NULL, NULL)")
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('m2', 'Heat', NULL, 'MOVIE', 'FINISHED', NULL, NULL, NULL, 50, 0, NULL, 4, NULL)")
            execSQL("INSERT INTO WatchEvent (id, itemId, at, type) VALUES ('event-1', 's1', 99, 'EPISODE_WATCHED')")
            close()
        }
    }

    /** Every row of [sql] as a list of column values (strings, longs or nulls). */
    private fun SupportSQLiteDatabase.rows(sql: String): List<List<Any?>> = query(sql).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(
                    (0 until cursor.columnCount).map { i ->
                        when {
                            cursor.isNull(i) -> null
                            cursor.getType(i) == Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                            else -> cursor.getString(i)
                        }
                    },
                )
            }
        }
    }

    @Test
    fun migrate1To2_keepsOldValuesAndLeavesNewColumnsNull() {
        createV1WithData()

        val db = helper.runMigrationsAndValidate(dbName, 2, true)

        db.query("SELECT title, tmdbId, kind, status, season, episode, timestamp, updatedAt, deleted, platform, rating, notes FROM WatchItem WHERE id = 'item-1'").use {
            assertTrue(it.moveToFirst())
            assertEquals("Severance", it.getString(0))
            assertEquals(95396, it.getInt(1))
            assertEquals("SERIES", it.getString(2))
            assertEquals("WATCHING", it.getString(3))
            assertEquals(3, it.getInt(4))
            assertEquals(7, it.getInt(5))
            assertEquals("24:10", it.getString(6))
            assertEquals(1234L, it.getLong(7))
            assertEquals(0, it.getInt(8))
            assertTrue(it.isNull(9))
            assertTrue(it.isNull(10))
            assertTrue(it.isNull(11))
        }
        db.query("SELECT itemId, at, type FROM WatchEvent WHERE id = 'event-1'").use {
            assertTrue(it.moveToFirst())
            assertEquals("item-1", it.getString(0))
            assertEquals(99L, it.getLong(1))
            assertEquals("EPISODE_WATCHED", it.getString(2))
        }
    }

    @Test
    fun migrate2To3_movesProgressOfEveryRow() {
        createV2WithData()

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        assertEquals(
            listOf(
                listOf("s1", 3L, 7L, "24:10"),
                listOf("s2", null, null, null),
                listOf("s3", 1L, 2L, null),
            ),
            db.rows("SELECT itemId, season, episode, timestamp FROM SeriesProgress ORDER BY itemId"),
        )
        assertEquals(
            listOf(listOf("m1", "1:02:03"), listOf("m2", null)),
            db.rows("SELECT itemId, timestamp FROM MovieProgress ORDER BY itemId"),
        )
        assertEquals(emptyList<List<Any?>>(), db.rows("SELECT * FROM MangaProgress"))
        assertEquals(
            listOf(
                listOf("m1", "Dune", 693134L, "MOVIE", "WATCHING", 40L, 0L, "Max", null, null),
                listOf("m2", "Heat", null, "MOVIE", "FINISHED", 50L, 0L, null, 4L, null),
                listOf("s1", "Severance", 95396L, "SERIES", "WATCHING", 10L, 0L, "Apple TV", 5L, "great"),
                listOf("s2", "Shogun", null, "SERIES", "PLANNED", 20L, 0L, null, null, null),
                listOf("s3", "Lost", 4607L, "SERIES", "FINISHED", 30L, 1L, "Netflix", 2L, "meh"),
            ),
            db.rows("SELECT id, title, tmdbId, kind, status, updatedAt, deleted, platform, rating, notes FROM WatchItem ORDER BY id"),
        )
        val itemColumns = db.rows("PRAGMA table_info(WatchItem)").map { it[1] }
        assertTrue(itemColumns.none { it in listOf("season", "episode", "timestamp") })
    }

    @Test
    fun migrate2To3_keepsEvents() {
        createV2WithData()

        val db = helper.runMigrationsAndValidate(dbName, 3, true, MIGRATION_2_3)

        assertEquals(
            listOf(listOf("event-1", "s1", 99L, "EPISODE_WATCHED")),
            db.rows("SELECT id, itemId, at, type FROM WatchEvent"),
        )
    }

    private fun createV3WithData() {
        helper.createDatabase(dbName, 3).apply {
            val columns = "id, title, tmdbId, kind, status, updatedAt, deleted, platform, rating, notes"
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('s1', 'Severance', 95396, 'SERIES', 'WATCHING', 10, 0, 'Apple TV', 5, 'great')")
            execSQL("INSERT INTO WatchItem ($columns) VALUES ('s3', 'Lost', NULL, 'SERIES', 'FINISHED', 30, 1, NULL, NULL, NULL)")
            execSQL("INSERT INTO SeriesProgress (itemId, season, episode, timestamp) VALUES ('s1', 3, 7, '24:10')")
            execSQL("INSERT INTO WatchEvent (id, itemId, at, type) VALUES ('event-1', 's1', 99, 'EPISODE_WATCHED')")
            close()
        }
    }

    @Test
    fun migrate3To4_dropsRatingAndKeepsEverythingElse() {
        createV3WithData()

        val db = helper.runMigrationsAndValidate(dbName, 4, true, MIGRATION_3_4)

        assertEquals(
            listOf(
                listOf("s1", "Severance", 95396L, "SERIES", "WATCHING", 10L, 0L, "Apple TV", "great"),
                listOf("s3", "Lost", null, "SERIES", "FINISHED", 30L, 1L, null, null),
            ),
            db.rows("SELECT id, title, tmdbId, kind, status, updatedAt, deleted, platform, notes FROM WatchItem ORDER BY id"),
        )
        assertTrue(db.rows("PRAGMA table_info(WatchItem)").none { it[1] == "rating" })
        assertEquals(listOf(listOf("s1", 3L, 7L, "24:10")), db.rows("SELECT itemId, season, episode, timestamp FROM SeriesProgress"))
        assertEquals(listOf(listOf("event-1", "s1")), db.rows("SELECT id, itemId FROM WatchEvent"))
    }

    @Test
    fun migrate1To4_repositoryReadsMigratedItem() = runTest {
        createV1WithData()
        helper.runMigrationsAndValidate(dbName, 2, true).close()

        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
            dbName,
        ).addMigrations(MIGRATION_2_3, MIGRATION_3_4).build()
        try {
            assertEquals(
                WatchItem(
                    id = "item-1",
                    title = "Severance",
                    tmdbId = 95396,
                    status = Status.WATCHING,
                    progress = SeriesProgress(3, 7, "24:10"),
                    updatedAt = 1234L,
                ),
                LocalWatchRepository(room).getItem("item-1"),
            )
        } finally {
            room.close()
        }
    }
}
