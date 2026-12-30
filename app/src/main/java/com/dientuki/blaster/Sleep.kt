package com.dientuki.blaster

private const val MINUTE_MS = 60_000L

// Spec 041, REQ-1
val SLEEP_MINUTES = listOf(15, 30, 45, 60)

sealed interface Sleep {
    data class Until(val minutes: Int, val at: Long) : Sleep
    data object SongEnd : Sleep
    data object QueueEnd : Sleep
}

sealed interface SleepLeft {
    data class Minutes(val count: Int) : SleepLeft
    data class Songs(val count: Int) : SleepLeft
    data object ThisSong : SleepLeft
}

fun sleepFor(minutes: Int, now: Long) = Sleep.Until(minutes, now + minutes * MINUTE_MS)

// Spec 041, REQ-6
fun sleepLeft(sleep: Sleep?, now: Long, playing: NowPlaying?): SleepLeft? = when (sleep) {
    null -> null
    is Sleep.Until ->
        if (now >= sleep.at) null else SleepLeft.Minutes(((sleep.at - now + MINUTE_MS - 1) / MINUTE_MS).toInt())
    Sleep.SongEnd -> SleepLeft.ThisSong
    Sleep.QueueEnd -> playing?.takeIf { it.index >= 0 }?.let {
        val songs = it.queue.size - it.index
        if (songs > 1) SleepLeft.Songs(songs) else SleepLeft.ThisSong
    }
}

fun untilNextMinute(sleep: Sleep.Until, now: Long): Long = (sleep.at - now - 1) % MINUTE_MS + 1
