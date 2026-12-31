package com.dientuki.blaster

import android.content.res.Resources
import java.time.Year

const val NO_DECADE = "none"

private const val YEARS = 10
private const val CENTURY = 100
private const val NAMED_BY_TWO_DIGITS = 10
private const val MAIN_GENRES = 3
private const val MOST_HEARD = 3

// Spec 047, REQ-1 REQ-2 REQ-3
class Decade(val key: String, val music: Group)

fun decadeOf(year: Int): Int = year / YEARS * YEARS

// Spec 047, REQ-1 REQ-2 REQ-3 REQ-6
fun decadesOf(albums: List<Album>, tracks: List<Song>): List<Decade> {
    val byKey = albums.groupBy { album -> album.year?.let { decadeOf(it).toString() } ?: NO_DECADE }
    val keys = byKey.flatMap { (key, own) -> own.flatMap { it.songs }.map { it.id to key } }.toMap()
    val songs = tracks.groupBy { keys.getValue(it.id) }
    return byKey
        .map { (key, own) ->
            val newest = own.sortedWith(compareByDescending<Album> { it.year }.thenByDescending { it.added }.thenByDescending { it.firstModified })
            val cover = newest.firstNotNullOfOrNull { it.cover }
            Decade(key, Group(key, own, songs[key].orEmpty(), cover, coverOrder = newest))
        }
        .sortedByDescending { it.key.toIntOrNull() }
}

// Spec 047, REQ-3 REQ-7
fun List<Decade>.decadesIn(order: Order): List<Decade> {
    val (none, dated) = partition { it.key == NO_DECADE }
    return (if (order.reversed) dated.asReversed() else dated) + none
}

// Spec 047, REQ-5
fun isOld(start: Int, thisYear: Int): Boolean {
    val current = decadeOf(thisYear)
    return start > current || start <= current - NAMED_BY_TWO_DIGITS * YEARS
}

fun decadeTitle(key: String, resources: Resources, thisYear: Int = Year.now().value): String {
    val start = key.toIntOrNull() ?: return resources.getString(R.string.sort_no_year)
    return if (isOld(start, thisYear)) {
        resources.getString(R.string.decade_name_old, start)
    } else {
        resources.getString(R.string.decade_name, start % CENTURY)
    }
}

// Spec 047, REQ-13
fun Decade.mainGenres(): List<String> =
    music.songs
        .flatMap { it.genres.distinct() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(MAIN_GENRES)
        .map { it.key }

// Spec 047, REQ-13
fun Decade.mostHeard(heard: List<SongListens>): List<Song> {
    val own = music.songs.associateBy { it.path }
    return heard
        .filter { it.path in own }
        .sortedWith(compareByDescending<SongListens> { it.times }.thenByDescending { it.latest })
        .take(MOST_HEARD)
        .map { own.getValue(it.path) }
}

// Spec 047, REQ-14
fun decadeRules(key: String): List<SmartRule> {
    val start = key.toInt()
    return listOf(
        SmartRule(SmartThing.Year, Comparison.After, start - 1),
        SmartRule(SmartThing.Year, Comparison.Before, start + YEARS),
    )
}
