package com.dientuki.blaster

import kotlin.math.pow

data class SongGain(val db: Double?, val fromAlbum: Boolean, val measured: Boolean = false)

// Spec 004, REQ-10
// Spec 020, REQ-4 REQ-6
fun gainOf(song: Song, albumInOrder: String?, measured: MeasuredGains = MeasuredGains()): SongGain {
    if (song.albumId == albumInOrder) {
        song.albumGainDb?.let { return SongGain(it, fromAlbum = true) }
        measured.albums[song.albumId]?.let { return SongGain(it, fromAlbum = true, measured = true) }
    }
    song.trackGainDb?.let { return SongGain(it, fromAlbum = false) }
    val own = measured.songs[song.id]
    return SongGain(own, fromAlbum = false, measured = own != null)
}

// Spec 010, REQ-1 REQ-2 REQ-3
// Spec 020, REQ-8
fun volumeFor(gainDb: Double?): Float =
    if (gainDb == null) 1f else 10.0.pow(gainDb / 20).coerceAtMost(1.0).toFloat()
