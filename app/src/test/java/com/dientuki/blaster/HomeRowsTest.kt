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
            album("older file", added = 8, firstModified = 1) + album("newer file", added = 8, firstModified = 2)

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

    // Spec 039, AC-12
    @Test
    fun `repeats no album of the row on a refresh`() {
        val library = Library((1..12).map { album("$it") })

        repeat(50) { seed ->
            val row = RandomRow(library.randomAlbums(emptyList(), Random(seed)))
            val refreshed = library.refreshed(row, Random(seed + 1))

            assertEquals(5, refreshed.albums.distinct().size)
            assertTrue(refreshed.albums.none { it in row.albums })
        }
    }

    // Spec 039, AC-12
    @Test
    fun `holds few after a refresh when there are few others, also as the library changes`() {
        val albums = (1..7).map { album("$it") }
        val row = RandomRow(listOf("1", "2", "3", "4", "5"))

        val refreshed = Library(albums).refreshed(row, Random(1))

        assertEquals(setOf("6", "7"), refreshed.albums.toSet())
        assertEquals(refreshed, Library(albums).filled(refreshed, Random(2)))
        assertEquals(refreshed.albums + "new", Library(albums + album("new")).filled(refreshed, Random(3)).albums)
    }

    // Spec 039, AC-12
    @Test
    fun `leaves the row on a refresh when there is no other album`() {
        val library = Library((1..3).map { album("$it") } + album("out", songs = listOf(song("out", available = false))))
        val row = RandomRow(listOf("3", "1", "2"))

        assertEquals(row, library.refreshed(row, Random(1)))
    }

    private fun song(name: String, available: Boolean = true) =
        Song(id = name, title = name, artists = listOf("Nina"), path = "primary:Music/$name.opus", available = available)

    private fun album(id: String, songs: List<Song> = listOf(song("song of $id")), added: Long = 0, firstModified: Long = 0) =
        Album(id, id, listOf("Nina"), null, emptyList(), null, songs, added, firstModified)
}
