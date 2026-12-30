// Defends against songs that are lost, repeated, out of order or changed for others after an import, with no error.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val CARD = "content://card"
private const val UNKNOWN = "Unknown artist"

class ImportCopyTest {
    private val night = song("new/night", "Night Shift", listOf("Los Cuarzos", "Nina"), "1")
    private val live = song("new/night-live", "Night Shift", listOf("Los Cuarzos", "Nina"), "2")
    private val tideB = song("b/tide", "Tide", albumId = "1")
    private val tideA = song("a/other", "Tide", albumId = "1")
    private val anon = song("new/anon", "Anon", listOf(UNKNOWN), "1")
    private val loose = song("new/loose", "Loose", albumId = "${NO_ALBUM_PREFIX}Nina")
    private val away = song("card/away", "Away", albumId = "1", available = false, folder = CARD)
    private val gone = song("gone", "Away again", albumId = "1", available = false)
    private val awayAgain = song("new/away-again", "Away again", albumId = "1")
    private val removed = song("old/night", "Night Shift", listOf("Los Cuarzos", "Nina"), "1", false, "content://removed")

    private val library = Library(
        source = listOf(
            album("1", "Dusk", listOf(night, tideB, tideA, anon, away, gone, awayAgain)),
            album("2", "Live", listOf(live)),
            album("${NO_ALBUM_PREFIX}Nina", "Unknown album", listOf(loose)),
        ),
        removed = listOf(removed),
    )
    private val finder = SongFinder(library, setOf(CARD), setOf(UNKNOWN, "Artista desconocido"))

    // Spec 035, REQ-8
    @Test
    fun `takes a path that is there as it is`() {
        assertEquals(FoundSong(night.path), finder.find(CopySong(night.path, "Something else")))
    }

    // Spec 035, REQ-8
    @Test
    fun `finds by title, artists and album a song that moved`() {
        val lost = CopySong("content://x/old/night.opus", "Night Shift", listOf("Nina", "Los Cuarzos"), "Dusk")

        assertEquals(FoundSong(night.path, replaces = lost.path), finder.find(lost))
        assertEquals(live.path, finder.find(lost.copy(album = "Live")).path)
        assertEquals(true, finder.find(lost.copy(album = "Other")).notFound)
        assertEquals(true, finder.find(lost.copy(artists = listOf("Nina"))).notFound)
        assertEquals(true, finder.find(CopySong(lost.path)).notFound)
    }

    // Spec 035, REQ-8
    @Test
    fun `chooses the same one among equals, the one with the file name first`() {
        val lost = CopySong("content://x/old/tide.opus", "Tide", listOf("Nina"), "Dusk")

        assertEquals(tideB.path, finder.find(lost).path)
        assertEquals(tideA.path, finder.find(lost.copy(path = "content://x/old/else.opus")).path)
    }

    // Spec 035, REQ-8 REQ-9
    @Test
    fun `tells what is out of reach from what is lost`() {
        val data = CopySong(away.path, "Away", listOf("Nina"), "Dusk")

        assertEquals(FoundSong(away.path), finder.find(data))
        assertEquals(awayAgain.path, finder.find(data.copy(path = gone.path, title = "Away again")).path)
        assertEquals(night.path, finder.find(CopySong(removed.path, "Night Shift", listOf("Los Cuarzos", "Nina"), "Dusk")).path)
    }

    // Spec 035, REQ-8 NFR-9
    @Test
    fun `finds a song with no album and one with no artist in either language`() {
        assertEquals(loose.path, finder.find(CopySong("lost", "Loose", listOf("Nina"))).path)
        assertEquals(anon.path, finder.find(CopySong("lost", "Anon", listOf("Artista desconocido"), "Dusk")).path)
        assertEquals(anon.path, finder.find(CopySong("lost", "Anon", listOf(UNKNOWN), "Dusk")).path)
    }

    // Spec 035, REQ-10 NFR-2
    @Test
    fun `puts the song found where the greyed one was`() {
        val found = listOf(FoundSong("new", replaces = "old"))

        assertEquals(listOf("a", "new", "c"), joined(listOf("a", "old", "c"), found))
        assertEquals(listOf("new", "a"), joined(listOf("new", "old", "a"), found))
        assertEquals(listOf("a", "new"), joined(listOf("a"), found))
    }

    // Spec 035, REQ-11 NFR-3
    @Test
    fun `adds each song once, and joining twice changes nothing`() {
        val songs = listOf(FoundSong("b"), FoundSong("n", replaces = "o1"), FoundSong("n", replaces = "o2"), FoundSong("c"))
        val once = joined(listOf("a", "o2", "b"), songs)

        assertEquals(listOf("a", "n", "b", "c"), once)
        assertEquals(once, joined(once, songs))
    }

    // Spec 035, REQ-4 REQ-5
    @Test
    fun `creates what is not there and joins what has the same name`() {
        val result = imported(
            copy = copyOf(
                playlists = listOf(
                    CopyPlaylist("road", listOf(path("b"), path("c"))),
                    CopyPlaylist("Empty", emptyList()),
                    CopyPlaylist(" Canción ", listOf(path("x"))),
                    CopyPlaylist("CANCIÓN", listOf(path("y"), path("x"))),
                ),
            ),
            favorites = emptyList(),
            playlists = listOf(Playlist(7, "Road", listOf("a", "b"))),
            favoritesName = "Favorites",
            finder = finder,
        )

        assertEquals(
            listOf(
                JoinedPlaylist(7, "Road", listOf("a", "b", "c")),
                JoinedPlaylist(null, "Empty", emptyList()),
                JoinedPlaylist(null, "Canción", listOf("x", "y")),
            ),
            result.playlists,
        )
        assertNull(result.favorites)
    }

    // Spec 035, REQ-7
    @Test
    fun `renames a playlist called as Favorites and joins that one the next time`() {
        val copy = copyOf(playlists = listOf(CopyPlaylist("favoritos", listOf(path("a")))))

        val first = imported(copy, emptyList(), emptyList(), "Favoritos", finder)
        val second = imported(copy, emptyList(), listOf(Playlist(3, "favoritos (2)", listOf("a"))), "Favoritos", finder)

        assertEquals(listOf(JoinedPlaylist(null, "favoritos (2)", listOf("a"))), first.playlists)
        assertEquals(emptyList<JoinedPlaylist>(), second.playlists)
    }

    // Spec 035, REQ-6 REQ-12
    @Test
    fun `adds favorites after those there are and counts each missing song once`() {
        val copy = copyOf(
            favorites = listOf(path("nowhere"), CopySong(away.path), CopySong(night.path)),
            playlists = listOf(CopyPlaylist("Road", listOf(path("nowhere"), path("lost")))),
        )

        val result = imported(copy, listOf("mine"), emptyList(), "Favorites", finder)

        assertEquals(listOf("mine", "nowhere", away.path, night.path), result.favorites)
        assertEquals(2, result.notFound)
        assertEquals(4, result.songs)
    }

    // Spec 042, REQ-16 AC-11
    @Test
    fun `adds a smart playlist once, and after another with its name`() {
        val metal = SmartSpec(listOf(SmartRule(SmartThing.Genre, Comparison.AnyOf, names = listOf("Metal", "Punk"))), limit = 25)
        val reversed = SmartSpec(listOf(SmartRule(SmartThing.Genre, Comparison.AnyOf, names = listOf("Punk", "Metal"))), limit = 25)
        val copy = copyOf(smart = listOf(CopySmart("Loud", metal)))
        fun add(smart: List<SmartPlaylist>, manual: List<Playlist> = emptyList()) =
            imported(copy, emptyList(), manual, "Favorites", finder, smart).smart

        assertEquals(listOf(CopySmart("Loud", metal)), add(emptyList()))
        assertEquals(emptyList<CopySmart>(), add(listOf(SmartPlaylist(1, "loud", reversed))))
        val other = SmartPlaylist(1, "Loud", metal.copy(limit = 50))
        assertEquals(listOf(CopySmart("Loud (2)", metal)), add(listOf(other)))
        assertEquals(emptyList<CopySmart>(), add(listOf(other, SmartPlaylist(2, "Loud (2)", metal))))
        assertEquals(listOf(CopySmart("Loud (2)", metal)), add(emptyList(), listOf(Playlist(1, "Loud", emptyList()))))
    }

    // Spec 042, REQ-16
    @Test
    fun `renames a normal playlist whose name a smart one holds, and joins it the next time`() {
        val copy = copyOf(playlists = listOf(CopyPlaylist("Loud", listOf(path("a")))))
        val smart = listOf(SmartPlaylist(1, "loud", SmartSpec()))

        val first = imported(copy, emptyList(), emptyList(), "Favorites", finder, smart)
        val second = imported(copy, emptyList(), listOf(Playlist(3, "Loud (2)", listOf("a"))), "Favorites", finder, smart)

        assertEquals(listOf(JoinedPlaylist(null, "Loud (2)", listOf("a"))), first.playlists)
        assertEquals(emptyList<JoinedPlaylist>(), second.playlists)
    }

    private fun path(path: String) = CopySong(path)

    private fun copyOf(
        favorites: List<CopySong> = emptyList(),
        playlists: List<CopyPlaylist> = emptyList(),
        smart: List<CopySmart> = emptyList(),
    ) = BlasterCopy(favorites, playlists, smart)

    private fun song(
        name: String,
        title: String,
        artists: List<String> = listOf("Nina"),
        albumId: String,
        available: Boolean = true,
        folder: String = "content://phone",
    ) = Song(
        id = name,
        title = title,
        artists = artists,
        albumId = albumId,
        folder = folder,
        path = "$folder/$name.opus",
        available = available,
    )

    private fun album(id: String, title: String, songs: List<Song>) =
        Album(id, title, listOf("Nina"), null, emptyList(), null, songs)
}
