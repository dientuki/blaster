// Defends against shuffle offered or refused for the wrong queue, and against a song that cannot be
// played getting into one.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingTest {
    // Spec 034, REQ-2
    @Test
    fun `allows shuffle for any queue of two songs or more`() {
        assertTrue(queueOf(listOf(song("a", album = "1"), song("b", album = "2"))).canShuffle)
        assertFalse(queueOf(listOf(song("a"))).canShuffle)
    }

    // Spec 009, AC-10
    @Test
    fun `offers no shuffle during a radio`() {
        assertFalse(queueOf(listOf(song("a"), song("b")), radio = true).canShuffle)
    }

    // Spec 034, REQ-6
    @Test
    fun `lists from the first song what follows the last one of a queue that repeats`() {
        val songs = listOf(song("a"), song("b"), song("c"))

        assertEquals(listOf(2), queueOf(songs, at = 1, repeats = true).upNext)
        assertEquals(listOf(0, 1), queueOf(songs, at = 2, repeats = true).upNext)
        assertEquals(emptyList<Int>(), queueOf(songs, at = 2).upNext)
    }

    // Spec 015, AC-10
    @Test
    fun `leaves an unavailable song out of a queue and keeps the order`() {
        val songs = listOf(song("c"), song("gone", available = false), song("a"))

        assertEquals(listOf("c", "a"), playableOf(songs).map { it.id })
    }

    private fun queueOf(songs: List<Song>, radio: Boolean = false, at: Int = 0, repeats: Boolean = false) =
        NowPlaying(songs, index = at, playing = true, radio = radio, repeats = repeats)

    private fun song(id: String, album: String = "1", available: Boolean = true) =
        Song(id = id, title = id, artists = listOf("Nina"), albumId = album, available = available)
}
