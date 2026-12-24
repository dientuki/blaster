/*
 * Defends against music that disappears or appears twice with no error anywhere: an artist missing
 * the compilations they are on, "Various artists" listed as an artist, a song with two artists shown
 * under only one of them, a wrong album or song count, and an accented name sorted out of order.
 */
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTest {
    private val ownAlbum = Album(
        title = "Own",
        artist = "Marea",
        year = 2019,
        genres = listOf("Indie", "Pop"),
        cover = 1,
        songs = listOf(
            Song("1", "Duet", listOf("Marea", "Águila"), 100, "clip.opus"),
            Song("2", "Solo", listOf("Marea"), 100, "clip.opus"),
        ),
    )
    private val compilation = Album(
        title = "Compilation",
        artist = "Various artists",
        year = 2021,
        genres = listOf("Folk"),
        cover = 2,
        songs = listOf(
            Song("3", "Guest", listOf("Marea"), 100, "clip.opus"),
            Song("4", "Other", listOf("Zorro"), 100, "clip.opus"),
        ),
    )
    private val library = Library(listOf(ownAlbum, compilation))

    private fun artist(name: String) = library.artists.single { it.name == name }

    @Test
    fun anArtistsAlbumsIncludeCompilationsTheyAreOn() {
        assertEquals(listOf(compilation, ownAlbum), artist("Marea").albums)
    }

    @Test
    fun albumAndSongCountsCoverEveryCredit() {
        assertEquals(2, artist("Marea").albums.size)
        assertEquals(3, artist("Marea").songCount)
    }

    @Test
    fun aSongWithTwoArtistsIsListedUnderEach() {
        assertEquals(listOf(ownAlbum), artist("Águila").albums)
        assertEquals(1, artist("Águila").songCount)
    }

    @Test
    fun anAlbumArtistWithNoSongIsNotAnArtist() {
        assertEquals(listOf("Águila", "Marea", "Zorro"), library.artists.map { it.name })
    }

    @Test
    fun accentedNamesSortAndGroupWithTheirPlainLetter() {
        assertEquals(listOf("A", "M", "Z"), library.artists.byInitial { it.name }.keys.toList())
    }

    @Test
    fun genresCountTheSongsOfTheirAlbums() {
        assertEquals(
            listOf("Folk" to 2, "Indie" to 2, "Pop" to 2),
            library.genres.map { it.name to it.songCount },
        )
    }

    @Test
    fun aGenresTracksAreTheSongsOfItsAlbums() {
        assertEquals(listOf("Guest", "Other"), library.tracksOf(library.genre("Folk")).map { it.title })
    }

    @Test
    fun everySongAppearsOnceInTracks() {
        assertEquals(listOf("Duet", "Guest", "Other", "Solo"), library.tracks.map { it.title })
    }
}
