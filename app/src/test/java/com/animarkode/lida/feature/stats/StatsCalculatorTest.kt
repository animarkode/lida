package com.animarkode.lida.feature.stats

import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.progress.emptyProgress
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.Month
import java.time.ZoneId

class StatsCalculatorTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) =
        LocalDateTime.of(year, month, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Wednesday 18 Mar 2026, noon: the week starts Mon 16 Mar. */
    private val now = at(2026, 3, 18)

    private val show = item("s", "Severance", Kind.SERIES)
    private val bear = item("b", "The Bear", Kind.SERIES)
    private val berserk = item("g", "Berserk", Kind.MANGA)
    private val dune = item("m", "Dune", Kind.MOVIE)
    private val items = listOf(show, bear, berserk, dune)

    private fun item(id: String, title: String, kind: Kind) =
        WatchItem(id = id, title = title, progress = kind.emptyProgress(), updatedAt = 0)

    private fun ev(item: WatchItem, type: EventType, at: Long) = WatchEvent(itemId = item.id, at = at, type = type)

    private fun stats(period: StatsPeriod, events: List<WatchEvent>, all: List<WatchItem> = items) =
        computeStats(period, all, events, now, zone)

    @Test
    fun week_countsOnlyThisWeekAndBucketsByDay() {
        val events = listOf(
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 15)), // Sunday of last week
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 16)),
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 18)),
            ev(berserk, EventType.CHAPTER_READ, at(2026, 3, 18)),
            ev(dune, EventType.FINISHED, at(2026, 3, 17)),
        )
        val s = stats(StatsPeriod.WEEK, events)

        assertEquals(StatsTotals(episodes = 2, chapters = 1, movies = 1, finished = 1), s.totals)
        assertEquals(DayOfWeek.entries.map { BarKey.Day(it) }, s.bars.map { it.key })
        assertEquals(listOf(1, 0, 2, 0, 0, 0, 0), s.bars.map { it.count })
    }

    @Test
    fun month_bucketsBySevenDayWeeks() {
        val events = listOf(
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 1)),
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 8)),
            ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 9)),
            ev(show, EventType.EPISODE_WATCHED, at(2026, 2, 28)),
        )
        val s = stats(StatsPeriod.MONTH, events)

        assertEquals(listOf(1, 2, 3, 4, 5).map { BarKey.Week(it) }, s.bars.map { it.key })
        assertEquals(listOf(1, 2, 0, 0, 0), s.bars.map { it.count })
    }

    @Test
    fun year_bucketsByMonth() {
        val events = listOf(
            ev(show, EventType.EPISODE_WATCHED, at(2026, 1, 5)),
            ev(berserk, EventType.CHAPTER_READ, at(2026, 3, 2)),
            ev(show, EventType.EPISODE_WATCHED, at(2025, 12, 31)),
        )
        val s = stats(StatsPeriod.YEAR, events)

        assertEquals(Month.entries.map { BarKey.MonthOf(it) }, s.bars.map { it.key })
        assertEquals(listOf(1, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0), s.bars.map { it.count })
    }

    @Test
    fun allTime_bucketsByYearFromTheFirstEvent() {
        val events = listOf(
            ev(show, EventType.EPISODE_WATCHED, at(2024, 6, 1)),
            ev(show, EventType.EPISODE_WATCHED, at(2026, 1, 1)),
        )
        val s = stats(StatsPeriod.ALL, events)

        assertEquals(listOf(2024, 2025, 2026).map { BarKey.Year(it) }, s.bars.map { it.key })
        assertEquals(listOf(1, 0, 1), s.bars.map { it.count })
    }

    @Test
    fun allTime_withoutEvents_showsThisYear() {
        assertEquals(listOf(BarKey.Year(2026)), stats(StatsPeriod.ALL, emptyList()).bars.map { it.key })
    }

    @Test
    fun finished_countsEachTitleOnceAndSkipsDeletedItems() {
        val gone = item("x", "Gone", Kind.MOVIE).copy(deleted = true)
        val events = listOf(
            ev(dune, EventType.FINISHED, at(2026, 3, 2)),
            ev(dune, EventType.FINISHED, at(2026, 3, 3)),
            ev(show, EventType.FINISHED, at(2026, 3, 4)),
            ev(gone, EventType.FINISHED, at(2026, 3, 4)),
        )
        val s = stats(StatsPeriod.MONTH, events, items + gone)

        assertEquals(StatsTotals(episodes = 0, chapters = 0, movies = 1, finished = 2), s.totals)
    }

    @Test
    fun top_ranksByUnitsAndKeepsThree() {
        val events = List(3) { ev(bear, EventType.EPISODE_WATCHED, at(2026, 3, 2)) } +
            List(5) { ev(berserk, EventType.CHAPTER_READ, at(2026, 3, 3)) } +
            List(1) { ev(show, EventType.EPISODE_WATCHED, at(2026, 3, 4)) } +
            ev(dune, EventType.FINISHED, at(2026, 3, 5)) +
            ev(show, EventType.FINISHED, at(2026, 3, 5))
        val s = stats(StatsPeriod.MONTH, events)

        assertEquals(
            listOf(TopTitle("Berserk", Kind.MANGA, 5), TopTitle("The Bear", Kind.SERIES, 3), TopTitle("Dune", Kind.MOVIE, 1)),
            s.top,
        )
    }
}
