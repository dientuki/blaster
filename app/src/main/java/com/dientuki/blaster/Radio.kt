package com.dientuki.blaster

import kotlin.math.abs
import kotlin.math.ln
import kotlin.random.Random

private const val GROUP_SIZE = 50
private const val LEFT_TO_ADD = 5
private const val MOST_PER_ARTIST = 5
private const val MOST_OWN_OF_ALBUM = 25
private val OWN_OF_ARTIST = 20..25
private val OWN_OF_GENRE = 20..25
private const val GENRES_WITH_A_GENRE = 5

private val PLACE_WEIGHTS = listOf(1.0, 0.8, 0.6)
private const val LATER_PLACE_WEIGHT = 0.5
private const val SHARED_ARTIST_BONUS = 0.2
private const val ENOUGH_LIKENESS = 0.4
private const val SAME_YEAR_BONUS = 0.1
private const val FAR_YEARS = 10
private const val LEAST_LUCK = 0.7
private const val MOST_LUCK = 1.3

private const val OWN_MARK = ""

sealed interface RadioOrigin {
    data class OfSong(val id: String) : RadioOrigin
    data class OfAlbum(val id: String) : RadioOrigin
    data class OfArtist(val name: String) : RadioOrigin
    data class OfGenre(val name: String) : RadioOrigin

    val text: String
        get() = when (this) {
            is OfSong -> "song:$id"
            is OfAlbum -> "album:$id"
            is OfArtist -> "artist:$name"
            is OfGenre -> "genre:$name"
        }
}

fun radioOriginOf(text: String?): RadioOrigin? {
    val value = text?.substringAfter(':', "").orEmpty()
    if (value.isEmpty()) return null
    return when (text?.substringBefore(':')) {
        "song" -> RadioOrigin.OfSong(value)
        "album" -> RadioOrigin.OfAlbum(value)
        "artist" -> RadioOrigin.OfArtist(value)
        "genre" -> RadioOrigin.OfGenre(value)
        else -> null
    }
}

class RadioSeed(
    val origin: RadioOrigin,
    val genres: Map<String, Double>,
    val artists: Set<String>,
    val years: Set<Int>,
    val unnamed: Set<String>,
) {
    fun isOwn(song: Song): Boolean = when (origin) {
        is RadioOrigin.OfSong -> false
        is RadioOrigin.OfAlbum -> song.albumId == origin.id
        is RadioOrigin.OfArtist -> origin.name in song.artists
        is RadioOrigin.OfGenre -> origin.name in song.genres
    }
}

class RadioGroup(val songs: List<Song>, val left: Int)

// Spec 009, REQ-8 REQ-11
fun Library.seedOf(origin: RadioOrigin, unnamed: Set<String>): RadioSeed? {
    val songs = when (origin) {
        is RadioOrigin.OfSong -> listOfNotNull(song(origin.id))
        is RadioOrigin.OfAlbum -> album(origin.id)?.songs.orEmpty()
        is RadioOrigin.OfArtist -> artist(origin.name)?.songs.orEmpty()
        is RadioOrigin.OfGenre -> genre(origin.name)?.songs.orEmpty()
    }
    if (songs.isEmpty()) return null
    val genres = songs
        .flatMap { genreWeights(it).entries }
        .groupBy({ it.key }, { it.value })
        .mapValues { (_, weights) -> weights.sum() / songs.size }
    return RadioSeed(
        origin = origin,
        genres = if (origin is RadioOrigin.OfGenre) goingWith(origin.name, genres) else genres,
        artists = songs.flatMap { it.artists }.toSet() - unnamed,
        years = songs.mapNotNull { album(it.albumId)?.year }.toSet(),
        unnamed = unnamed,
    )
}

// Spec 033, REQ-3
private fun goingWith(genre: String, genres: Map<String, Double>): Map<String, Double> =
    genres.entries
        .filterNot { it.key == genre }
        .sortedByDescending { it.value }
        .take(GENRES_WITH_A_GENRE)
        .associate { it.key to it.value }

private fun Library.genreWeights(song: Song): Map<String, Double> =
    song.genres.distinct().withIndex().associate { (place, name) ->
        val rarity = ln(1 + tracks.size.toDouble() / (genre(name)?.songCount ?: 1))
        name to rarity * PLACE_WEIGHTS.getOrElse(place) { LATER_PLACE_WEIGHT }
    }

// Spec 009, REQ-8 REQ-9 REQ-11
fun Library.likenessOf(song: Song, seed: RadioSeed): Double? {
    val sharesArtist = song.artists.any { it in seed.artists }
    if (seed.genres.isEmpty()) return if (sharesArtist) 1.0 else null
    val weights = genreWeights(song)
    val shared = seed.genres.entries.sumOf { (name, weight) -> minOf(weight, weights[name] ?: 0.0) }
    val likeness = shared / seed.genres.values.sum() + if (sharesArtist) SHARED_ARTIST_BONUS else 0.0
    if (likeness < ENOUGH_LIKENESS) return null
    return likeness + yearBonus(album(song.albumId)?.year, seed.years)
}

private fun yearBonus(year: Int?, years: Set<Int>): Double {
    if (year == null) return 0.0
    val apart = years.minOfOrNull { abs(it - year) } ?: return 0.0
    return SAME_YEAR_BONUS * (FAR_YEARS - apart).coerceAtLeast(0) / FAR_YEARS
}

// Spec 009, REQ-4
fun radioIsDue(queueSize: Int, at: Int): Boolean = queueSize - 1 - at <= LEFT_TO_ADD

// Spec 009, REQ-1 REQ-2 REQ-3 REQ-11
fun Library.startRadio(seed: RadioSeed, folders: Set<String>, random: Random): List<Song> {
    val first = when (val origin = seed.origin) {
        is RadioOrigin.OfSong -> song(origin.id)?.takeIf { it.canSound(folders) }
        else -> tracks.filter { seed.isOwn(it) && it.canSound(folders) }.randomOrNull(random)
    } ?: return emptyList()
    val group = radioGroup(seed, listOf(first), folders, random).songs
    return if (group.isEmpty()) emptyList() else listOf(first) + group
}

// Spec 009, REQ-2 REQ-5 REQ-10 REQ-12
fun Library.radioGroup(
    seed: RadioSeed,
    queue: List<Song>,
    folders: Set<String>,
    random: Random,
    leftOut: Set<String> = emptySet(),
): RadioGroup {
    val queued = queue.mapTo(HashSet()) { it.id }
    val (own, others) = tracks.filter { it.canSound(folders) && it.path !in leftOut }.partition { seed.isOwn(it) }
    val ownCount = when (seed.origin) {
        is RadioOrigin.OfSong -> 0
        is RadioOrigin.OfAlbum -> minOf((own.size + 1) / 2, MOST_OWN_OF_ALBUM)
        is RadioOrigin.OfArtist -> OWN_OF_ARTIST.random(random)
        is RadioOrigin.OfGenre -> OWN_OF_GENRE.random(random)
    }
    val ownLeft = own.filterNot { it.id in queued }
    // Spec 033, REQ-4
    val taken = HashMap<String, Int>()
    val ownChosen = ownLeft.shuffled(random).let {
        if (seed.origin is RadioOrigin.OfGenre) withinArtistLimit(it, ownCount, seed.unnamed, taken) else it.take(ownCount)
    }
    val alike = others
        .filterNot { it.id in queued }
        .mapNotNull { song ->
            likenessOf(song, seed)?.let { song to it * random.nextDouble(LEAST_LUCK, MOST_LUCK) }
        }
        .sortedByDescending { it.second }
        .map { it.first }
    val chosen = ownChosen + withinArtistLimit(alike, GROUP_SIZE - ownChosen.size, seed.unnamed, taken)
    return RadioGroup(ordered(chosen, seed, queue.lastOrNull(), random), ownLeft.size + alike.size - chosen.size)
}

fun Song.canSound(folders: Set<String>): Boolean = available && folder in folders

private fun withinArtistLimit(
    songs: List<Song>,
    count: Int,
    unnamed: Set<String>,
    taken: MutableMap<String, Int>,
): List<Song> {
    return songs.asSequence()
        .filter { song ->
            val artists = song.artists.toSet() - unnamed
            val fits = artists.all { (taken[it] ?: 0) < MOST_PER_ARTIST }
            if (fits) artists.forEach { taken[it] = (taken[it] ?: 0) + 1 }
            fits
        }
        .take(count)
        .toList()
}

private class Placed(val song: Song, val marks: Set<String>)

private fun placed(song: Song, seed: RadioSeed): Placed {
    val artists = song.artists.toSet() - seed.unnamed
    // Spec 033, REQ-4
    val apart = seed.origin !is RadioOrigin.OfGenre && seed.isOwn(song)
    return Placed(song, if (apart) artists + OWN_MARK else artists)
}

// Spec 009, REQ-2 REQ-10
private fun ordered(songs: List<Song>, seed: RadioSeed, before: Song?, random: Random): List<Song> {
    val left = songs
        .map { placed(it, seed) }
        .groupBy { if (OWN_MARK in it.marks) OWN_MARK else it.marks.firstOrNull() ?: it.song.id }
        .values
        .flatMap { alike ->
            val start = random.nextDouble()
            alike.mapIndexed { index, placed -> placed to (index + start) / alike.size }
        }
        .sortedBy { it.second }
        .map { it.first }
        .toMutableList()
    val count = left.flatMap { it.marks }.groupingBy { it }.eachCount().toMutableMap()
    var last = before?.let { placed(it, seed).marks }.orEmpty()
    return List(left.size) {
        val apart = left.filter { placed -> placed.marks.none { it in last } }.ifEmpty { left }
        val next = apart.firstOrNull { placed -> placed.marks.any { count.getValue(it) * 2 > left.size } }
            ?: apart.first()
        left.remove(next)
        next.marks.forEach { count[it] = count.getValue(it) - 1 }
        last = next.marks
        next.song
    }
}
