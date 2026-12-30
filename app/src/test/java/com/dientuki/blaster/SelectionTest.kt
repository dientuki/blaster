// Defends against acting on other songs than those seen selected.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SelectionTest {
    private val one = song("one", seconds = 100)
    private val two = song("two", seconds = null)
    private val three = song("three", seconds = 50)
    private val gone = song("gone", available = false)
    private val songs = listOf(one, two, three, gone)
    private val start = Selection(1, Tab.Tracks, setOf(three.path))

    @Test
    fun `takes the songs in the order of the list, not of the taps`() {
        val selection = start.tapped(one.path)!!

        assertEquals(listOf(one, three), chosenOf(songs, selection.keys) { it.path })
    }

    @Test
    fun `takes a song in two entries once, artist by artist in the order of each`() {
        val first = album("1", listOf(three, one))
        val second = album("2", listOf(two))
        val artist = Group("Nina", listOf(second, first), listOf(one, two, three), null)
        val other = Group("Leo", listOf(first), listOf(three, one), null)

        val chosen = chosenOf(listOf(artist, other), setOf("Leo", "Nina")) { it.name }
        val taken = songsOfChosen(chosen) { it.inAlbumOrder(SortPlace.ArtistAlbums.first) }

        assertEquals(listOf(artist, other), chosen)
        assertEquals(artist.inAlbumOrder(SortPlace.ArtistAlbums.first), taken)
        assertEquals(3, taken.size)
        assertEquals(listOf(two, three, one), songsOfChosen(listOf(listOf(two, three), listOf(three, one))) { it })
    }

    @Test
    fun `selects all that can be selected, then none, and only what a search shows`() {
        val playable = songs.filter { it.available }.map { it.path }

        val all = start.toggledAll(playable)!!
        assertEquals(playable.toSet(), all.keys)
        assertNull(all.toggledAll(playable))
        assertEquals(setOf(one.path), Selection(1, Tab.Tracks, setOf(two.path)).toggledAll(listOf(one.path))!!.keys)
    }

    @Test
    fun `ends with its last entry and loses the entries that go away`() {
        assertNull(start.tapped(three.path))
        val two = start.tapped(one.path)!!

        assertEquals(setOf(one.path), two.left(listOf(one.path, "other"))!!.keys)
        assertEquals(two, two.left(listOf(one.path, three.path)))
        assertNull(two.left(listOf("other")))
    }

    @Test
    fun `adds nothing to the length for a song of unknown length`() {
        assertEquals(150_000L, lengthMsOf(listOf(one, two, three)))
    }

    private fun album(id: String, songs: List<Song>) =
        Album(id, "Album $id", listOf("Nina"), null, emptyList(), null, songs)

    private fun song(name: String, seconds: Int? = null, available: Boolean = true) = Song(
        id = name,
        title = name,
        artists = listOf("Nina"),
        seconds = seconds,
        path = "primary:Music/$name.opus",
        available = available,
    )
}
