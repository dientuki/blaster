// Defends against a playlist that other players misread, or that Blaster reads short, without any error.
package com.dientuki.blaster

import java.time.OffsetDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistFileTest {
    private val unknown = setOf("Unknown artist", "Artista desconocido")
    private val night = song("primary:Music/night.opus", "Night\nShift 🎵", listOf("Los Cuarzos", "Nina"), 61)
    private val nameless = song("primary:Music/a.opus", "Ñandú", listOf("Artista desconocido"), 5)
    private val away = song("1234-ABCD:Music/away.opus", "Away - Home", listOf("Nina"), 200, available = false)
    private val hash = song("primary:#1/hits.opus", "Hits", listOf("Nina"), null)
    private val library = Library(
        listOf(Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, listOf(night, nameless, away, hash))),
    )

    // Spec 038, REQ-13 NFR-1
    @Test
    fun `writes a playlist other players read`() {
        val paths = listOf(night, nameless, away, hash).map { it.path } + "primary:Music/gone.mp3"

        assertEquals(
            "#EXTM3U\n" +
                "#EXTINF:61,Los Cuarzos, Nina - Night Shift 🎵\nMusic/night.opus\n" +
                "#EXTINF:5,Ñandú\nMusic/a.opus\n" +
                "#EXTINF:200,Nina - Away - Home\nMusic/away.opus\n" +
                "#EXTINF:-1,Nina - Hits\n./#1/hits.opus\n" +
                "#EXTINF:-1,gone\nMusic/gone.mp3\n",
            playlistText(paths, library, unknown),
        )
    }

    // Spec 038, NFR-2
    @Test
    fun `reads back what it writes`() {
        val entries = read(playlistText(listOf(night.path, hash.path), library, unknown))

        assertEquals(
            listOf(
                PlaylistEntry("Music/night.opus", 61, "Los Cuarzos, Nina - Night Shift 🎵"),
                PlaylistEntry("./#1/hits.opus", null, "Nina - Hits"),
            ),
            entries,
        )
    }

    // Spec 038, NFR-2
    @Test
    fun `reads what others write`() {
        val expected = listOf(PlaylistEntry("a.mp3"), PlaylistEntry("b.mp3"))

        assertEquals(expected, read("a.mp3\nb.mp3"))
        assertEquals(expected, read("\uFEFF#EXTM3U\r\n\r\n# comment\r\n#EXTVLCOPT:x\r\na.mp3\r\n\r\nb.mp3\r\n"))
        assertEquals(expected, read("a.mp3\rb.mp3\r"))
        assertEquals(
            listOf(PlaylistEntry("a.mp3", 12, "X - Y, Z"), PlaylistEntry("b.mp3", null, "B"), PlaylistEntry("c.mp3")),
            read("#EXTM3U\n#EXTINF:11.6,X - Y, Z\na.mp3\n#EXTINF:abc,B\nb.mp3\nc.mp3"),
        )
        assertEquals(PlaylistEntry("a.mp3", 3, "T"), read("#EXTM3U\n#EXTINF:3 tvg=\"x\",T\na.mp3")!!.single())
        assertEquals(PlaylistEntry("My Songs/x"), read("#EXTM3U\nMy Songs/x")!!.single())
    }

    // Spec 038, REQ-11 REQ-17 NFR-9
    @Test
    fun `refuses what is not a playlist`() {
        val song = javaClass.getResourceAsStream("/compilation.opus")!!.use { it.readBytes() }
        val copy = copyText(
            listOf(night.path),
            emptyList(),
            library,
            OffsetDateTime.of(2026, 12, 28, 1, 2, 3, 0, ZoneOffset.UTC),
        )

        assertNull(parsePlaylist(song))
        assertNull(parsePlaylist(ByteArray(0)))
        assertNull(read(copy))
        assertNull(read("#EXTM3U\n"))
        assertNull(read("#EXTM3U\n#EXT-X-VERSION:3\n#EXTINF:10,\nseg.ts"))
        assertNull(read("#EXTM3U\nhttp://radio/a\nrtsp://b/c"))
        assertNull(parsePlaylist(byteArrayOf('a'.code.toByte(), 0xE9.toByte(), '.'.code.toByte())))
        assertNull(read("a\u0000.mp3"))
        assertNull(read("#EXTM3U\n" + "a.mp3\n".repeat(50_001)))
        assertNull(parsePlaylist(ByteArray(MAX_PLAYLIST_BYTES + 1) { 'a'.code.toByte() }))
        assertEquals(50_000, read("#EXTM3U\n" + "a.mp3\n".repeat(50_000))!!.size)
        assertEquals(2, read("#EXTM3U\nhttp://radio/a\na.mp3")!!.size)
    }

    // Spec 038, REQ-14
    @Test
    fun `names the file after the playlist`() {
        assertEquals("Road trip 2.m3u8", playlistFileName("Road trip 2"))
        assertEquals("ACDC why.m3u8", playlistFileName(" .AC/DC: why?*\"<>|\\\u0001. "))
        assertEquals("playlist.m3u8", playlistFileName("///..."))
        assertEquals("playlist.m3u8", playlistFileName(""))
        assertEquals("ñ".repeat(100) + ".m3u8", playlistFileName("ñ".repeat(150)))
        assertEquals("a" + "🎵".repeat(49) + ".m3u8", playlistFileName("a" + "🎵".repeat(60)))
    }

    private fun read(text: String) = parsePlaylist(text.toByteArray())

    private fun song(path: String, title: String, artists: List<String>, seconds: Int?, available: Boolean = true) =
        Song(id = path, title = title, artists = artists, seconds = seconds, path = path, available = available)
}
