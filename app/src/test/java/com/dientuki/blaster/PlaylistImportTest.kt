// Defends against a playlist saved by half, saved without asking or never saved, none of which says anything.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val OWN = "blaster.export"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PlaylistImportTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database by lazy { openPlaylistDatabase(context) }

    private val night = Song(id = "1", title = "Night", artists = listOf("Nina"), albumId = "1", path = "primary:a.opus")
    private val library = Library(listOf(Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, listOf(night))))

    private val done = mutableListOf<Pair<String, Int>>()
    private val refused = mutableListOf<Int>()

    private val imports by lazy {
        PlaylistImport(
            resolver = context.contentResolver,
            ownAuthority = OWN,
            database = database,
            scope = CoroutineScope(Dispatchers.Default),
            library = { QueueSources(library, emptySet()) },
            firstVolume = { "primary" },
            unknownArtists = emptySet(),
            favoritesName = { "Favorites" },
            unnamedName = { "Imported playlist" },
            onDone = { name, missing -> done += name to missing },
            onRefused = { refused += it },
            log = {},
        )
    }

    @After
    fun close() {
        database.close()
    }

    // Spec 038, REQ-1 REQ-4
    @Test
    fun `saves a free name from the picker without asking`() {
        open("Road.m3u8", "a.mp3\ngone.mp3")

        assertNull(imports.question.value)
        assertEquals(listOf("Road" to listOf("primary:a.opus", "primary:gone.mp3")), playlists())
        assertEquals(listOf("Road" to 1), done)
    }

    // Spec 038, REQ-4 AC-5
    @Test
    fun `asks for a taken name and does what is answered`() {
        create("Road", "primary:b.opus")

        open("road.m3u8", "a.opus")
        assertEquals(ImportQuestion("road", true), imports.question.value)
        imports.cancel()
        assertEquals(listOf("Road" to listOf("primary:b.opus")), playlists())

        open("road.m3u8", "a.opus")
        answer(ImportAnswer.Copy)
        open("road.m3u8", "a.opus")
        answer(ImportAnswer.Join)

        assertEquals(
            listOf("Road" to listOf("primary:b.opus", "primary:a.opus"), "road (2)" to listOf("primary:a.opus")),
            playlists(),
        )
        assertEquals(listOf("road (2)" to 0, "Road" to 0), done)
    }

    // Spec 038, REQ-19 AC-14
    @Test
    fun `always asks for a file of another app`() {
        open("Road.m3u8", "a.opus", fromApp = true)

        assertEquals(ImportQuestion("Road", false), imports.question.value)
        assertEquals(emptyList<Pair<String, List<String>>>(), playlists())
        answer(ImportAnswer.Import)
        assertEquals(listOf("Road" to listOf("primary:a.opus")), playlists())
    }

    // Spec 038, REQ-4
    @Test
    fun `creates the playlist deleted while it asked`() {
        val id = create("Road", "primary:b.opus")
        open("Road.m3u8", "a.opus")
        runBlocking { database.playlists().delete(id) }
        answer(ImportAnswer.Join)

        assertEquals(listOf("Road" to listOf("primary:a.opus")), playlists())
    }

    // Spec 038, REQ-4
    @Test
    fun `lets a second file take the place of the first`() {
        open("One.m3u8", "a.opus", fromApp = true)
        open("Two.m3u8", "a.opus", fromApp = true)
        answer(ImportAnswer.Import)
        answer(ImportAnswer.Import)

        assertEquals(listOf("Two" to listOf("primary:a.opus")), playlists())
    }

    // Spec 038, REQ-2 REQ-5
    @Test
    fun `names a file with no name and one called as Favorites`() {
        open(".m3u8", "a.opus")
        open("favorites.m3u8", "a.opus")

        assertEquals(listOf("favorites (2)", "Imported playlist"), playlists().map { it.first })
    }

    // Spec 038, REQ-17 REQ-18 AC-15 NFR-9
    @Test
    fun `refuses what cannot be read and what is not a content address`() {
        val failing = object : InputStream() {
            override fun read(): Int = throw IOException("gone")
        }
        open(register("x/Fail.m3u8") { failing }, fromApp = true)
        open(Uri.parse("content://nobody/gone.m3u8"), fromApp = true)
        open(Uri.parse("file:///data/data/x.m3u8"), fromApp = true)
        open(Uri.parse("content://$OWN/export/x.m3u8"), fromApp = true)
        open("Song.m3u8", "{}", fromApp = true)

        assertEquals(
            List(4) { R.string.playlist_import_failed } + R.string.playlist_import_invalid,
            refused,
        )
        assertNull(imports.question.value)
        assertEquals(emptyList<Pair<String, List<String>>>(), playlists())
    }

    // Spec 042, REQ-15
    @Test
    fun `takes the next free name with no question when a smart playlist has the name`() {
        runBlocking { database.smart().create(SmartPlaylistEntity("Road", SmartOrder.Name, 0)) }

        open("road.m3u8", "a.opus")
        open("Road.m3u8", "a.opus", fromApp = true)
        answer(ImportAnswer.Import)

        assertEquals(listOf("road (2)" to listOf("primary:a.opus"), "Road (3)" to listOf("primary:a.opus")), playlists())
    }

    // Spec 038, AC-12 NFR-4
    @Test
    fun `saves nothing when a song is refused halfway`() {
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER refuse BEFORE INSERT ON playlist_song WHEN NEW.path = 'primary:bad.mp3' " +
                "BEGIN SELECT RAISE(ABORT, 'no'); END",
        )

        open("Road.m3u8", "a.opus\nbad.mp3")

        assertEquals(listOf(R.string.playlist_import_failed), refused)
        assertEquals(emptyList<Pair<String, List<String>>>(), playlists())
        assertEquals(emptyList<Pair<String, Int>>(), done)
    }

    private fun register(name: String, stream: () -> InputStream): Uri {
        val uri = Uri.parse("content://files/$name")
        shadowOf(context.contentResolver).registerInputStreamSupplier(uri, stream)
        return uri
    }

    private fun open(name: String, text: String, fromApp: Boolean = false) =
        open(register(name) { ByteArrayInputStream(text.toByteArray()) }, fromApp)

    private fun open(uri: Uri, fromApp: Boolean) {
        runBlocking { joinAll(imports.open(uri, fromApp)) }
    }

    private fun answer(answer: ImportAnswer) {
        runBlocking { imports.answer(answer).join() }
    }

    private fun create(name: String, vararg paths: String): Long = runBlocking {
        val id = database.playlists().create(PlaylistEntity(name))
        database.playlists().rewrite(id) { paths.toList() }
        id
    }

    private fun playlists() = runBlocking {
        database.playlists().saved().map { it.toPlaylist() }.map { it.name to it.paths }.sortedBy { it.first.lowercase() }
    }
}
