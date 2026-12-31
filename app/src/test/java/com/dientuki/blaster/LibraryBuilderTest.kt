// Defends against music missing, repeated, out of order or in the wrong album, and against a song
// greyed or hidden when it should not be.
package com.dientuki.blaster

import com.dientuki.blaster.tags.readOpusDurationMs
import com.dientuki.blaster.tags.readOpusTags
import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val INTERNAL = "internal"
private const val CARD = "card"

class LibraryBuilderTest {
    private val names = UnknownNames("Unknown artist", "Unknown album", "Various artists")
    private var nextId = 0L

    // Spec 007, AC-2
    @Test
    fun `lists a compilation once under each of its artists`() {
        val library = build(listOf(fixture("compilation.opus", albumId = 1), fixture("second_disc.opus", albumId = 2)))

        listOf("Hagi", "Furukawa Nobuo").forEach { artist ->
            val albums = library.artist(artist)!!.albums.filter { it.title == "Hagi plays J.S.Bach" }
            assertEquals(listOf(listOf("Various Artists")), albums.map { it.artists })
        }
    }

    // Spec 007, AC-2
    @Test
    fun `lists an album under every genre of its songs`() {
        val library = build(listOf(fixture("compilation.opus", albumId = 1), fixture("second_disc.opus", albumId = 2)))

        listOf("Progressive metal", "Progressive rock", "Rock", "Rock opera").forEach { genre ->
            assertEquals(listOf("2"), library.genre(genre)!!.albums.map { it.id })
        }
    }

    @Test
    fun `keeps equal titles by different artists apart`() {
        val library = build(
            listOf(
                song(albumId = 1, album = AlbumKey("Greatest Hits", listOf("Queen"))),
                song(albumId = 2, album = AlbumKey("Greatest Hits", listOf("ABBA"))),
            ),
        )

        assertEquals(listOf("Greatest Hits", "Greatest Hits"), library.albums.map { it.title })
        assertEquals(listOf(1, 1), library.albums.map { it.songs.size })
    }

    @Test
    fun `orders an album by disc and track, songs with no number last`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val library = build(
            listOf(
                song("Second disc", albumId = 1, album = album, disc = 2, track = 1),
                song("Zed, no number", albumId = 1, album = album),
                song("Two", albumId = 1, album = album, disc = 1, track = 2),
                song("Ant, no number", albumId = 1, album = album),
                song("One", albumId = 1, album = album, track = 1),
            ),
        )

        assertEquals(
            listOf("One", "Two", "Ant, no number", "Zed, no number", "Second disc"),
            library.albums.single().songs.map { it.title },
        )
    }

    @Test
    fun `takes the year of the first song that has one and the genres of all`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val library = build(
            listOf(
                song(albumId = 1, album = album, track = 2, year = 2020, genres = listOf("Pop", "Rock")),
                song(albumId = 1, album = album, track = 1, genres = listOf("Rock")),
                song(albumId = 1, album = album, track = 3, year = 1999, genres = listOf("Folk")),
            ),
        )

        assertEquals(2020, library.albums.single().year)
        assertEquals(listOf("Rock", "Pop", "Folk"), library.albums.single().genres)
    }

    // Spec 047, AC-6
    @Test
    fun `takes a year of 0 as none, and the year of the next song`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val alone = build(listOf(song(albumId = 1, album = album, year = 0)))
        val followed = build(
            listOf(
                song(albumId = 1, album = album, track = 1, year = 0),
                song(albumId = 1, album = album, track = 2, year = 1994),
            ),
        )

        assertNull(alone.albums.single().year)
        assertEquals(listOf(NO_DECADE), alone.decades.map { it.key })
        assertEquals(1994, followed.albums.single().year)
    }

    // Spec 047, AC-5
    @Test
    fun `puts an album whose songs have different years in one decade, whole`() {
        val album = AlbumKey("Mix", emptyList())
        val library = build(
            listOf(
                song("Old", albumId = 1, album = album, track = 1, year = 1994, compilation = true),
                song("New", albumId = 1, album = album, track = 2, year = 2003, compilation = true),
            ),
        )

        assertEquals(listOf("1990"), library.decades.map { it.key })
        assertEquals(2, library.decade("1990")!!.music.songCount)
    }

    // Spec 047, AC-16
    @Test
    fun `puts the real files in their decades`() {
        val library = build(listOf(fixture("compilation.opus", albumId = 1), fixture("second_disc.opus", albumId = 2)))

        assertEquals(listOf("2"), library.decade("2010")!!.music.albums.map { it.id })
        assertEquals(listOf("1"), library.decade("2000")!!.music.albums.map { it.id })
    }

    @Test
    fun `gathers the songs with no album by their first artist`() {
        val library = build(
            listOf(
                song(artists = listOf("Queen", "Bowie")),
                song(artists = listOf("Queen")),
                song(artists = listOf("ABBA")),
                song(artists = emptyList()),
            ),
        )

        assertEquals(
            listOf("ABBA" to 1, "Queen" to 2, "Unknown artist" to 1),
            library.albums.map { it.artists.single() to it.songs.size }.sortedBy { it.first },
        )
        assertEquals(setOf("Unknown album"), library.albums.map { it.title }.toSet())
    }

    @Test
    fun `names what is missing`() {
        val library = build(listOf(song(title = null, artists = emptyList(), path = "primary:Music/Lost.track.opus")))
        val song = library.tracks.single()

        assertEquals("Lost.track", song.title)
        assertEquals(listOf("Unknown artist"), song.artists)
        assertEquals("Unknown artist", library.artists.single().name)
        assertNull(library.albums.single().year)
        assertNull(song.cover)
    }

    @Test
    fun `calls a compilation with no album artist various artists`() {
        val library = build(listOf(song(albumId = 1, album = AlbumKey("Mix", emptyList()), compilation = true)))

        assertEquals(listOf("Various artists"), library.albums.single().artists)
    }

    @Test
    fun `gives a song with no cover that of its album`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val library = build(
            listOf(
                song("Bare", albumId = 1, album = album, track = 1),
                song("Covered", albumId = 1, album = album, track = 2, coverHash = "abc"),
            ),
        )

        assertEquals(File("abc"), library.albums.single().cover)
        assertEquals(listOf(File("abc"), File("abc")), library.albums.single().songs.map { it.cover })
    }

    @Test
    fun `marks a missing file and a disconnected folder as unavailable`() {
        val library = build(
            listOf(
                song("Here"),
                song("Gone", found = false),
                song("Away", folder = CARD),
            ),
            mapOf(INTERNAL to true, CARD to false),
        )

        assertEquals(
            listOf("Away" to false, "Gone" to false, "Here" to true),
            library.tracks.map { it.title to it.available },
        )
    }

    @Test
    fun `leaves nothing of a removed folder`() {
        val library = build(
            listOf(
                song("Kept"),
                song("Removed", folder = CARD, artists = listOf("Gone"), genres = listOf("Lost")),
            ),
            mapOf(INTERNAL to true),
        )

        assertEquals(listOf("Kept"), library.tracks.map { it.title })
        assertNull(library.artist("Gone"))
        assertNull(library.genre("Lost"))
        assertEquals(1, library.albums.size)
    }

    // Spec 015, AC-9
    @Test
    fun `finds a song of a removed folder by its path`() {
        val path = "primary:Card/Removed.opus"
        val library = build(
            listOf(song("Kept"), song("Removed", folder = CARD, path = path, coverHash = "abc")),
            mapOf(INTERNAL to true),
        )

        val removed = library.songAt(path)!!
        assertEquals("Removed", removed.title)
        assertEquals(false, removed.available)
        assertEquals(File("abc"), removed.cover)
        assertEquals(listOf("Kept"), library.tracks.map { it.title })
    }

    // Spec 015, REQ-12
    @Test
    fun `prefers the song of a listed folder for a path`() {
        val path = "primary:Music/Twice.opus"
        val library = build(
            listOf(song("Listed", path = path), song("Removed", folder = CARD, path = path)),
            mapOf(INTERNAL to true),
        )

        assertEquals("Listed", library.songAt(path)!!.title)
        assertNull(library.songAt("primary:Music/Nothing.opus"))
    }

    // Spec 019, AC-14
    @Test
    fun `makes an album as new as its newest song, by date added and then by file`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val library = build(
            listOf(
                song("Old", albumId = 1, album = album, added = 10, modified = 900),
                song("Late", albumId = 1, album = album, added = 20, modified = 100),
                song("Later file", albumId = 1, album = album, added = 20, modified = 200),
            ),
        )

        assertEquals(20, library.albums.single().added)
        assertEquals(200, library.albums.single().firstModified)
    }

    // Spec 019, REQ-6 AC-12
    @Test
    fun `does not move an album whose files were replaced ahead of one added with it`() {
        val ahead = AlbumKey("Orbits", listOf("Nina"))
        val behind = AlbumKey("Comets", listOf("Nina"))
        val library = build(
            listOf(
                song("Ahead", albumId = 1, album = ahead, added = 10, modified = 200),
                song("Replaced", albumId = 2, album = behind, added = 10, modified = 900, firstModified = 100),
            ),
        )

        assertEquals(listOf("Orbits", "Comets"), library.recentlyAdded().map { it.title })
    }

    // Spec 021, REQ-7
    @Test
    fun `gives each song its own dates, not those of its album`() {
        val album = AlbumKey("Orbits", listOf("Nina"))
        val library = build(
            listOf(
                song("Old", albumId = 1, album = album, added = 10, modified = 900),
                song("Late", albumId = 1, album = album, added = 20, modified = 100),
            ),
        )

        assertEquals(
            listOf("Late" to (20L to 100L), "Old" to (10L to 900L)),
            library.tracks.map { it.title to (it.added to it.firstModified) },
        )
    }

    // Spec 020, REQ-5
    @Test
    fun `gives an album its album gain only when every song has one`() {
        val whole = AlbumKey("Orbits", listOf("Nina"))
        val partial = AlbumKey("Comets", listOf("Nina"))
        val library = build(
            listOf(
                song("One", albumId = 1, album = whole, albumGain = -3.0),
                song("Two", albumId = 1, album = whole, albumGain = -3.0),
                song("Three", albumId = 2, album = partial, albumGain = -4.0),
                song("Gone", albumId = 2, album = partial, found = false),
                song("Loose", albumGain = -5.0),
            ),
        )

        assertEquals(
            mapOf("Loose" to null, "One" to -3.0, "Three" to null, "Gone" to null, "Two" to -3.0),
            library.tracks.associate { it.title to it.albumGainDb },
        )
    }

    // Spec 030, NFR-2
    @Test
    fun `keeps the id of the album of a song with no album when the unknown artist is named otherwise`() {
        val songs = listOf(song(artists = emptyList()), song("Other", artists = emptyList()))
        val spanish = UnknownNames("Artista desconocido", "Álbum desconocido", "Varios artistas")

        val english = build(songs).albums.map { it.id }

        assertEquals(english, buildLibrary(songs, mapOf(INTERNAL to true), spanish, ::File).albums.map { it.id })
    }

    // Spec 030, NFR-2
    @Test
    fun `finds the unknown artist by its name in either language`() {
        val spanish = UnknownNames(
            "Artista desconocido",
            "Álbum desconocido",
            "Varios artistas",
            setOf("Unknown artist", "Artista desconocido"),
        )

        val library = buildLibrary(listOf(song(artists = emptyList())), mapOf(INTERNAL to true), spanish, ::File)

        assertEquals("Artista desconocido", library.artist("Unknown artist")?.name)
        assertEquals("Artista desconocido", library.artist("Artista desconocido")?.name)
        assertNull(library.artist("Nina"))
    }

    // Spec 042, AC-5
    @Test
    fun `marks a file a scan no longer saw, and not one whose folder is out`() {
        val gone = song("gone").let { ScannedSong(it.id, it.row, it.file, it.albumId, found = false) }
        val library = build(listOf(gone, song("away")), mapOf(INTERNAL to false))

        assertEquals(
            listOf("away" to (true to false), "gone" to (false to false)),
            library.tracks.map { it.title to (it.found to it.available) },
        )
    }

    private fun build(songs: List<ScannedSong>, folders: Map<String, Boolean> = mapOf(INTERNAL to true)) =
        buildLibrary(songs, folders, names, ::File)

    private fun fixture(name: String, albumId: Long): ScannedSong {
        val file = File(javaClass.getResource("/$name")!!.toURI())
        val tags = file.inputStream().use { readOpusTags(it)!! }
        val row = songRow(tags, RandomAccessFile(file, "r").use { readOpusDurationMs(it.channel) })
        return ScannedSong(++nextId, row, ScanFile(INTERNAL, "primary:Music/$name", 0, 0), albumId, true)
    }

    private fun song(
        title: String? = "Song",
        artists: List<String> = listOf("Nina"),
        genres: List<String> = emptyList(),
        albumId: Long? = null,
        album: AlbumKey? = null,
        track: Int? = null,
        disc: Int? = null,
        year: Int? = null,
        compilation: Boolean = false,
        coverHash: String? = null,
        folder: String = INTERNAL,
        path: String = "primary:Music/$title.opus",
        found: Boolean = true,
        added: Long = 0,
        modified: Long = 0,
        firstModified: Long = modified,
        albumGain: Double? = null,
    ): ScannedSong {
        val row = SongRow(title, artists, genres, album, track, disc, year, compilation, null, null, albumGain, coverHash)
        return ScannedSong(++nextId, row, ScanFile(folder, path, 0, modified), albumId, found, added, firstModified)
    }
}
