// Defends against a song greyed though it is there, or changed for another, which nothing reports.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

private const val CARD = "1234-ABCD"

class PlaylistFinderTest {
    private val unknown = setOf("Unknown artist")

    private val night = song("primary:Music/A/01 Night.opus", "Night", listOf("Nina"), 100)
    private val dash = song("primary:Music/A/02 Dash.mp3", "Up - Down", listOf("Jay - Z", "Nina"), 90)
    private val hits = song("primary:Music/100% Hits/uno.mp3", "Uno", listOf("Nina"), 10)
    private val accent = song("primary:Music/Ñandú/canción.opus", "Canción", listOf("Nina"), 10)

    // Spec 038, AC-11 REQ-6
    @Test
    fun `finds a path however it is written`() {
        val finder = finder(night, hits, accent)
        val written = listOf(
            "Music/A/01 Night.opus",
            "music/a/01 night.MP3",
            "./Music/A/01 Night.opus",
            "../../x/../Music/A/01 Night.opus",
            "Music\\A\\01 Night.opus",
            "/storage/emulated/0/Music/A/01 Night.opus",
            "/sdcard/Music/A/01 Night.opus",
            "file:///storage/emulated/0/Music/A/01%20Night.opus",
            "A/01 Night.opus",
            "01 Night.flac",
        )

        written.forEach { assertEquals(it, listOf(night.path), finder.paths(it)) }
        assertEquals(listOf(hits.path), finder.paths("Music/100% Hits/uno.mp3"))
        assertEquals(listOf(accent.path), finder.paths("Music/N\u0303andu\u0301/cancio\u0301n.opus"))
    }

    // Spec 038, REQ-6 REQ-8
    @Test
    fun `prefers the storage that is written and the extension that is the same`() {
        val card = song("$CARD:Music/A/01 Night.opus", "Night", listOf("Nina"), 100)
        val flac = song("primary:Music/A/01 Night.flac", "Night", listOf("Nina"), 100)
        val finder = finder(night, card, flac)

        assertEquals(listOf(card.path), finder.paths("/storage/$CARD/Music/A/01 Night.opus"))
        assertEquals(listOf(card.path), finder.paths("Music/A/01 Night.opus"))
        assertEquals(listOf(flac.path), finder.paths("Music/A/01 Night.flac"))
    }

    // Spec 038, REQ-6
    @Test
    fun `does not guess between two songs that end in a path`() {
        val other = song("primary:Other/A/01 Night.opus", "Night", listOf("Nina"), 100)

        assertEquals(listOf("primary:A/01 Night.opus"), finder(night, other).paths("A/01 Night.opus"))
    }

    // Spec 038, REQ-6
    @Test
    fun `keeps a song whose folder is out of reach and lets a gone one go`() {
        val away = night.copy(available = false, folder = "card")
        val gone = night.copy(available = false, folder = "here")

        assertEquals(listOf(night.path), finder(listOf(away), setOf("card")).paths("A/01 Night.opus"))
        assertEquals(listOf("primary:A/01 Night.opus"), finder(listOf(gone)).paths("A/01 Night.opus"))
    }

    // Spec 038, AC-11 REQ-7
    @Test
    fun `finds by artist and title, also with a dash and several artists`() {
        val finder = finder(night, dash)

        listOf(
            "Jay - Z - Up - Down", "Nina - up - down", "Jay - Z, Nina - Up - Down", "Jay - Z · Nina - Up - Down",
            "Jay - Z & Nina - Up - Down",
        ).forEach { assertEquals(it, listOf(dash.path), finder.paths("x/y.mp3", it)) }
        assertEquals(listOf("primary:x/y.mp3"), finder.paths("x/y.mp3", "Up - Down"))
    }

    // Spec 038, REQ-8
    @Test
    fun `chooses the same file name, then the closest length, always the same`() {
        val long = song("primary:B/live.opus", "Night", listOf("Nina"), 300)
        val short = song("primary:C/edit.opus", "Night", listOf("Nina"), 95)
        val named = song("primary:D/x.opus", "Night", listOf("Nina"), 500)
        val tie = song("primary:A/edit.opus", "Night", listOf("Nina"), 95)

        assertEquals(listOf(named.path), finder(long, short, named).paths("z/x.mp3", "Nina - Night", 96))
        assertEquals(listOf(short.path), finder(long, short).paths("z/q.mp3", "Nina - Night", 96))
        assertEquals(listOf(tie.path), finder(short, tie).paths("z/q.mp3", "Nina - Night", 95))
        assertEquals(listOf(tie.path), finder(tie, short).paths("z/q.mp3", "Nina - Night", 95))
    }

    // Spec 038, AC-11 REQ-9 REQ-11
    @Test
    fun `greys what is not found, in the storage of the most`() {
        val card = song("$CARD:Music/c.opus", "C", listOf("Nina"), 1)
        val entries = listOf("Music/c.opus", "Music/gone.mp3", "Music/gone.mp3", "http://radio", "/storage/emulated/0/x.mp3")
        val found = finder(card).find(entries.map { PlaylistEntry(it) }, emptyList())

        assertEquals(
            listOf(card.path, "$CARD:Music/gone.mp3", "$CARD:Music/gone.mp3", "primary:x.mp3"),
            found.songs.map { it.path },
        )
        assertEquals(3, found.notFound)
        assertEquals(4, found.total)
        assertEquals(listOf("$CARD:Music/gone.mp3"), finder(emptyList(), first = CARD).paths("Music/gone.mp3"))
        assertEquals(listOf("primary:Music/gone.mp3"), finder(emptyList(), first = null).paths("Music/gone.mp3"))
    }

    // Spec 038, REQ-10
    @Test
    fun `puts a greyed song right`() {
        val moved = song("primary:New/01 Night.opus", "Night", listOf("Nina"), 100)
        val saved = listOf("primary:Music/A/01 Night.mp3", "primary:other.opus")
        val entry = PlaylistEntry("Music/A/01 Night.mp3", 100, "Nina - Night")

        val found = finder(moved).find(listOf(entry), saved)

        assertEquals(listOf(moved.path, "primary:other.opus"), joined(saved, found.songs))
        assertEquals(listOf("primary:other.opus", moved.path), joined(listOf("primary:other.opus", moved.path), found.songs))
        assertEquals(
            listOf(moved.path),
            joined(listOf(moved.path, "primary:Music/A/01 Night.mp3"), found.songs),
        )
    }

    // Spec 038, NFR-3 REQ-3
    @Test
    fun `changes nothing when an exported playlist is joined again`() {
        val card = song("$CARD:Music/A/01 Night.opus", "Night", listOf("Nina"), 100)
        val library = library(night, dash, card)
        val finder = PlaylistFinder(library, emptySet(), unknown, "primary")
        val saved = listOf(card.path, dash.path, "primary:Music/gone.mp3")
        val entries = parsePlaylist(playlistText(saved, library, unknown).toByteArray())!!

        val once = joined(saved, finder.find(entries, saved).songs)

        assertEquals(saved, once)
        assertEquals(saved, joined(once, finder.find(entries, once).songs))
    }

    // Spec 038, REQ-9 REQ-10
    @Test
    fun `adds no second greyed song when the storage was guessed wrong`() {
        val entries = listOf(PlaylistEntry("Music/gone.mp3"))
        val saved = listOf("$CARD:Music/gone.mp3")
        val found = finder(night).find(entries, saved)

        assertEquals(saved, joined(saved, found.songs))
    }

    // Spec 038, REQ-3
    @Test
    fun `keeps repeated songs once, in their first place`() {
        val found = finder(night, dash).find(
            listOf("Music/A/02 Dash.mp3", "Music/A/01 Night.opus", "A/02 Dash.opus").map { PlaylistEntry(it) },
            emptyList(),
        )

        assertEquals(listOf(dash.path, night.path), joined(emptyList(), found.songs))
    }

    // Spec 038, REQ-2 REQ-4 REQ-5
    @Test
    fun `names the playlist`() {
        assertEquals("Road", playlistTitle("Road.m3u8"))
        assertEquals("Road", playlistTitle("x/Road.M3U"))
        assertEquals("v1.0 mix", playlistTitle("v1.0 mix"))
        assertEquals(null, playlistTitle(".m3u8"))
        assertEquals(null, playlistTitle(null))
        assertEquals("favorites (2)", importName("favorites", "Favorites"))
        assertEquals("Road", importName("Road", "Favorites"))
        assertEquals("Road (2)", freeName("Road", listOf("Road")))
        assertEquals("Road (3)", freeName("Road", listOf("Road", "road (2)")))
    }

    private fun song(path: String, title: String, artists: List<String>, seconds: Int) =
        Song(id = path, title = title, artists = artists, seconds = seconds, path = path)

    private fun library(vararg songs: Song) =
        Library(listOf(Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, songs.toList())))

    private fun finder(vararg songs: Song) = finder(songs.toList())

    private fun finder(songs: List<Song>, outOfReach: Set<String> = emptySet(), first: String? = "primary") =
        PlaylistFinder(library(*songs.toTypedArray()), outOfReach, unknown, first)

    private fun PlaylistFinder.paths(path: String, text: String? = null, seconds: Int? = null): List<String> =
        find(listOf(PlaylistEntry(path, seconds, text)), emptyList()).songs.map { it.path }
}
