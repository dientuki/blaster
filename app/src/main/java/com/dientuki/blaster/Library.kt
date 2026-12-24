package com.dientuki.blaster

import java.io.File
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class Song(
    val id: String,
    val title: String,
    val artists: List<String>,
    val seconds: Int? = null,
    val albumId: String = "",
    val genres: List<String> = emptyList(),
    val folder: String = "",
    val path: String = "",
    val disc: Int = 1,
    val track: Int? = null,
    val trackGainDb: Double? = null,
    val cover: File? = null,
    val available: Boolean = true,
)

data class Album(
    val id: String,
    val title: String,
    val artists: List<String>,
    val year: Int?,
    val genres: List<String>,
    val cover: File?,
    val songs: List<Song>,
) {
    // Spec 007, REQ-7
    val available: Boolean = songs.any { it.available }
}

data class Group(
    val name: String,
    val albums: List<Album>,
    val songs: List<Song>,
    val cover: File?,
) {
    val available: Boolean = songs.any { it.available }
    val songCount: Int get() = songs.size

    // Spec 002, REQ-55
    val inAlbumOrder: List<Song>
        get() {
            val own = songs.mapTo(HashSet()) { it.id }
            return albums.flatMap { it.songs }.filter { it.id in own }
        }
}

data class Playlist(val name: String, val songCount: Int, val madeHere: Boolean = false)

// Spec 002, REQ-6 REQ-10
class Library(source: List<Album>, removed: List<Song> = emptyList()) {
    private val collator = Collator.getInstance(Locale.ROOT)

    val albums: List<Album> = source.sortedByName { it.title }
    val tracks: List<Song> = source.flatMap { it.songs }.sortedByName { it.title }

    // Spec 007, REQ-1
    val artists: List<Group> = groups({ it.artists }, ::ownNewestFirst)
    val genres: List<Group> = groups({ it.genres }) { _, albums -> albums }

    private val albumsById = albums.associateBy { it.id }
    private val songsById = tracks.associateBy { it.id }
    private val artistsByName = artists.associateBy { it.name }
    private val genresByName = genres.associateBy { it.name }
    private val songsByPath = (removed + tracks).associateBy { it.path }

    fun album(id: String): Album? = albumsById[id]

    fun artist(name: String): Group? = artistsByName[name]

    fun genre(name: String): Group? = genresByName[name]

    fun song(id: String): Song? = songsById[id]

    // Spec 015, REQ-12
    fun songAt(path: String): Song? = songsByPath[path]

    // Spec 002, REQ-6
    private fun ownNewestFirst(artist: String, albums: List<Album>): List<Album> =
        albums.sortedWith(compareByDescending<Album> { artist in it.artists }.thenByDescending { it.year ?: 0 })

    private fun groups(
        namesOf: (Song) -> List<String>,
        coverOrder: (String, List<Album>) -> List<Album>,
    ): List<Group> =
        albums
            .flatMap { album ->
                album.songs.flatMap { song -> namesOf(song).distinct().map { name -> Triple(name, album, song) } }
            }
            .groupBy { it.first }
            .map { (name, entries) ->
                val albums = entries.map { it.second }.distinctBy { it.id }
                Group(
                    name = name,
                    albums = albums,
                    songs = entries.map { it.third }.sortedByName { it.title },
                    cover = coverOrder(name, albums).firstNotNullOfOrNull { it.cover },
                )
            }
            .sortedByName { it.name }

    private fun <T> List<T>.sortedByName(name: (T) -> String): List<T> =
        sortedWith { first, second -> collator.compare(name(first), name(second)) }
}

private const val NOT_A_LETTER = "#"

// Spec 002, REQ-46
fun <T> List<T>.byInitial(name: (T) -> String): Map<String, List<T>> {
    val sections = groupBy { initialOf(name(it)) }
    return sections.filterKeys { it == NOT_A_LETTER } + sections.filterKeys { it != NOT_A_LETTER }
}

// Spec 002, REQ-50
fun <T> Map<out String?, List<T>>.initialAt(item: Int, name: (T) -> String): String {
    var left = item
    for ((heading, entries) in this) {
        if (left <= entries.size) {
            return heading ?: entries.getOrNull((left - 1).coerceAtLeast(0))?.let { initialOf(name(it)) }.orEmpty()
        }
        left -= entries.size + 1
    }
    return ""
}

private fun initialOf(name: String): String {
    val first = Normalizer.normalize(name, Normalizer.Form.NFD).firstOrNull()
    return if (first?.isLetter() == true) first.toString().uppercase(Locale.ROOT) else NOT_A_LETTER
}
