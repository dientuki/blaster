// Defends against shuffle offered or refused for the wrong queue, and against a song that cannot be
// played getting into one.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingTest {
    // Spec 015, REQ-10
    @Test
    fun `allows shuffle for a playlist or an album, not for songs of several albums`() {
        val mixed = listOf(song("a", album = "1"), song("b", album = "2"))

        assertTrue(queueOf(mixed, fromPlaylist = true).canShuffle)
        assertTrue(queueOf(listOf(song("a")), fromPlaylist = true).canShuffle)
        assertTrue(queueOf(listOf(song("a"), song("b"))).canShuffle)
        assertFalse(queueOf(mixed).canShuffle)
    }

    // Spec 009, AC-10
    @Test
    fun `offers no shuffle during a radio, also when all its songs share an album`() {
        assertFalse(queueOf(listOf(song("a"), song("b")), radio = true).canShuffle)
    }

    // Spec 015, AC-10
    @Test
    fun `leaves an unavailable song out of a queue and keeps the order`() {
        val songs = listOf(song("c"), song("gone", available = false), song("a"))

        assertEquals(listOf("c", "a"), playableOf(songs).map { it.id })
    }

    private fun queueOf(songs: List<Song>, fromPlaylist: Boolean = false, radio: Boolean = false) =
        NowPlaying(songs, index = 0, playing = true, fromPlaylist = fromPlaylist, radio = radio)

    private fun song(id: String, album: String = "1", available: Boolean = true) =
        Song(id = id, title = id, artists = listOf("Nina"), albumId = album, available = available)
}
