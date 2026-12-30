// Defends against a good copy refused, a bad one accepted and an import saved by half, none of which says anything.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val AWKWARD = "\"a\\b\"\nc\td\u0001 ñandú 夜 🎵 /"
private val EVERY_RULE = listOf(
    SmartRule(SmartThing.Genre, Comparison.AnyOf, names = listOf("Metal", "Punk")),
    SmartRule(SmartThing.Artist, Comparison.NoneOf, names = listOf("Nina \"x\"")),
    SmartRule(SmartThing.Year, Comparison.Is, 2004),
    SmartRule(SmartThing.Added, Comparison.BeforeLast, 7),
    SmartRule(SmartThing.Times, Comparison.Never),
    SmartRule(SmartThing.Heard, Comparison.NotInLast, 90),
    SmartRule(SmartThing.Favorite, Comparison.No),
)
private const val EMPTY_COPY = """{"app":"Blaster","format":1,"favorites":[],"playlists":[]}"""

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ImportFileTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database by lazy { openPlaylistDatabase(context) }

    private val night = Song(id = "1", title = AWKWARD, artists = listOf("Nina"), albumId = "1", path = "p/night.opus")
    private val library = Library(listOf(Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, listOf(night))))

    @After
    fun close() {
        database.close()
    }

    // Spec 035, AC-12
    @Test
    fun `reads back what the export writes`() {
        val text = copyText(
            listOf(night.path),
            listOf(Playlist(1, AWKWARD, listOf("p/gone.opus")), Playlist(2, "Empty", emptyList())),
            library,
            OffsetDateTime.of(2026, 12, 28, 1, 2, 3, 0, ZoneOffset.UTC),
        )

        assertEquals(
            CopyRead.Copy(
                BlasterCopy(
                    favorites = listOf(CopySong(night.path, AWKWARD, listOf("Nina"), "Dusk")),
                    playlists = listOf(
                        CopyPlaylist(AWKWARD, listOf(CopySong("p/gone.opus"))),
                        CopyPlaylist("Empty", emptyList()),
                    ),
                ),
            ),
            read(text),
        )
    }

    // Spec 035, REQ-14
    @Test
    fun `skips what it does not know`() {
        val text = """{"extra":{"a":[1,{"b":null}]},"app":"Blaster","format":1,
            "favorites":[{"path":"p","rating":5}],"playlists":[{"name":"R","songs":[],"colour":"red"}]}"""

        assertEquals(
            CopyRead.Copy(BlasterCopy(listOf(CopySong("p")), listOf(CopyPlaylist("R", emptyList())))),
            read(text),
        )
    }

    // Spec 035, REQ-13 NFR-8
    @Test
    fun `refuses what is not a copy`() {
        val song = javaClass.getResourceAsStream("/compilation.opus")!!.use { it.readBytes() }
        val refused = listOf(
            """{"name":"other"}""",
            """{"app":"Blaster","format":1,"favorites":[]}""",
            """{"app":"Other","format":1,"favorites":[],"playlists":[]}""",
            """{"app":"Blaster","format":0,"favorites":[],"playlists":[]}""",
            """{"app":"Blaster","format":"1","favorites":[],"playlists":[]}""",
            """{"app":"Blaster","format":1,"favorites":[{}],"playlists":[]}""",
            """{"app":"Blaster","format":1,"favorites":[],"playlists":[{"name":" ","songs":[]}]}""",
            "",
            EMPTY_COPY.dropLast(5),
            "$EMPTY_COPY x",
            "$EMPTY_COPY{}",
            "[".repeat(100_000) + "]".repeat(100_000),
            """{"app":"Blaster","format":1,"x":""" + "[".repeat(100_000),
        )

        refused.forEach { assertEquals(it.take(60), CopyRead.NotACopy, read(it)) }
        assertEquals(CopyRead.NotACopy, readCopy({ ByteArrayInputStream(song) }))
        assertEquals(CopyRead.NotACopy, readCopy({ ByteArrayInputStream(EMPTY_COPY.toByteArray()) }, limit = 10))
    }

    // Spec 035, REQ-14
    @Test
    fun `asks for a newer app, also when the rest cannot be understood`() {
        assertEquals(CopyRead.Newer, read("""{"app":"Blaster","format":2,"favorites":[],"playlists":[]}"""))
        assertEquals(CopyRead.Newer, read("""{"app":"Blaster","favorites":{"new":1},"format":2}"""))
        assertEquals(CopyRead.Newer, read("""{"app":"Blaster","format":3, not json"""))
    }

    // Spec 035, REQ-15
    @Test
    fun `tells a source that fails from a damaged copy`() {
        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("gone")
        }

        assertEquals(CopyRead.Failed, readCopy({ failing }))
        assertEquals(CopyRead.Failed, readCopy({ null }))
        assertEquals(CopyRead.Failed, readCopy({ throw SecurityException() }))
    }

    // Spec 035, REQ-6 NFR-3
    @Test
    fun `saves favorites in the order of the copy, and once`() {
        val copy = copy("""[{"path":"a"},{"path":"b"},{"path":"c"}]""", """[{"name":"Road","songs":[{"path":"b"},{"path":"a"}]}]""")

        assertEquals(0, import(copy))
        assertEquals(listOf("a", "b", "c"), favorites())
        assertEquals(listOf("Road" to listOf("b", "a")), playlists())
        import(copy)
        assertEquals(listOf("a", "b", "c"), favorites())
        assertEquals(listOf("Road" to listOf("b", "a")), playlists())
    }

    // Spec 035, REQ-6
    @Test
    fun `saves new favorites after those there were`() {
        runBlocking { database.favorites().insert(listOf(FavoriteEntity("old"), FavoriteEntity("newer"))) }

        import(copy("""[{"path":"a"},{"path":"old"},{"path":"b"}]""", "[]"))

        assertEquals(listOf("newer", "old", "a", "b"), favorites())
    }

    // Spec 035, AC-11 NFR-1
    @Test
    fun `saves nothing when a song of the last playlist is refused`() {
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER refuse BEFORE INSERT ON playlist_song WHEN NEW.path = 'bad' BEGIN SELECT RAISE(ABORT, 'no'); END",
        )
        val refused = mutableListOf<CopyRead>()

        import(
            copy("""[{"path":"a"}]""", """[{"name":"One","songs":[{"path":"a"}]},{"name":"Two","songs":[{"path":"bad"}]}]"""),
            refused,
        )

        assertEquals(listOf<CopyRead>(CopyRead.Failed), refused)
        assertEquals(emptyList<String>(), favorites())
        assertEquals(emptyList<Pair<String, List<String>>>(), playlists())
    }

    // Spec 042, REQ-16 AC-11
    @Test
    fun `brings back every rule, order and limit, and once`() {
        val smart = SmartOrder.entries.mapIndexed { at, order ->
            SmartPlaylist(at.toLong(), "$AWKWARD $order", SmartSpec(EVERY_RULE, order, SMART_LIMITS[at % SMART_LIMITS.size]))
        }
        val text = copyText(emptyList(), emptyList(), library, OffsetDateTime.of(2026, 12, 28, 1, 2, 3, 0, ZoneOffset.UTC), smart)

        assertEquals(
            CopyRead.Copy(BlasterCopy(emptyList(), emptyList(), smart.map { CopySmart(it.name, it.spec) })),
            read(text),
        )
        import(text)
        import(text)
        assertEquals(smart.map { it.name to it.spec }.toSet(), smartSaved().toSet())
        assertEquals(smart.size, smartSaved().size)
    }

    // Spec 042, REQ-16
    @Test
    fun `leaves out a smart playlist it cannot understand and refuses a damaged one`() {
        fun smart(rules: String, order: String = "name") =
            """{"name":"R","order":"$order","limit":0,"rules":[$rules]}"""
        val good = """{"thing":"year","comparison":"after","number":2000}"""
        fun text(vararg entries: String) =
            """{"app":"Blaster","format":1,"favorites":[],"playlists":[],"smartPlaylists":[${entries.joinToString()}]}"""

        val unknown = text(
            smart(good),
            smart("""{"thing":"mood","comparison":"is","number":1}"""),
            smart("""{"thing":"year","comparison":"anyOf","number":1}"""),
            smart(good, "shuffled"),
        )
        val read = (read(unknown) as CopyRead.Copy).copy
        assertEquals(1 to 3, read.smart.size to read.skipped)

        listOf(
            text("""{"name":"R","limit":0,"rules":[]}"""),
            text(smart("""{"thing":"genre","comparison":"anyOf"}""")),
            text(smart("""{"thing":"year","comparison":"after","number":"2000"}""")),
            text("""{"name":" ","order":"name","limit":0,"rules":[]}"""),
        ).forEach { assertEquals(it, CopyRead.NotACopy, read(it)) }
    }

    private fun smartSaved() = runBlocking {
        database.smart().saved().map { it.toSmart() }.map { it.name to it.spec }
    }

    private fun read(text: String) = readCopy({ ByteArrayInputStream(text.toByteArray()) })

    private fun copy(favorites: String, playlists: String) =
        """{"app":"Blaster","format":1,"favorites":$favorites,"playlists":$playlists}"""

    private fun import(text: String, refused: MutableList<CopyRead> = mutableListOf()): Int? {
        var missing: Int? = null
        val copyImport = CopyImport(
            database = database,
            scope = CoroutineScope(Dispatchers.Default),
            library = { QueueSources(Library(emptyList()), emptySet()) },
            unknownArtists = emptySet(),
            favoritesName = { "Favorites" },
            onDone = { missing = 0 },
            onRefused = { refused += it },
            log = {},
        )
        copyImport.start { ByteArrayInputStream(text.toByteArray()) }
        runBlocking { copyImport.running.first { !it } }
        return missing
    }

    private fun favorites() = runBlocking { database.favorites().read() }

    private fun playlists() = runBlocking {
        database.playlists().saved().map { it.toPlaylist() }.map { it.name to it.paths }.sortedBy { it.first }
    }
}
