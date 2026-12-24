package com.dientuki.blaster

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class Song(
    val id: String,
    val title: String,
    val artists: List<String>,
    val seconds: Int,
    val disc: Int = 1,
)

data class Album(
    val title: String,
    val artist: String,
    val year: Int,
    val genres: List<String>,
    val cover: Int,
    val songs: List<Song>,
)

data class Group(
    val name: String,
    val albums: List<Album>,
    val songCount: Int,
) {
    val cover: Int get() = albums.first().cover
}

data class Playlist(val name: String, val songCount: Int, val madeHere: Boolean = false)

data class Folder(val name: String, val location: String, val songCount: Int, val connected: Boolean)

// Spec 002, REQ-6 REQ-10
class Library(
    source: List<Album>,
    val playlists: List<Playlist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val pastSongs: List<Song> = emptyList(),
) {
    private val collator = Collator.getInstance(Locale.ROOT)
    private val albumsBySong = source.flatMap { album -> album.songs.map { it.id to album } }.toMap()

    val openingAlbum: Album = source.first()
    val albums: List<Album> = source.sortedByName { it.title }
    val tracks: List<Song> = source.flatMap { it.songs }.sortedByName { it.title }

    val artists: List<Group> = groups { _, song -> song.artists }
    val genres: List<Group> = groups { album, _ -> album.genres }

    fun album(title: String): Album = albums.first { it.title == title }

    fun artist(name: String): Group = artists.first { it.name == name }

    fun genre(name: String): Group = genres.first { it.name == name }

    fun tracksOf(genre: Group): List<Song> = tracks.filter { albumOf(it) in genre.albums }

    fun albumOf(song: Song): Album = albumsBySong.getValue(song.id)

    fun song(id: String): Song = albumsBySong.getValue(id).songs.first { it.id == id }

    private fun groups(namesOf: (Album, Song) -> List<String>): List<Group> =
        albums
            .flatMap { album ->
                album.songs.flatMap { song -> namesOf(album, song).map { name -> name to album } }
            }
            .groupBy({ it.first }, { it.second })
            .map { (name, albumPerSong) -> Group(name, albumPerSong.distinct(), albumPerSong.size) }
            .sortedByName { it.name }

    private fun <T> List<T>.sortedByName(name: (T) -> String): List<T> =
        sortedWith { first, second -> collator.compare(name(first), name(second)) }
}

fun <T> List<T>.byInitial(name: (T) -> String): Map<String, List<T>> =
    groupBy { Normalizer.normalize(name(it), Normalizer.Form.NFD).take(1).uppercase(Locale.ROOT) }
