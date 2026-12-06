package com.animarkode.lida.feature.stats

import com.animarkode.lida.data.model.WatchEvent
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.EventType
import com.animarkode.lida.data.model.enums.Kind
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod { WEEK, MONTH, YEAR, ALL }

/** What one chart bar stands for; the screen turns it into a localized label. */
sealed interface BarKey {
    data class Day(val day: DayOfWeek) : BarKey
    /** Days 1-7 of the month are week 1, 8-14 week 2, and so on. */
    data class Week(val number: Int) : BarKey
    data class MonthOf(val month: Month) : BarKey
    data class Year(val year: Int) : BarKey
}

/** Episodes and chapters (progress units) recorded inside the bar. */
data class StatsBar(val key: BarKey, val count: Int)

data class StatsTotals(
    val episodes: Int = 0,
    val chapters: Int = 0,
    /** Movies finished. */
    val movies: Int = 0,
    /** Titles of any kind finished. */
    val finished: Int = 0,
)

/** A title ranked by [units]: episodes, chapters, or 1 for a movie finished in the period. */
data class TopTitle(val title: String, val kind: Kind, val units: Int)

data class Stats(
    val totals: StatsTotals = StatsTotals(),
    val bars: List<StatsBar> = emptyList(),
    val top: List<TopTitle> = emptyList(),
)

private const val TOP_SIZE = 3
private const val DAYS_PER_WEEK = 7

/**
 * Stats for the calendar [period] that contains [now], in [zone]. Events of items missing from [items]
 * or deleted are left out; a title finished more than once counts once.
 */
fun computeStats(period: StatsPeriod, items: List<WatchItem>, events: List<WatchEvent>, now: Long, zone: ZoneId): Stats {
    val active = items.filterNot { it.deleted }.associateBy { it.id }
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val dated = events.filter { it.itemId in active }.map { it to Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate() }
    val start = period.start(today, dated.minOfOrNull { it.second })
    val inPeriod = dated.filter { (_, date) -> !date.isBefore(start) && !date.isAfter(today) }
    val live = inPeriod.map { it.first }
    val finished = live.filter { it.type == EventType.FINISHED }.distinctBy { it.itemId }

    val units = inPeriod.filter { it.first.type.isUnit() }
    val bars = period.keys(today, start).map { key -> StatsBar(key, units.count { (_, date) -> period.keyOf(date) == key }) }

    return Stats(
        totals = StatsTotals(
            episodes = live.count { it.type == EventType.EPISODE_WATCHED },
            chapters = live.count { it.type == EventType.CHAPTER_READ },
            movies = finished.count { active.getValue(it.itemId).kind == Kind.MOVIE },
            finished = finished.size,
        ),
        bars = bars,
        top = top(live, active),
    )
}

private fun EventType.isUnit() = this == EventType.EPISODE_WATCHED || this == EventType.CHAPTER_READ

/** Units per title; ties go to the title touched last. */
private fun top(live: List<WatchEvent>, active: Map<String, WatchItem>): List<TopTitle> =
    live.groupBy { it.itemId }
        .mapNotNull { (id, events) ->
            val item = active.getValue(id)
            val counted = events.filter { it.type.isUnit() || (item.kind == Kind.MOVIE && it.type == EventType.FINISHED) }
            val units = if (item.kind == Kind.MOVIE) minOf(counted.size, 1) else counted.size
            if (units == 0) null else Triple(TopTitle(item.title, item.kind, units), units, counted.maxOf { it.at })
        }
        .sortedWith(compareByDescending<Triple<TopTitle, Int, Long>> { it.second }.thenByDescending { it.third })
        .take(TOP_SIZE)
        .map { it.first }

private fun StatsPeriod.start(today: LocalDate, firstEvent: LocalDate?): LocalDate = when (this) {
    StatsPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    StatsPeriod.MONTH -> today.withDayOfMonth(1)
    StatsPeriod.YEAR -> today.withDayOfYear(1)
    StatsPeriod.ALL -> (firstEvent?.takeIf { it.isBefore(today) } ?: today).withDayOfYear(1)
}

private fun StatsPeriod.keyOf(date: LocalDate): BarKey = when (this) {
    StatsPeriod.WEEK -> BarKey.Day(date.dayOfWeek)
    StatsPeriod.MONTH -> BarKey.Week((date.dayOfMonth - 1) / DAYS_PER_WEEK + 1)
    StatsPeriod.YEAR -> BarKey.MonthOf(date.month)
    StatsPeriod.ALL -> BarKey.Year(date.year)
}

private fun StatsPeriod.keys(today: LocalDate, start: LocalDate): List<BarKey> = when (this) {
    StatsPeriod.WEEK -> DayOfWeek.entries.map { BarKey.Day(it) }
    StatsPeriod.MONTH -> (1..(today.lengthOfMonth() - 1) / DAYS_PER_WEEK + 1).map { BarKey.Week(it) }
    StatsPeriod.YEAR -> Month.entries.map { BarKey.MonthOf(it) }
    StatsPeriod.ALL -> (start.year..today.year).map { BarKey.Year(it) }
}
