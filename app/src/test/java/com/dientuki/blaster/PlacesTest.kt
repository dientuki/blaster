// Defends against a section that forgets or mixes its place, and against screens that share a number, which
// give no error: only the wrong screen, or one scrolled like another.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PlacesTest {
    private val start = Places()

    private val inAlbum = start.go(Section.Library)
        .open(Route.ArtistAlbums, "Artist")
        .open(Route.AlbumDetail, "album")

    private val inPlaylist = start.go(Section.Playlists).open(Route.Playlist, "7")

    private fun Places.shown() = current.route to current.argument

    private fun Places.backTimes(times: Int) = (1..times).fold(this) { places, _ -> places.back()!! }

    private fun Places.numbersAreUnique() = assertEquals(screens.size, screens.map { it.id }.toSet().size)

    // Spec 029, AC-1
    @Test
    fun `keeps the place of Library through every other section`() {
        for (other in listOf(Section.Home, Section.Playlists, Section.Settings)) {
            assertEquals(Route.AlbumDetail to "album", inAlbum.go(other).go(Section.Library).shown())
        }
        val fromPlayer = inAlbum.open(Route.NowPlaying).go(Section.Library)
        assertEquals(Route.AlbumDetail to "album", fromPlayer.shown())
    }

    // Spec 029, AC-3
    @Test
    fun `keeps the place of Playlists through every other section`() {
        for (other in listOf(Section.Home, Section.Library, Section.Settings)) {
            assertEquals(Route.Playlist to "7", inPlaylist.go(other).go(Section.Playlists).shown())
        }
    }

    // Spec 029, AC-2
    @Test
    fun `goes back up the path, then to Home, then leaves`() {
        val returned = inAlbum.go(Section.Settings).go(Section.Library)
        assertEquals(Route.ArtistAlbums to "Artist", returned.backTimes(1).shown())
        assertEquals(Route.Library, returned.backTimes(2).current.route)
        assertEquals(Route.Home, returned.backTimes(3).current.route)
        assertEquals(Section.Home, returned.backTimes(3).highlighted)
        assertNull(returned.backTimes(3).back())
    }

    // Spec 029, AC-5
    @Test
    fun `does nothing on tapping the section in place`() {
        assertSame(start, start.go(Section.Home))
        assertSame(inAlbum, inAlbum.go(Section.Library))
        assertSame(inPlaylist, inPlaylist.go(Section.Playlists))
        val folders = start.go(Section.Settings).open(Route.Folders)
        assertSame(folders, folders.go(Section.Settings))
    }

    // Spec 029, AC-6
    @Test
    fun `leaves an album opened from Home or from a playlist in that section`() {
        val fromHome = inAlbum.go(Section.Home).open(Route.AlbumDetail, "other")
        assertEquals(Section.Home, fromHome.highlighted)
        assertEquals(Route.AlbumDetail to "album", fromHome.go(Section.Library).shown())

        val fromPlaylist = inAlbum.go(Section.Playlists).open(Route.Playlist, "7").open(Route.AlbumDetail, "other")
        assertEquals(Section.Playlists, fromPlaylist.highlighted)
        assertEquals(Route.AlbumDetail to "album", fromPlaylist.go(Section.Library).shown())
    }

    // Spec 029, AC-7
    @Test
    fun `keeps what is opened from Now playing out of every section`() {
        val player = inAlbum.open(Route.NowPlaying)
        val album = player.open(Route.AlbumDetail, "other")
        assertNull(player.highlighted)
        assertNull(album.highlighted)
        assertEquals(Route.NowPlaying, album.backTimes(1).current.route)
        assertEquals(Route.AlbumDetail to "album", album.backTimes(2).shown())
        assertEquals(Route.AlbumDetail to "album", album.go(Section.Library).shown())
        assertEquals(Section.Library, album.go(Section.Library).highlighted)
    }

    // Spec 029, AC-8
    @Test
    fun `opens Home and Settings on their first screen`() {
        val folders = start.go(Section.Settings).open(Route.Folders)
        assertEquals(Route.Settings, folders.go(Section.Library).go(Section.Settings).current.route)

        val fromHome = start.open(Route.AlbumDetail, "album")
        assertEquals(Route.Home, fromHome.go(Section.Library).go(Section.Home).current.route)
        assertEquals(Route.Home, fromHome.open(Route.NowPlaying).go(Section.Home).current.route)
        assertEquals(Route.Settings, folders.open(Route.NowPlaying).go(Section.Settings).current.route)
    }

    // Spec 029, NFR-1
    @Test
    fun `lands on the first screen of Library when an album and its artist are gone`() {
        assertEquals(Route.Library, inAlbum.backTimes(2).current.route)
        assertEquals(Section.Library, inAlbum.backTimes(2).highlighted)
    }

    @Test
    fun `never gives two screens the same number`() {
        var places = inAlbum.open(Route.NowPlaying).open(Route.Queue)
        places.numbersAreUnique()
        places = places.back()!!.go(Section.Home).open(Route.AlbumDetail, "x")
        places.numbersAreUnique()
        places = places.go(Section.Playlists).open(Route.Favorites).back()!!.open(Route.Playlist, "1")
        places.numbersAreUnique()
        places.go(Section.Settings).open(Route.Folders).go(Section.Home).numbersAreUnique()
    }

    @Test
    fun `keeps the screens of the other sections when one is left`() {
        val left = inAlbum.go(Section.Playlists)
        assertEquals(inAlbum.paths.getValue(Section.Library), left.paths.getValue(Section.Library))
        val gone = start.open(Route.AlbumDetail, "album")
        assertEquals(listOf(gone.current), gone.screens - gone.go(Section.Library).screens.toSet() - start.screens.toSet())
    }

    // Spec 029, NFR-4
    @Test
    fun `comes back equal from what is saved`() {
        val places = inAlbum.go(Section.Playlists).open(Route.Playlist, "7").open(Route.NowPlaying).open(Route.Queue)
        assertEquals(places, Places.restore(places.save()))
    }

    // Spec 047, NFR-4
    @Test
    fun `comes back with an open decade`() {
        val places = start.go(Section.Library).open(Route.DecadeAlbums, "1990")

        assertEquals(Route.DecadeAlbums to "1990", Places.restore(places.save())!!.shown())
    }

    @Test
    fun `gives nothing for text it does not understand`() {
        assertNull(Places.restore(emptyList()))
        assertNull(Places.restore(listOf("0", "Home", "")))
        assertNull(Places.restore(listOf("Home", "Home", "x", "Home", "")))
        assertNull(Places.restore(listOf("Home", "Home", "0", "Nowhere", "")))
        assertNull(Places.restore(listOf("Library", "Home", "0", "Home", "")))
    }

    // Spec 042, REQ-1
    @Test
    fun `puts the playlist in the place of the rules`() {
        val rules = start.go(Section.Playlists).open(Route.SmartRules, "new")
        val saved = rules.replaced(rules.current.id, Route.SmartPlaylist, "7")

        assertEquals(Route.SmartPlaylist to "7", saved.shown())
        assertEquals(Route.Playlists, saved.back()!!.current.route)
        saved.numbersAreUnique()
    }

    // Spec 042, REQ-1
    @Test
    fun `only drops the rules with the playlist right under them, also from another section`() {
        val rules = inPlaylist.open(Route.SmartPlaylist, "7").open(Route.SmartRules, "edit:7")
        val saved = rules.go(Section.Home).replaced(rules.current.id, Route.SmartPlaylist, "7")

        assertEquals(Section.Home, saved.section)
        assertEquals(
            listOf(Route.Playlists, Route.Playlist, Route.SmartPlaylist),
            saved.go(Section.Playlists).let { places -> places.paths.getValue(Section.Playlists).map { it.route } },
        )
        saved.numbersAreUnique()
    }

    // Spec 043, REQ-5
    @Test
    fun `keeps Statistics and what it opens in Settings`() {
        val artist = start.go(Section.Settings).open(Route.Statistics).open(Route.ArtistAlbums, "Artist")

        assertEquals(Section.Settings, artist.highlighted)
        assertEquals(Route.Statistics, artist.back()!!.current.route)
        assertEquals(Route.Settings, artist.backTimes(2).current.route)
    }
}
