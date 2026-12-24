package com.dientuki.blaster

import com.dientuki.blaster.tags.SongTags
import java.security.MessageDigest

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
    val coverHash: String?,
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
    coverHash = tags.cover?.let { coverHash(it.bytes) },
)

// Spec 006, REQ-7
private fun albumKey(tags: SongTags): AlbumKey? {
    val title = tags.album ?: return null
    val artists = tags.albumArtists.ifEmpty { if (tags.compilation) emptyList() else tags.artists.take(1) }
    return AlbumKey(title, artists)
}

// Spec 007, REQ-13 REQ-17
private fun coverHash(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
