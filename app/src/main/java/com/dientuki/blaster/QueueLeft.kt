package com.dientuki.blaster

import kotlin.math.roundToInt

private const val MS_PER_MINUTE = 60_000L
private const val MINUTES_PER_HOUR = 60
private const val MOST_MS_WITH_A_TIME = 24 * 60 * MS_PER_MINUTE

// Spec 044, REQ-6 REQ-7 REQ-8
class Ahead(
    val songs: Int,
    private val currentMs: Long,
    private val followingMs: Long,
    private val toComeMs: Long,
) {
    fun lengthMs(positionMs: Long): Long = (currentMs - positionMs).coerceAtLeast(0) + followingMs

    fun endsAt(positionMs: Long, endless: Boolean, now: Long): QueueEnds {
        val left = lengthMs(positionMs) + toComeMs
        return when {
            endless -> QueueEnds.Never
            left > MOST_MS_WITH_A_TIME -> QueueEnds.TooFar
            else -> QueueEnds.At(now + left)
        }
    }
}

sealed interface QueueEnds {
    data class At(val time: Long) : QueueEnds
    data object Never : QueueEnds
    data object TooFar : QueueEnds
}

fun aheadOf(nowPlaying: NowPlaying, toCome: List<Song>, playable: (Song) -> Boolean): Ahead {
    fun lengthOf(song: Song) = song.seconds?.takeIf { playable(song) }?.let { it * 1_000L } ?: 0L
    val following = nowPlaying.queue.subList(nowPlaying.index + 1, nowPlaying.queue.size)
    return Ahead(
        songs = following.size + 1 + nowPlaying.missing,
        currentMs = lengthOf(nowPlaying.song),
        followingMs = following.sumOf(::lengthOf) + nowPlaying.missingSeconds * 1_000,
        toComeMs = if (nowPlaying.albumBrought) 0 else toCome.sumOf(::lengthOf),
    )
}

fun isEndless(nowPlaying: NowPlaying, atEnd: AfterQueue): Boolean =
    nowPlaying.radio || atEnd == AfterQueue.Repeat || atEnd == AfterQueue.RandomAlbum || atEnd == AfterQueue.Similar

class Length(val hours: Int, val minutes: Int)

fun lengthOf(ms: Long): Length {
    val minutes = (ms.toDouble() / MS_PER_MINUTE).roundToInt().coerceAtLeast(1)
    return Length(minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
}

// Spec 044, REQ-7
fun Library.albumToCome(last: Song): List<Song> =
    albumOfLast(last, album(last.albumId)?.songs.orEmpty().mapTo(HashSet()) { it.folder })
