package com.dientuki.blaster

import java.text.Collator
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private const val MOST_HEARD = 50

enum class Span { Month, Year, All }

data class Limits(val first: YearMonth, val last: YearMonth)

// Spec 043, REQ-1 NFR-5
data class Period(val span: Span, val month: YearMonth) {
    fun from(zone: ZoneId): Long = when (span) {
        Span.Month -> startOf(month, zone)
        Span.Year -> startOf(YearMonth.of(month.year, 1), zone)
        Span.All -> Long.MIN_VALUE
    }

    fun until(zone: ZoneId): Long = when (span) {
        Span.Month -> startOf(month.plusMonths(1), zone)
        Span.Year -> startOf(YearMonth.of(month.year + 1, 1), zone)
        Span.All -> Long.MAX_VALUE
    }

    fun stepped(by: Int, limits: Limits): Period? = when (span) {
        Span.Month -> month.plusMonths(by.toLong()).takeIf { it in limits.first..limits.last }?.let { copy(month = it) }
        Span.Year -> (month.year + by).takeIf { it in limits.first.year..limits.last.year }
            ?.let { copy(month = month.withYear(it).coerceIn(limits.first, limits.last)) }
        Span.All -> null
    }

    fun spanned(next: Span, limits: Limits): Period =
        if (span == Span.Year && next == Span.Month) {
            Period(next, YearMonth.of(month.year, 12).coerceIn(limits.first, limits.last))
        } else {
            copy(span = next)
        }

    // Spec 043, REQ-6
    fun tapped(column: YearMonth, limits: Limits): Period = when {
        span == Span.All -> Period(Span.Year, column.coerceIn(limits.first, limits.last))
        span == Span.Month && month == column -> Period(Span.Year, column)
        else -> Period(Span.Month, column)
    }

    fun allTimeTapped(): Period = copy(span = if (span == Span.All) Span.Year else Span.All)
}

private fun startOf(month: YearMonth, zone: ZoneId): Long = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

fun monthOf(moment: Long, zone: ZoneId): YearMonth = YearMonth.from(Instant.ofEpochMilli(moment).atZone(zone))

fun limitsOf(moments: LongArray, now: Long, zone: ZoneId): Limits {
    val current = monthOf(now, zone)
    if (moments.isEmpty()) return Limits(current, current)
    var first = moments[0]
    var last = moments[0]
    for (moment in moments) {
        if (moment < first) first = moment
        if (moment > last) last = moment
    }
    return Limits(minOf(monthOf(first, zone), current), maxOf(monthOf(last, zone), current))
}

data class Column(val month: YearMonth, val times: Int, val chosen: Boolean)

// Spec 043, REQ-6
fun columnsOf(moments: LongArray, period: Period, limits: Limits, zone: ZoneId): List<Column> {
    val months = if (period.span == Span.All) {
        (limits.first.year..limits.last.year).map { YearMonth.of(it, 12) }
    } else {
        (1..12).map { YearMonth.of(period.month.year, it) }
    }
    val starts = LongArray(months.size + 1)
    months.forEachIndexed { at, month ->
        starts[at] = startOf(if (period.span == Span.All) YearMonth.of(month.year, 1) else month, zone)
    }
    val end = months.last().plusMonths(1)
    starts[months.size] = startOf(end, zone)
    val times = IntArray(months.size)
    for (moment in moments) {
        val found = starts.binarySearch(moment)
        val at = if (found >= 0) found else -found - 2
        if (at in times.indices) times[at]++
    }
    return months.mapIndexed { at, month ->
        Column(month, times[at], chosen = period.span != Span.Month || period.month == month)
    }
}

data class Ranked<T>(val item: T, val times: Int, val latest: Long)

class Statistics(
    val total: Int,
    val artists: List<Ranked<Group>>,
    val albums: List<Ranked<Album>>,
    val genres: List<Ranked<Group>>,
    val songs: List<Ranked<Song>>,
)

private class Tally {
    var times = 0
    var latest = Long.MIN_VALUE

    fun add(heard: SongListens) {
        times += heard.times
        latest = maxOf(latest, heard.latest)
    }
}

// Spec 043, REQ-2 REQ-3 REQ-4 REQ-13
fun statisticsOf(heard: List<SongListens>, library: Library, unknownArtist: String): Statistics {
    val artists = HashMap<String, Tally>()
    val albums = HashMap<String, Tally>()
    val genres = HashMap<String, Tally>()
    val songs = songsAt(heard.map { it.path }, library, unknownArtist).zip(heard)
    for ((song, listens) in songs) {
        if (library.song(song.id) !== song) continue
        song.artists.distinct().forEach { artists.getOrPut(it) { Tally() }.add(listens) }
        song.genres.distinct().forEach { genres.getOrPut(it) { Tally() }.add(listens) }
        albums.getOrPut(song.albumId) { Tally() }.add(listens)
    }
    return Statistics(
        total = heard.sumOf { it.times },
        artists = mostHeard(artists.entries.mapNotNull { (name, tally) -> library.artist(name)?.let { it to tally } }, { it.name }, { it.name }),
        albums = mostHeard(albums.entries.mapNotNull { (id, tally) -> library.album(id)?.let { it to tally } }, { it.title }, { it.id }),
        genres = mostHeard(genres.entries.mapNotNull { (name, tally) -> library.genre(name)?.let { it to tally } }, { it.name }, { it.name }),
        songs = mostHeard(songs.map { (song, listens) -> song to Tally().apply { add(listens) } }, { it.title }, { it.path }),
    )
}

private fun <T> mostHeard(found: List<Pair<T, Tally>>, name: (T) -> String, id: (T) -> String): List<Ranked<T>> {
    val collator = Collator.getInstance(Locale.ROOT)
    return found
        .map { (item, tally) -> Ranked(item, tally.times, tally.latest) }
        .sortedWith { one, other ->
            when {
                one.times != other.times -> other.times.compareTo(one.times)
                one.latest != other.latest -> other.latest.compareTo(one.latest)
                else -> collator.compare(name(one.item), name(other.item))
                    .takeIf { it != 0 } ?: id(one.item).compareTo(id(other.item))
            }
        }
        .take(MOST_HEARD)
}
