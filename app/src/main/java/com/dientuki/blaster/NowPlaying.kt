package com.dientuki.blaster

data class NowPlaying(
    val queue: List<Song>,
    val index: Int,
    val playing: Boolean,
    val shuffled: Boolean = false,
    val radio: Boolean = false,
    // Spec 034, REQ-10 REQ-11
    val order: List<Int> = queue.indices.toList(),
    val repeats: Boolean = false,
    // Spec 044, REQ-9
    val name: QueueName? = null,
    // Spec 044, NFR-3
    val missing: Int = 0,
    val missingSeconds: Long = 0,
    val albumBrought: Boolean = false,
) {
    val song: Song get() = queue[index]

    // Spec 002, REQ-29
    // Spec 015, REQ-10
    // Spec 009, REQ-7
    // Spec 034, REQ-2
    val canShuffle: Boolean
        get() = !radio && queue.size > 1

    // Spec 034, REQ-6
    val upNext: List<Int>
        get() = (index + 1 until queue.size).toList().ifEmpty { if (repeats) (0 until index).toList() else emptyList() }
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
