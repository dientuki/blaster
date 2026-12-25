// Defends against a row of Home that shows the wrong music, which nobody would notice.
package com.dientuki.blaster

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRowsTest {
    // Spec 019, AC-1 AC-14
    @Test
    fun `lists the songs heard in order, up to ten, without those the library no longer lists`() {
        val gone = song("gone", available = false)
        val removed = song("removed", available = false)
        val kept = (1..12).map { song("$it") }
        val library = Library(listOf(album("a", songs = kept + gone)), removed = listOf(removed))
        val heard = listOf(gone.path, removed.path, "primary:Music/unknown.opus") + kept.reversed().map { it.path }

        assertEquals(
            listOf("gone", "12", "11", "10", "9", "8", "7", "6", "5", "4"),
            library.recentlyPlayed(heard).map { it.title },
        )
    }

    // Spec 019, AC-14
    @Test
    fun `lists the seven albums added last, ties settled by the date of the file`() {
        val albums = (1..8).map { album("$it", added = it.toLong()) } +
            album("older file", added = 8, modified = 1) + album("newer file", added = 8, modified = 2)

        assertEquals(
            listOf("newer file", "older file", "8", "7", "6", "5", "4"),
            Library(albums).recentlyAdded().map { it.id },
        )
    }

    // Spec 019, AC-14
    @Test
    fun `picks five different albums that can be played`() {
        val albums = (1..9).map { album("$it") } + album("out", songs = listOf(song("out", available = false)))
        val library = Library(albums)

        repeat(50) { seed ->
            val picked = library.randomAlbums(emptyList(), Random(seed))

            assertEquals(5, picked.distinct().size)
            assertTrue("out" !in picked)
        }
    }

    // Spec 019, AC-4 AC-14
    @Test
    fun `keeps the albums it had, in order, and fills the place of one that left`() {
        val library = Library((1..9).map { album("$it") })

        val picked = library.randomAlbums(listOf("7", "left", "2", "9"), Random(1))

        assertEquals(listOf("7", "2", "9"), picked.take(3))
        assertEquals(5, picked.distinct().size)
        assertEquals(picked, library.randomAlbums(picked, Random(2)))
    }

    // Spec 019, AC-14
    @Test
    fun `takes what there is in a small library`() {
        val library = Library(listOf(album("1"), album("2")))

        assertEquals(setOf("1", "2"), library.randomAlbums(listOf("2")).toSet())
        assertEquals(emptyList<String>(), Library(emptyList()).randomAlbums(listOf("2")))
    }

    private fun song(name: String, available: Boolean = true) =
        Song(id = name, title = name, artists = listOf("Nina"), path = "primary:Music/$name.opus", available = available)

    private fun album(id: String, songs: List<Song> = listOf(song("song of $id")), added: Long = 0, modified: Long = 0) =
        Album(id, id, listOf("Nina"), null, emptyList(), null, songs, added, modified)
}
