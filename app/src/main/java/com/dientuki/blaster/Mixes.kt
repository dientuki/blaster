package com.dientuki.blaster

import com.dientuki.blaster.tags.onId3List
import java.io.Serializable
import kotlin.random.Random

private const val LONGEST = 50
private const val SHORTEST = 10
private const val MOST_PER_ALBUM = 5
private const val ARTIST_SONGS = 5
private const val ARTISTS_TOGETHER = 2
private const val LAST_HEARD = 30
private const val NOT_HEARD_TIMES = 2
private const val ON_REPEAT_TIMES = 3

private const val HOUR_MS = 60L * 60 * 1_000
private const val LATELY_MS = 12 * HOUR_MS
private const val RENEWAL_MS = 12 * HOUR_MS
private const val ON_REPEAT_MS = 30 * 24 * HOUR_MS
private const val NOT_HEARD_MS = 90 * 24 * HOUR_MS

// Spec 002, REQ-58
enum class MixKind {
    BecauseYouPlayed, NeverPlayed, Genre, Decade, ArtistOfTheDay, Together, NotHeard, OnRepeat,
}

data class Mix(val kind: MixKind, val songs: List<String>, val name: String = "", val decade: Int = 0) : Serializable

data class MixSet(val madeAt: Long, val day: Long, val mixes: List<Mix>) : Serializable

data class DailyArtist(val name: String, val day: Long)

class MixSources(
    val listened: Listened?,
    val folders: Set<String>,
    val unnamed: Set<String>,
    val artist: DailyArtist?,
    val now: Long,
    val day: Long,
    val random: Random,
    val anotherArtist: Boolean = false,
)

class MadeMixes(val mixes: List<Mix>, val artist: DailyArtist?)

// Spec 016, REQ-1 REQ-3 REQ-5 REQ-6 REQ-7 REQ-8 REQ-10 REQ-11 REQ-12 REQ-13 NFR-6
fun Library.makeMixes(kinds: Set<MixKind>, from: MixSources): MadeMixes {
    val playable = tracks.filter { it.canBeMixed(from) }
    val byPath = playable.associateBy { it.path }
    var artist = from.artist
    val mixes = kinds.sorted().mapNotNull { kind ->
        when (kind) {
            MixKind.BecauseYouPlayed -> from.listened?.let { becauseYouPlayed(it, from) }
            MixKind.NeverPlayed -> from.listened?.let { mixOf(kind, neverPlayed(playable, it, from.random)) }
            MixKind.Genre -> genreMix(from)
            MixKind.Decade -> decadeMix(playable, from.random)
            MixKind.ArtistOfTheDay -> artistOfTheDay(from)?.let { (mix, chosen) ->
                artist = chosen
                mix
            }
            MixKind.Together -> mixOf(kind, together(playable, from))
            MixKind.NotHeard -> from.listened?.let { mixOf(kind, notHeard(byPath, it, from)) }
            MixKind.OnRepeat -> from.listened?.let { mixOf(kind, onRepeat(byPath, it, from.now)) }
        }
    }
    return MadeMixes(mixes, artist)
}

// Spec 016, REQ-2; Spec 039, REQ-3
fun MixSet?.stillGood(now: Long, day: Long, entering: Boolean, refresh: Boolean = false): MixSet? = when {
    refresh -> null
    this == null || !entering -> this
    now - madeAt >= RENEWAL_MS || now < madeAt -> null
    day != this.day -> copy(day = day, mixes = mixes.filter { it.kind != MixKind.ArtistOfTheDay })
    else -> this
}

// Spec 016, REQ-2; Spec 039, REQ-3
fun MixSet?.joined(made: List<Mix>, now: Long, day: Long): MixSet {
    val all = ArrayList((this?.mixes.orEmpty() + made).sortedBy { it.kind })
    return MixSet(this?.madeAt ?: now, this?.day ?: day, all)
}

// Spec 016, REQ-3 NFR-3
fun Library.shownSongs(mix: Mix): List<Song> =
    mix.songs.mapNotNull(::song).filter { it.available }.takeIf { it.size >= SHORTEST }.orEmpty()

private fun Song.canBeMixed(from: MixSources): Boolean = available && folder in from.folders

private fun mixOf(kind: MixKind, songs: List<Song>, name: String = "", decade: Int = 0): Mix? {
    val ids = songs.map { it.id }.distinct().take(LONGEST)
    return if (ids.size < SHORTEST) null else Mix(kind, ArrayList(ids), name, decade)
}

private fun Library.genreMix(from: MixSources): Mix? {
    val (name, songs) = genres
        .filter { onId3List(it.name) }
        .map { genre -> genre.name to genre.songs.filter { it.canBeMixed(from) } }
        .filter { it.second.size >= SHORTEST }
        .randomOrNull(from.random) ?: return null
    return mixOf(MixKind.Genre, songs.shuffled(from.random), name)
}

private fun Library.decadeMix(playable: List<Song>, random: Random): Mix? {
    val (decade, songs) = playable
        .groupBy { song -> album(song.albumId)?.year?.let { it / 10 * 10 } }
        .entries
        .filter { it.key != null && it.value.size >= SHORTEST }
        .randomOrNull(random) ?: return null
    return mixOf(MixKind.Decade, songs.shuffled(random), decade = decade ?: return null)
}

private fun together(playable: List<Song>, from: MixSources): List<Song> =
    playable.filter { (it.artists.toSet() - from.unnamed).size >= ARTISTS_TOGETHER }.shuffled(from.random)

private fun Library.neverPlayed(playable: List<Song>, listened: Listened, random: Random): List<Song> {
    val heardAlbums = listened.songs.mapNotNullTo(HashSet()) { songAt(it.path)?.albumId }
    return playable
        .filter { it.albumId !in heardAlbums }
        .shuffled(random)
        .groupBy { it.albumId }
        .values
        .flatMap { it.take(MOST_PER_ALBUM) }
        .shuffled(random)
}

private fun notHeard(byPath: Map<String, Song>, listened: Listened, from: MixSources): List<Song> =
    listened.songs
        .filter { it.times >= NOT_HEARD_TIMES && it.latest <= from.now - NOT_HEARD_MS }
        .mapNotNull { byPath[it.path] }
        .shuffled(from.random)

private fun onRepeat(byPath: Map<String, Song>, listened: Listened, now: Long): List<Song> =
    listened.recent
        .filter { it.at >= now - ON_REPEAT_MS }
        .groupBy({ it.path }, { it.at })
        .filterValues { it.size >= ON_REPEAT_TIMES }
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, List<Long>>> { it.value.size }.thenByDescending { it.value.max() })
        .mapNotNull { byPath[it.key] }

private fun Library.radioOf(origin: RadioOrigin, from: MixSources): List<Song> =
    seedOf(origin, from.unnamed)?.let { startRadio(it, from.folders, from.random) }.orEmpty()

private fun Library.becauseYouPlayed(listened: Listened, from: MixSources): Mix? {
    val lately = listened.recent.filter { it.at >= from.now - LATELY_MS }.map { it.path }.distinct()
    val before = listened.songs.sortedByDescending { it.latest }.take(LAST_HEARD).map { it.path }
    return sequenceOf(lately, before)
        .flatMap { it.shuffled(from.random) }
        .distinct()
        .mapNotNull(::songAt)
        .mapNotNull { mixOf(MixKind.BecauseYouPlayed, radioOf(RadioOrigin.OfSong(it.id), from), name = it.title) }
        .firstOrNull()
}

private fun Library.artistOfTheDay(from: MixSources): Pair<Mix, DailyArtist>? {
    fun of(name: String) = mixOf(MixKind.ArtistOfTheDay, radioOf(RadioOrigin.OfArtist(name), from))
        ?.let { it to DailyArtist(name, from.day) }

    val kept = from.artist
    // Spec 039, REQ-4
    if (!from.anotherArtist && kept != null && kept.day == from.day && artist(kept.name) != null) return of(kept.name)
    return artists
        .filter { artist -> artist.name !in from.unnamed && artist.songs.count { it.canBeMixed(from) } >= ARTIST_SONGS }
        .map { it.name }
        .shuffled(from.random)
        .sortedBy { it == kept?.name }
        .asSequence()
        .mapNotNull(::of)
        .firstOrNull()
}
