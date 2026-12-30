// Defends against a copy that is short, lost or unreadable without anybody knowing until the day it is needed.
package com.dientuki.blaster

import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExportCopyTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val created = OffsetDateTime.of(2026, 12, 26, 18, 4, 9, 500, ZoneOffset.ofHours(-3))

    private val night = song("night", title = "Night Shift", artists = listOf("Los Cuarzos", "Nina"), albumId = "1")
    private val away = song("away", title = "Away", albumId = "1", available = false)
    private val loose = song("loose", title = "Loose", albumId = "${NO_ALBUM_PREFIX}Nina")
    private val library = Library(
        listOf(album("1", "Dusk", listOf(night, away)), album("${NO_ALBUM_PREFIX}Nina", "Unknown album", listOf(loose))),
    )

    // Spec 024, AC-7
    @Test
    fun `writes the whole copy`() {
        val text = copyText(listOf(night.path), listOf(Playlist(1, "Road", listOf("primary:Music/gone.opus"))), library, created)

        assertEquals(
            """{
  "app": "Blaster",
  "format": 1,
  "created": "2026-12-26T18:04:09-03:00",
  "favorites": [
    { "path": "primary:Music/night.opus", "title": "Night Shift", "artists": ["Los Cuarzos", "Nina"], "album": "Dusk" }
  ],
  "playlists": [
    { "name": "Road", "songs": [
      { "path": "primary:Music/gone.opus" }
    ] }
  ]
}
""",
            text,
        )
    }

    // Spec 024, AC-7
    @Test
    fun `keeps the order, the empty lists and the songs out of reach`() {
        val playlists = listOf(Playlist(2, "Empty", emptyList()), Playlist(1, "Road", listOf(loose.path, away.path)))
        val text = copyText(listOf(away.path, night.path), playlists, library, created)

        assertTrue(text.indexOf("away.opus") < text.indexOf("night.opus"))
        assertTrue(text.contains("""{ "name": "Empty", "songs": [] }"""))
        assertTrue(text.indexOf("\"Empty\"") < text.indexOf("\"Road\""))
        assertTrue(text.indexOf("loose.opus") < text.lastIndexOf("away.opus"))
        assertTrue(text.contains("""{ "path": "primary:Music/away.opus", "title": "Away", "artists": ["Nina"], "album": "Dusk" }"""))
        assertTrue(text.contains("""{ "path": "primary:Music/loose.opus", "title": "Loose", "artists": ["Nina"] }"""))
        assertTrue(copyText(emptyList(), emptyList(), library, created).contains("\"favorites\": [],\n  \"playlists\": []"))
    }

    // Spec 024, AC-7 NFR-7
    @Test
    fun `escapes what JSON needs and nothing else`() {
        val name = "\"a\\b\"\nc\td\u0001 ñandú 夜 🎵 /"
        val text = copyText(emptyList(), listOf(Playlist(1, name, emptyList())), library, created)

        assertTrue(text.contains(""""name": "\"a\\b\"\u000ac\u0009d\u0001 ñandú 夜 🎵 /""""))
    }

    // Spec 042, REQ-16
    @Test
    fun `adds the smart playlists only when there is one`() {
        val none = copyText(emptyList(), emptyList(), library, created)
        val rules = listOf(SmartRule(SmartThing.Heard, Comparison.NotInLast, 90))
        val smart = listOf(SmartPlaylist(1, "Old", SmartSpec(rules, SmartOrder.Unheard, 50)))

        assertEquals(none, copyText(emptyList(), emptyList(), library, created, emptyList()))
        assertFalse(none.contains("smartPlaylists"))
        assertTrue(
            copyText(emptyList(), emptyList(), library, created, smart).endsWith(
                """  "playlists": [],
  "smartPlaylists": [
    { "name": "Old", "order": "longestUnheard", "limit": 50, "rules": [
      { "thing": "lastHeard", "comparison": "notInTheLast", "number": 90 }
    ] }
  ]
}
""",
            ),
        )
    }

    // Spec 024, AC-7
    @Test
    fun `names the copy by the date`() {
        assertEquals("blaster-backup-2026-01-05.json", copyName(LocalDate.of(2026, 1, 5)))
    }

    // Spec 024, AC-5
    @Test
    fun `leaves no copy where it cannot write`() {
        val directory = folder.newFile("export")

        assertThrows(IOException::class.java) { writeCopy(directory, "blaster-backup-2026-12-26.json", "{}") }
        assertFalse(File(directory, "blaster-backup-2026-12-26.json").exists())
    }

    // Spec 038, NFR-6
    @Test
    fun `keeps a playlist shared a moment ago and drops an old one`() {
        val directory = File(folder.root, "playlists")
        val old = writeCopy(directory, "old.m3u8", "old", ::isOld)
        old.setLastModified(System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L)
        writeCopy(directory, "first.m3u8", "one", ::isOld)
        writeCopy(directory, "second.m3u8", "two", ::isOld)

        assertEquals(listOf("first.m3u8", "second.m3u8"), directory.list()?.sorted())
    }

    @Test
    fun `keeps only the last copy, in UTF-8`() {
        val directory = File(folder.root, "export")
        writeCopy(directory, "blaster-backup-2026-12-25.json", "one")
        writeCopy(directory, "blaster-backup-2026-12-26.json", "two")
        val copy = writeCopy(directory, "blaster-backup-2026-12-26.json", "ñ 🎵")

        assertEquals(listOf(copy.name), directory.list()?.toList())
        assertEquals("ñ 🎵", String(copy.readBytes(), Charsets.UTF_8))
    }

    private fun song(
        name: String,
        title: String,
        artists: List<String> = listOf("Nina"),
        albumId: String,
        available: Boolean = true,
    ) = Song(
        id = name,
        title = title,
        artists = artists,
        albumId = albumId,
        path = "primary:Music/$name.opus",
        available = available,
    )

    private fun album(id: String, title: String, songs: List<Song>) =
        Album(id, title, listOf("Nina"), null, emptyList(), null, songs)
}
