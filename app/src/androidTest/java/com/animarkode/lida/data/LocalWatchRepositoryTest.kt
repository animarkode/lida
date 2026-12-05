package com.animarkode.lida.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.local.progress.progressStores
import com.animarkode.lida.data.local.entity.WatchItemEntity
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MangaProgress
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalWatchRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: LocalWatchRepository
    private var now = 0L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).build()
        repo = LocalWatchRepository(db, clock = { now })
    }

    @After
    fun tearDown() = db.close()

    private fun series(season: Int? = null, episode: Int? = null, timestamp: String? = null) =
        WatchItem(title = "Severance", progress = SeriesProgress(season, episode, timestamp), updatedAt = 0)

    private fun manga(volume: Int? = null, chapter: Int? = null, page: Int? = null) =
        WatchItem(title = "Berserk", progress = MangaProgress(volume, chapter, page), updatedAt = 0)

    private fun movie(timestamp: String? = null) =
        WatchItem(title = "Dune", progress = MovieProgress(timestamp), updatedAt = 0)

    @Test
    fun advanceProgress_series_bumpsEpisodeAndWritesEvent() = runTest {
        val item = series(season = 2, episode = 5)
        repo.save(item)
        now = 100
        repo.advanceProgress(item.id)

        val saved = repo.getItem(item.id)!!
        assertEquals(SeriesProgress(season = 2, episode = 6), saved.progress)
        assertEquals(100L, saved.updatedAt)
        val events = db.watchEventDao().getForItem(item.id)
        assertEquals(listOf(EventType.EPISODE_WATCHED), events.map { it.type })
        assertEquals(100L, events[0].at)
    }

    @Test
    fun advanceProgress_seriesFromNullStartsAtSeason1Episode1() = runTest {
        val item = series()
        repo.save(item)
        repo.advanceProgress(item.id)

        assertEquals(SeriesProgress(season = 1, episode = 1), repo.getItem(item.id)!!.progress)
    }

    @Test
    fun advanceProgress_deletedItem_doesNothing() = runTest {
        val item = series(season = 1, episode = 1)
        repo.save(item)
        repo.delete(item.id)
        repo.advanceProgress(item.id)

        assertTrue(db.watchEventDao().getForItem(item.id).isEmpty())
        assertEquals(SeriesProgress(1, 1), db.progressStores().getValue(Kind.SERIES).get(item.id))
    }

    @Test
    fun advanceProgress_seriesClearsTimestampOfPreviousEpisode() = runTest {
        val item = series(season = 1, episode = 5, timestamp = "23:45")
        repo.save(item)
        repo.advanceProgress(item.id)

        assertEquals(SeriesProgress(season = 1, episode = 6, timestamp = null), repo.getItem(item.id)!!.progress)
    }

    @Test
    fun advanceProgress_manga_bumpsChapterAndWritesChapterReadEvent() = runTest {
        val item = manga(volume = 2, chapter = 9, page = 14)
        repo.save(item)
        now = 50
        repo.advanceProgress(item.id)

        val saved = repo.getItem(item.id)!!
        assertEquals(MangaProgress(volume = 2, chapter = 10, page = null), saved.progress)
        assertEquals(50L, saved.updatedAt)
        val events = db.watchEventDao().getForItem(item.id)
        assertEquals(listOf(EventType.CHAPTER_READ), events.map { it.type })
        assertEquals(50L, events[0].at)
    }

    @Test
    fun advanceProgress_movie_doesNothing() = runTest {
        val item = movie(timestamp = "1:02:03")
        now = 10
        repo.save(item)
        now = 20
        repo.advanceProgress(item.id)

        val saved = repo.getItem(item.id)!!
        assertEquals(MovieProgress("1:02:03"), saved.progress)
        assertEquals(10L, saved.updatedAt)
        assertTrue(db.watchEventDao().getForItem(item.id).isEmpty())
    }

    @Test
    fun save_manga_roundTripsProgress() = runTest {
        val item = manga(volume = 4, chapter = 33, page = 12)
        now = 7
        repo.save(item)

        assertEquals(item.copy(updatedAt = 7), repo.getItem(item.id))
        assertEquals(listOf(item.copy(updatedAt = 7)), repo.observeItems().first())
    }

    @Test
    fun observeItems_itemWithoutProgressRow_getsEmptyProgress() = runTest {
        db.watchItemDao().upsert(
            WatchItemEntity(
                id = "bare", title = "Bare", tmdbId = null, kind = Kind.SERIES, status = Status.WATCHING,
                updatedAt = 1, deleted = false, platform = null, rating = null, notes = null,
            ),
        )

        assertEquals(SeriesProgress(), repo.observeItems().first().single().progress)
    }

    @Test
    fun delete_keepsProgressRow() = runTest {
        val item = series(season = 3, episode = 2)
        repo.save(item)
        repo.delete(item.id)

        assertEquals(SeriesProgress(3, 2), db.progressStores().getValue(Kind.SERIES).get(item.id))
    }

    @Test
    fun save_setsUpdatedAtFromClock() = runTest {
        val item = series()
        now = 42
        repo.save(item)
        assertEquals(42L, repo.getItem(item.id)!!.updatedAt)
    }

    @Test
    fun delete_hidesFromObserveItems() = runTest {
        val item = series()
        repo.save(item)
        repo.delete(item.id)
        assertTrue(repo.observeItems().first().isEmpty())
    }

    /** Real-time timeout: runTest would otherwise skip the wait on its virtual clock. */
    private suspend fun receiveWithin(channel: Channel<WatchItem?>): WatchItem? =
        withContext(Dispatchers.Default.limitedParallelism(1)) { withTimeout(5_000) { channel.receive() } }

    @Test
    fun observeItem_emitsUpdatesThenNullAfterDelete() = runTest {
        val item = series(season = 1, episode = 1)
        repo.save(item)
        val emissions = Channel<WatchItem?>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) {
            repo.observeItem(item.id).distinctUntilChanged().collect { emissions.send(it) }
        }
        try {
            assertEquals("Severance", receiveWithin(emissions)?.title)
            repo.save(item.copy(title = "Renamed"))
            assertEquals("Renamed", receiveWithin(emissions)?.title)
            repo.delete(item.id)
            assertEquals(null, receiveWithin(emissions))
        } finally {
            job.cancel()
        }
    }

    @Test
    fun observeItems_afterSave_neverEmitsStaleProgress() = runTest {
        val saved = List(SAVES) { series(season = 2, episode = 5).copy(title = "Show $it") }
        val emissions = Channel<List<WatchItem>>(Channel.UNLIMITED)
        val job = launch(Dispatchers.IO) { repo.observeItems().collect { emissions.send(it) } }
        val seen = mutableListOf<List<WatchItem>>()
        try {
            seen += receiveListWithin(emissions)
            saved.forEach { repo.save(it) }
            while (seen.last().size < SAVES) seen += receiveListWithin(emissions)
        } finally {
            job.cancel()
        }

        val stale = seen.flatten().filter { it.progress != SeriesProgress(season = 2, episode = 5) }
        assertEquals(emptyList<WatchItem>(), stale)
    }

    private suspend fun receiveListWithin(channel: Channel<List<WatchItem>>): List<WatchItem> =
        withContext(Dispatchers.Default.limitedParallelism(1)) { withTimeout(5_000) { channel.receive() } }

    @Test
    fun observeItem_unknownIdEmitsNull() = runTest {
        assertEquals(null, repo.observeItem("missing").first())
    }

    @Test
    fun save_writesFinishedEventOnceOnTransition() = runTest {
        val item = series()
        now = 10
        repo.save(item)
        assertTrue(db.watchEventDao().getForItem(item.id).isEmpty())

        now = 20
        repo.save(item.copy(status = Status.FINISHED))
        now = 30
        repo.save(item.copy(status = Status.FINISHED, notes = "again"))

        val events = db.watchEventDao().getForItem(item.id)
        assertEquals(listOf(EventType.FINISHED), events.map { it.type })
        assertEquals(20L, events[0].at)
    }

    @Test
    fun save_newItemSavedAsFinishedWritesOneEvent() = runTest {
        val item = series().copy(status = Status.FINISHED)
        now = 5
        repo.save(item)

        assertEquals(listOf(EventType.FINISHED), db.watchEventDao().getForItem(item.id).map { it.type })
    }

    @Test
    fun observeEventsSince_filtersByTime() = runTest {
        val item = series(season = 1, episode = 1)
        now = 100
        repo.save(item)
        now = 200
        repo.advanceProgress(item.id)
        now = 300
        repo.advanceProgress(item.id)

        assertEquals(listOf(200L, 300L), repo.observeEventsSince(200).first().map { it.at })
        assertEquals(listOf(300L), repo.observeEventsSince(201).first().map { it.at })
    }

    private companion object {
        /** Several saves, so a race between the item and progress queries has many chances to show. */
        const val SAVES = 20
    }
}
