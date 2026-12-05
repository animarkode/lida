package com.animarkode.lida.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.animarkode.lida.data.local.AppDatabase
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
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

    private fun series(season: Int? = null, episode: Int? = null) =
        WatchItem(title = "Severance", kind = Kind.SERIES, season = season, episode = episode, updatedAt = 0)

    @Test
    fun incrementEpisode_bumpsEpisodeAndWritesEvent() = runTest {
        val item = series(season = 2, episode = 5)
        repo.save(item)
        now = 100
        repo.incrementEpisode(item.id)

        val saved = repo.getItem(item.id)!!
        assertEquals(6, saved.episode)
        assertEquals(2, saved.season)
        assertEquals(100L, saved.updatedAt)
        val events = db.watchEventDao().getForItem(item.id)
        assertEquals(listOf(EventType.EPISODE_WATCHED), events.map { it.type })
        assertEquals(100L, events[0].at)
    }

    @Test
    fun incrementEpisode_fromNullStartsAtSeason1Episode1() = runTest {
        val item = series()
        repo.save(item)
        repo.incrementEpisode(item.id)

        val saved = repo.getItem(item.id)!!
        assertEquals(1, saved.episode)
        assertEquals(1, saved.season)
    }

    @Test
    fun incrementEpisode_onDeletedIsNoOp() = runTest {
        val item = series(season = 1, episode = 1)
        repo.save(item)
        repo.delete(item.id)
        repo.incrementEpisode(item.id)

        assertTrue(db.watchEventDao().getForItem(item.id).isEmpty())
    }

    @Test
    fun incrementEpisode_clearsTimestampOfPreviousEpisode() = runTest {
        val item = series(season = 1, episode = 5).copy(timestamp = "23:45")
        repo.save(item)
        repo.incrementEpisode(item.id)

        assertEquals(null, repo.getItem(item.id)!!.timestamp)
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
        repo.incrementEpisode(item.id)
        now = 300
        repo.incrementEpisode(item.id)

        assertEquals(listOf(200L, 300L), repo.observeEventsSince(200).first().map { it.at })
        assertEquals(listOf(300L), repo.observeEventsSince(201).first().map { it.at })
    }
}
