/*
 * Defends against music that disappears or appears twice with no error anywhere: an artist missing
 * the compilations they are on, "Various artists" listed as an artist, a song with two artists shown
 * under only one of them, a wrong album or song count, and an accented name sorted out of order.
 */
package com.dientuki.blaster

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTest {
    private val ownAlbum = Album(
        id = "1",
        title = "Own",
        artists = listOf("Marea"),
        year = 2019,
        genres = listOf("Indie", "Pop"),
        cover = null,
        songs = listOf(
            Song("1", "Duet", listOf("Marea", "Águila"), genres = listOf("Indie", "Pop")),
            Song("2", "Solo", listOf("Marea"), genres = listOf("Indie")),
        ),
    )
    private val compilation = Album(
        id = "2",
        title = "Compilation",
        artists = listOf("Various artists"),
        year = 2021,
        genres = listOf("Folk"),
        cover = null,
        songs = listOf(
            Song("3", "Guest", listOf("Marea"), genres = listOf("Folk")),
            Song("4", "Other", listOf("Zorro")),
        ),
    )
    private val library = Library(listOf(ownAlbum, compilation))

    private fun artist(name: String) = library.artists.single { it.name == name }

    // Spec 022, REQ-3
    @Test
    fun songsAlbumsArtistsAndGenresAreFoundByTheirOwnName() {
        assertEquals(listOf("Duet"), library.tracks.matching(queryOf("duet"), { it.title }, { it.searchName }).map { it.title })
        assertEquals(listOf("Own"), library.albums.matching(queryOf("own"), { it.title }, { it.searchName }).map { it.title })
        assertEquals(listOf("Águila"), library.artists.matching(queryOf("aguila"), { it.name }, { it.searchName }).map { it.name })
        assertEquals(listOf("Indie"), library.genres.matching(queryOf("indie"), { it.name }, { it.searchName }).map { it.name })
        assertEquals(emptyList<Song>(), library.tracks.matching(queryOf("marea"), { it.title }, { it.searchName }))
    }

    @Test
    fun anArtistsAlbumsIncludeCompilationsTheyAreOn() {
        assertEquals(listOf(compilation, ownAlbum), artist("Marea").albums)
    }

    // Spec 048, REQ-8
    @Test
    fun anArtistsCoversStartWithTheirOwnAlbumsAndAGenresKeepTheAlbumOrder() {
        assertEquals(listOf(ownAlbum, compilation), artist("Marea").coverOrder)
        val genre = library.genres.single { it.name == "Indie" }
        assertEquals(genre.albums, genre.coverOrder)
    }

    // Spec 002, REQ-55
    @Test
    fun anArtistPlaysTheirOwnSongsAlbumByAlbum() {
        assertEquals(listOf("3", "1", "2"), artist("Marea").inAlbumOrder(Order(SortBy.Year)).map { it.id })
    }

    // Spec 021, AC-11
    @Test
    fun anArtistPlaysTheOldestAlbumFirstWhenTheirScreenShowsItFirst() {
        assertEquals(listOf("1", "2", "3"), artist("Marea").inAlbumOrder(Order(SortBy.Year, true)).map { it.id })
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
    fun namesThatDoNotStartWithALetterGoFirstUnderOneHeading() {
        val names = listOf("2 Minutos", "Ángel", "Beck", "¡Forward, Russia!")
        val sections = names.byInitial { it }

        assertEquals(listOf("#", "A", "B"), sections.keys.toList())
        assertEquals(listOf("2 Minutos", "¡Forward, Russia!"), sections.getValue("#"))
    }

    @Test
    fun genresCountTheirOwnSongs() {
        assertEquals(
            listOf("Folk" to 1, "Indie" to 2, "Pop" to 1),
            library.genres.map { it.name to it.songCount },
        )
    }

    @Test
    fun aGenresTracksAreItsOwnSongs() {
        assertEquals(listOf("Guest"), library.genre("Folk")!!.songs.map { it.title })
    }

    @Test
    fun everySongAppearsOnceInTracks() {
        assertEquals(listOf("Duet", "Guest", "Other", "Solo"), library.tracks.map { it.title })
    }

    @Test
    fun anAlbumOrGroupIsUnavailableOnlyWhenAllItsSongsAre() {
        val gone = Song("1", "Gone", listOf("Ana"), available = false)
        val here = Song("2", "Here", listOf("Bea"))
        val mixed = Library(listOf(Album("a", "Mixed", listOf("Ana"), null, emptyList(), null, listOf(gone, here))))

        assertEquals(true, mixed.album("a")!!.available)
        assertEquals(false, mixed.artist("Ana")!!.available)
        assertEquals(true, mixed.artist("Bea")!!.available)
    }

    @Test
    fun anArtistsCoverComesFromTheirNewestOwnAlbum() {
        fun album(id: String, artist: String, year: Int, vararg songArtists: String) = Album(
            id, id, listOf(artist), year, emptyList(), File("$id.jpg"),
            songArtists.mapIndexed { index, name -> Song("$id$index", id, listOf(name)) },
        )
        val library = Library(
            listOf(
                album("a-compilation", "Various Artists", 2030, "Ana", "Bea"),
                album("b-old", "Ana", 2001, "Ana"),
                album("c-new", "Ana", 2010, "Ana"),
            ),
        )

        assertEquals(File("c-new.jpg"), library.artist("Ana")!!.cover)
        assertEquals(File("a-compilation.jpg"), library.artist("Bea")!!.cover)
    }

    // Spec 002, REQ-50
    @Test
    fun theLabelFollowsHeadingsAndEntries() {
        val headed = listOf("2 Times", "Abba", "Beck").byInitial { it }.toList()
        assertEquals(listOf("#", "#", "A", "A", "B", "B"), (0..5).map { item -> headed.labelAt(item) { it } })

        val flat = listOf(null to listOf("Abba", "Beck"))
        assertEquals(listOf("A", "A", "B"), (0..2).map { item -> flat.labelAt(item) { initialOf(it) } })
    }
}
