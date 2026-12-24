package com.dientuki.blaster

data class NowPlaying(
    val queue: List<Song>,
    val index: Int,
    val playing: Boolean,
    val shuffled: Boolean = false,
) {
    val song: Song get() = queue[index]
}
