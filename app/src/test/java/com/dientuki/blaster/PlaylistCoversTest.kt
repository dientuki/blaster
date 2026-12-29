// Defends against a cover repeated, missing or out of order in the cover of a playlist, with no error anywhere.
package com.dientuki.blaster

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistCoversTest {
    private fun song(cover: String?, available: Boolean = true, look: String? = null, album: String = "") =
        Song(
            id = cover.orEmpty(),
            title = "",
            artists = emptyList(),
            albumId = album,
            cover = cover?.let(::File),
            look = look,
            available = available,
        )

    private fun covers(vararg songs: Song?) = firstCovers(songs.asSequence()).map { it.name }

    // Spec 036, AC-9
    @Test
    fun `takes the first four in the order of the songs`() {
        assertEquals(
            listOf("e", "a", "d", "b"),
            covers(song("e"), song("a"), song("d"), song("b"), song("c")),
        )
    }

    // Spec 036, AC-3 AC-9
    @Test
    fun `takes a picture once, of one album or of several`() {
        val album = song("a")

        assertEquals(listOf("a", "b"), covers(album, album, song("b"), song("a")))
    }

    // Spec 036, AC-21
    @Test
    fun `takes once two files that look the same`() {
        assertEquals(
            listOf("small", "b"),
            covers(song("small", look = "big"), song("big", look = "big"), song("b", look = "b")),
        )
    }

    // Spec 036, AC-22
    @Test
    fun `takes one cover of an album, whatever its other songs carry`() {
        assertEquals(
            listOf("a", "c"),
            covers(song("a", album = "1"), song("b", album = "1"), song("c", album = "2")),
        )
    }

    // Spec 036, AC-22
    @Test
    fun `does not take songs with no album as one album`() {
        val none = "${NO_ALBUM_PREFIX}Artist"

        assertEquals(listOf("a", "b"), covers(song("a", album = none), song("b", album = none)))
    }

    // Spec 036, AC-9
    @Test
    fun `finds a new picture far down the playlist`() {
        val songs = Array<Song?>(500) { song("a") } + song("b")

        assertEquals(listOf("a", "b"), covers(*songs))
    }

    // Spec 036, AC-9
    @Test
    fun `passes over songs with no cover and songs the library does not know`() {
        assertEquals(listOf("a", "b"), covers(song(null), song("a"), null, song(null), song("b")))
    }

    // Spec 036, AC-6 AC-9
    @Test
    fun `takes the cover of a song that cannot be played`() {
        assertEquals(listOf("a", "b"), covers(song("a", available = false), song("b")))
    }

    // Spec 036, AC-7 AC-9
    @Test
    fun `gives none when no song has one`() {
        assertEquals(emptyList<String>(), covers(song(null), null))
        assertEquals(emptyList<String>(), covers())
    }
}
