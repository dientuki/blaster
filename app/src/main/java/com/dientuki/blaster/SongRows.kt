package com.dientuki.blaster

import com.dientuki.blaster.tags.SongTags

data class AlbumKey(val title: String, val artists: List<String>)

data class SongRow(
    val title: String?,
    val artists: List<String>,
    val genres: List<String>,
    val album: AlbumKey?,
    val track: Int?,
    val disc: Int?,
    val year: Int?,
    val compilation: Boolean,
    val durationMs: Long?,
    val trackGainDb: Double?,
    val albumGainDb: Double?,
)

// Spec 006, REQ-5 REQ-6
fun songRow(tags: SongTags, durationMs: Long?) = SongRow(
    title = tags.title,
    artists = tags.artists,
    genres = tags.genres,
    album = albumKey(tags),
    track = tags.track,
    disc = tags.disc,
    year = tags.year,
    compilation = tags.compilation,
    durationMs = durationMs,
    trackGainDb = tags.trackGainDb,
    albumGainDb = tags.albumGainDb,
)

// Spec 006, REQ-7
private fun albumKey(tags: SongTags): AlbumKey? {
    val title = tags.album ?: return null
    val artists = tags.albumArtists.ifEmpty { if (tags.compilation) emptyList() else tags.artists.take(1) }
    return AlbumKey(title, artists)
}
