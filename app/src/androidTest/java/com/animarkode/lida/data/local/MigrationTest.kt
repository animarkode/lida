package com.animarkode.lida.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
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

    private val expected = WatchItem(
        id = "item-1",
        title = "Severance",
        tmdbId = 95396,
        kind = Kind.SERIES,
        status = Status.WATCHING,
        season = 3,
        episode = 7,
        timestamp = "24:10",
        updatedAt = 1234L,
        deleted = false,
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
    fun migrate1To2_roomReadsMigratedItem() = runTest {
        createV1WithData()
        helper.runMigrationsAndValidate(dbName, 2, true).close()

        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
            dbName,
        ).build()
        try {
            assertEquals(expected, room.watchItemDao().getActive("item-1"))
        } finally {
            room.close()
        }
    }
}
