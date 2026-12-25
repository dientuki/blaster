package com.dientuki.blaster

data class NowPlaying(
    val queue: List<Song>,
    val index: Int,
    val playing: Boolean,
    val shuffled: Boolean = false,
    val fromPlaylist: Boolean = false,
    val radio: Boolean = false,
) {
    val song: Song get() = queue[index]

    // Spec 002, REQ-29
    // Spec 015, REQ-10
    // Spec 009, REQ-7
    val canShuffle: Boolean
        get() = !radio && (fromPlaylist || queue.size > 1 && queue.all { it.albumId == song.albumId })
}

// Spec 007, REQ-10
// Spec 015, REQ-9
fun playableOf(songs: List<Song>): List<Song> = songs.filter { it.available }

// Spec 002, REQ-51
fun orderWith(order: List<Int>, at: Int, count: Int, after: Int?): List<Int> {
    val moved: (Int) -> Int = { if (it >= at) it + count else it }
    val kept = order.map(moved)
    val place = if (after == null) kept.size else kept.indexOf(moved(after)) + 1
    return kept.take(place) + (at until at + count) + kept.drop(place)
}
