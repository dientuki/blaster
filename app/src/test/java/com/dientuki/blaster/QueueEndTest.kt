// Defends against a queue that goes on with the wrong album, or with songs that cannot be played.
package com.dientuki.blaster

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val HERE = "content://phone"
private const val AWAY = "content://card"

class QueueEndTest {
    private val first = track("1", "a")
    private val second = track("2", "a")
    private val other = track("3", "b")
    private val third = track("4", "c")
    private val gone = track("5", "d", available = false)
    private val carded = track("6", "e", folder = AWAY)
    private val loose = track("7", "${NO_ALBUM_PREFIX}Nina")

    private fun track(id: String, albumId: String, folder: String = HERE, available: Boolean = true) =
        Song(
            id = id,
            title = "title $id",
            artists = listOf("Nina"),
            albumId = albumId,
            folder = folder,
            path = "primary:Music/$id.opus",
            available = available,
        )

    private fun libraryOf(vararg songs: Song) = Library(
        songs.groupBy { it.albumId }.map { (id, members) ->
            Album(id, "album $id", listOf("Nina"), null, emptyList(), null, members)
        },
    )

    private val folders = setOf(HERE)

    private fun Library.drawn(last: Song, remembered: String? = null, seed: Int = 1) =
        albumAtRandom(last, folders, remembered, Random(seed))?.id

    // Spec 034, REQ-3 NFR-3
    @Test
    fun `brings the album of the last song whole, without what cannot be played`() {
        val missing = track("8", "a", available = false)
        val library = libraryOf(first, second, missing, gone, carded)

        assertEquals(listOf(first, second), library.albumOfLast(second, folders))
        assertEquals(emptyList<Song>(), library.albumOfLast(gone, folders))
        assertEquals(emptyList<Song>(), library.albumOfLast(carded, folders))
    }

    // Spec 034, AC-11
    @Test
    fun `brings nothing for a song with no album`() {
        assertEquals(emptyList<Song>(), libraryOf(loose).albumOfLast(loose, folders))
    }

    // Spec 034, REQ-4 NFR-3
    @Test
    fun `draws another album with songs to play`() {
        val library = libraryOf(first, other, third, gone, carded, loose)

        val drawn = (1..50).map { library.drawn(first, seed = it) }.toSet()

        assertEquals(setOf("b", "c"), drawn)
    }

    // Spec 034, REQ-4
    @Test
    fun `draws the album of the last song only when there is no other`() {
        assertEquals("a", libraryOf(first, second, gone, loose).drawn(first))
        assertNull(libraryOf(gone, carded, loose).drawn(first))
    }

    // Spec 034, REQ-7
    @Test
    fun `keeps the album drawn before while it can be played`() {
        val library = libraryOf(first, other, third, gone)

        assertEquals("c", library.drawn(first, remembered = "c"))
        assertEquals("b", library.drawn(third, remembered = "b"))
        assertNotEquals("d", library.drawn(first, remembered = "d"))
        assertNotEquals("c", library.drawn(third, remembered = "c"))
    }
}
