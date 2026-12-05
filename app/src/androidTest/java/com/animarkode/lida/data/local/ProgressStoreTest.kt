package com.animarkode.lida.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.data.local.entity.WatchItemEntity
import com.animarkode.lida.data.local.progress.ProgressStore
import com.animarkode.lida.data.local.progress.progressStores
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressStoreTest {
    private lateinit var db: AppDatabase
    private lateinit var stores: Map<Kind, ProgressStore>

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        stores = db.progressStores()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun insertItem(id: String, kind: Kind) = db.watchItemDao().upsert(
        WatchItemEntity(id = id, title = id, tmdbId = null, kind = kind, status = Status.WATCHING, updatedAt = 0, deleted = false, platform = null, rating = null, notes = null),
    )

    @Test
    fun seriesStore_upsertThenGet_roundTrips() = runTest {
        insertItem("s", Kind.SERIES)
        val store = stores.getValue(Kind.SERIES)

        store.upsert("s", SeriesProgress(season = 2, episode = 4, timestamp = "12:00"))

        assertEquals(SeriesProgress(2, 4, "12:00"), store.get("s"))
        assertEquals(mapOf("s" to SeriesProgress(2, 4, "12:00")), store.observeAll().first())
    }

    @Test
    fun mangaStore_upsertThenGet_roundTrips() = runTest {
        insertItem("g", Kind.MANGA)
        val store = stores.getValue(Kind.MANGA)

        store.upsert("g", MangaProgress(volume = 3, chapter = 21, page = 7))

        assertEquals(MangaProgress(3, 21, 7), store.get("g"))
    }

    @Test
    fun movieStore_upsertThenGet_roundTrips() = runTest {
        insertItem("m", Kind.MOVIE)
        val store = stores.getValue(Kind.MOVIE)

        store.upsert("m", MovieProgress(timestamp = "1:02:03"))
        store.upsert("m", MovieProgress(timestamp = "1:10:00"))

        assertEquals(MovieProgress("1:10:00"), store.get("m"))
    }

    @Test
    fun seriesStore_upsertWrongType_throws() = runTest {
        insertItem("s", Kind.SERIES)
        val store = stores.getValue(Kind.SERIES)

        val error = runCatching { store.upsert("s", MangaProgress(chapter = 1)) }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
