package com.dientuki.blaster

import java.io.File

// Spec 007, REQ-1
class ScannedSong(
    val id: Long,
    val row: SongRow,
    val file: ScanFile,
    val albumId: Long?,
    val found: Boolean,
    val added: Long = 0,
    val firstModified: Long = file.modified,
)

class UnknownNames(
    val artist: String,
    val album: String,
    val variousArtists: String,
    val unknownArtists: Set<String> = setOf(artist),
)

const val NO_ALBUM_PREFIX = "none:"

private class Entry(val song: Song, val source: ScannedSong)

private val albumOrder = compareBy<Entry>({ it.song.disc }, { it.song.track ?: Int.MAX_VALUE }, { it.song.title })

// Spec 007, REQ-2 REQ-3 REQ-4 REQ-5 REQ-7 REQ-8 REQ-13
// Spec 015, REQ-12
fun buildLibrary(
    songs: List<ScannedSong>,
    folders: Map<String, Boolean>,
    names: UnknownNames,
    coverFile: (String) -> File,
    looks: Map<String, String> = emptyMap(),
): Library {
    val (listed, removed) = songs.partition { it.file.folder in folders }
    fun albumsOf(scanned: List<ScannedSong>): List<Album> =
        scanned
            .map { Entry(songOf(it, it.found && folders[it.file.folder] == true, names, coverFile, looks), it) }
            .groupBy { it.song.albumId }
            .map { (id, members) -> albumOf(id, members.sortedWith(albumOrder), names) }
    return Library(
        source = albumsOf(listed),
        removed = albumsOf(removed).flatMap { it.songs },
        unknownArtists = names.unknownArtists,
    )
}

private fun songOf(
    scanned: ScannedSong,
    available: Boolean,
    names: UnknownNames,
    coverFile: (String) -> File,
    looks: Map<String, String>,
): Song {
    val row = scanned.row
    val artists = row.artists.ifEmpty { listOf(names.artist) }
    return Song(
        id = scanned.id.toString(),
        title = row.title ?: fileName(scanned.file.path),
        artists = artists,
        seconds = row.durationMs?.let { (it / 1000).toInt() },
        albumId = scanned.albumId?.toString() ?: "$NO_ALBUM_PREFIX${row.artists.firstOrNull().orEmpty()}",
        genres = row.genres,
        folder = scanned.file.folder,
        path = scanned.file.path,
        disc = row.disc ?: 1,
        track = row.track,
        trackGainDb = row.trackGainDb,
        cover = row.coverHash?.let(coverFile),
        look = row.coverHash?.let(looks::get),
        available = available,
        added = scanned.added,
        modified = scanned.file.modified,
        firstModified = scanned.firstModified,
        found = scanned.found,
    )
}

private fun albumOf(id: String, members: List<Entry>, names: UnknownNames): Album {
    val key = members.first().source.row.album
    val cover = members.firstNotNullOfOrNull { it.song.cover }
    // Spec 020, REQ-4 REQ-5
    val levelled = key != null && members.all { it.source.row.albumGainDb != null }
    val songs = members.map {
        it.song.copy(cover = it.song.cover ?: cover, albumGainDb = it.source.row.albumGainDb.takeIf { levelled })
    }
    val artists = when {
        key == null -> listOf(songs.first().artists.first())
        key.artists.isNotEmpty() -> key.artists
        members.any { it.source.row.compilation } -> listOf(names.variousArtists)
        else -> listOf(names.artist)
    }
    // Spec 019, REQ-5 REQ-6
    val newest = members.map { it.source }.maxWith(compareBy({ it.added }, { it.firstModified }))
    return Album(
        id = id,
        title = key?.title ?: names.album,
        artists = artists,
        // Spec 047, REQ-4
        year = members.firstNotNullOfOrNull { entry -> entry.source.row.year?.takeIf { it > 0 } },
        genres = songs.flatMap { it.genres }.distinct(),
        cover = cover,
        songs = songs,
        added = newest.added,
        firstModified = newest.firstModified,
    )
}

fun fileName(path: String): String =
    path.substringAfterLast('/').substringAfterLast(':').substringBeforeLast('.')
