package com.dientuki.blaster

import kotlin.math.pow

data class SongGain(val db: Double?, val fromAlbum: Boolean)

// Spec 020, REQ-4 REQ-6
fun gainOf(song: Song, albumInOrder: String?): SongGain {
    val album = song.albumGainDb?.takeIf { song.albumId == albumInOrder }
    return SongGain(album ?: song.trackGainDb, fromAlbum = album != null)
}

// Spec 010, REQ-1 REQ-2 REQ-3
// Spec 020, REQ-8
fun volumeFor(gainDb: Double?): Float =
    if (gainDb == null) 1f else 10.0.pow(gainDb / 20).coerceAtMost(1.0).toFloat()
