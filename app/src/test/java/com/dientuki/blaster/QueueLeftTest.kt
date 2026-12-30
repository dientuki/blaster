// Defends against a total or an end time of the queue that is wrong and looks right.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NOW = 1_000_000L
private const val DAY_SECONDS = 24 * 60 * 60

class QueueLeftTest {
    private fun song(id: Int, seconds: Int? = 100, available: Boolean = true) =
        Song(id = "$id", title = "$id", artists = emptyList(), albumId = "a", seconds = seconds, available = available)

    private fun playing(
        queue: List<Song>,
        index: Int = 0,
        radio: Boolean = false,
        repeats: Boolean = false,
        missing: Int = 0,
        missingSeconds: Long = 0,
        albumBrought: Boolean = false,
    ) = NowPlaying(
        queue, index, true,
        radio = radio,
        repeats = repeats,
        missing = missing,
        missingSeconds = missingSeconds,
        albumBrought = albumBrought,
    )

    private fun ahead(nowPlaying: NowPlaying, toCome: List<Song> = emptyList()) =
        aheadOf(nowPlaying, toCome) { it.available }

    @Test
    fun `counts from the current song on, and of it only what is left`() {
        val ahead = ahead(playing(listOf(song(1), song(2), song(3)), index = 1))

        assertEquals(2, ahead.songs)
        assertEquals(160_000L, ahead.lengthMs(40_000))
        assertEquals(100_000L, ahead.lengthMs(400_000))
        assertEquals(QueueEnds.At(NOW + 160_000), ahead.endsAt(40_000, false, NOW))
    }

    @Test
    fun `a song with no length or that cannot sound counts as a song and adds nothing`() {
        val ahead = ahead(playing(listOf(song(1), song(2, seconds = null), song(3, available = false), song(4))))

        assertEquals(4, ahead.songs)
        assertEquals(200_000L, ahead.lengthMs(0))
    }

    @Test
    fun `songs still loading are counted from the start`() {
        val ahead = ahead(playing(listOf(song(1)), missing = 5_000, missingSeconds = 900))

        assertEquals(5_001, ahead.songs)
        assertEquals(1_000_000L, ahead.lengthMs(0))
    }

    @Test
    fun `on the last song with Repeat only that one is left`() {
        val ahead = ahead(playing(listOf(song(1), song(2)), index = 1, repeats = true))

        assertEquals(1, ahead.songs)
        assertEquals(100_000L, ahead.lengthMs(0))
    }

    @Test
    fun `an album still to come counts in the time and not in the total`() {
        val queue = listOf(song(1))
        val coming = ahead(playing(queue), listOf(song(7), song(8)))
        val there = ahead(playing(queue, albumBrought = true), listOf(song(7), song(8)))

        assertEquals(1, coming.songs)
        assertEquals(100_000L, coming.lengthMs(0))
        assertEquals(QueueEnds.At(NOW + 300_000), coming.endsAt(0, false, NOW))
        assertEquals(QueueEnds.At(NOW + 100_000), there.endsAt(0, false, NOW))
    }

    @Test
    fun `a radio, Repeat and Random album have no end`() {
        val queue = playing(listOf(song(1)))

        assertEquals(true, isEndless(playing(listOf(song(1)), radio = true), AfterQueue.Stop))
        assertEquals(true, isEndless(queue, AfterQueue.Repeat))
        assertEquals(true, isEndless(queue, AfterQueue.RandomAlbum))
        assertEquals(true, isEndless(queue, AfterQueue.Similar))
        assertEquals(false, isEndless(queue, AfterQueue.Stop))
        assertEquals(false, isEndless(queue, AfterQueue.Album))
        assertEquals(QueueEnds.Never, ahead(queue).endsAt(0, true, NOW))
    }

    @Test
    fun `more than a day left has no time`() {
        val ahead = ahead(playing(listOf(song(1, seconds = DAY_SECONDS + 1))))

        assertEquals(QueueEnds.TooFar, ahead.endsAt(0, false, NOW))
        assertEquals(QueueEnds.At(NOW + DAY_SECONDS * 1_000L), ahead.endsAt(1_000, false, NOW))
    }

    @Test
    fun `a length is said in hours and minutes, never as none`() {
        fun said(ms: Long) = lengthOf(ms).let { it.hours to it.minutes }

        assertEquals(0 to 1, said(0))
        assertEquals(0 to 43, said(43 * 60_000L + 10_000))
        assertEquals(1 to 0, said(59 * 60_000L + 40_000))
        assertEquals(16 to 5, said((16 * 60 + 5) * 60_000L))
    }
}
