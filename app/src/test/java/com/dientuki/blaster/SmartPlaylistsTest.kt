// Defends against rules saved by half, and against a failure to read what was heard that passes for "never heard".
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val NOW = 100_000_000_000L
private const val PATH = "primary:a.opus"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SmartPlaylistsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database by lazy { openPlaylistDatabase(context) }
    private val scope = CoroutineScope(Job())

    private val song = Song(id = "1", title = "a", artists = listOf("Nina"), albumId = "1", path = PATH, added = NOW)
    private val library = Library(listOf(Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, listOf(song))))

    private val favorites = MutableStateFlow<List<String>?>(emptyList())
    private val listens = MutableStateFlow(emptyList<SongListens>())
    private var failing = false
    private val failed = mutableListOf<Boolean>()
    private var unread = 0

    private val playlists by lazy {
        SmartPlaylists(
            database = database,
            scope = scope,
            library = MutableStateFlow<Library?>(library),
            favorites = favorites,
            listened = ::listened,
            favoritesName = { "Favorites" },
            unknownArtists = emptySet(),
            onSaveFailed = { failed += it },
            onHeardFailed = { unread++ },
            log = {},
            now = { NOW },
        )
    }

    private fun listened(): Flow<List<SongListens>?> =
        if (failing) flow<List<SongListens>?> { throw IOException("gone") }.catch { emit(null) } else listens

    @After
    fun close() {
        scope.cancel()
        database.close()
    }

    private fun spec(thing: SmartThing, comparison: Comparison, number: Int = 0) =
        SmartSpec(listOf(SmartRule(thing, comparison, number)))

    private val never = spec(SmartThing.Times, Comparison.Never)

    private fun save(name: String, spec: SmartSpec, id: Long? = null) =
        runBlocking { playlists.save(id, name, spec).await() }

    private fun rules() = runBlocking { database.smart().saved().map { it.toSmart() }.map { it.name to it.spec } }

    private fun songs(until: (List<Song>?) -> Boolean) = runBlocking {
        withTimeout(10_000) {
            playlists.songs.first { map -> map != null && map.isNotEmpty() && until(map.values.first()) }!!.values.first()
        }
    }

    // Spec 042, AC-8
    @Test
    fun `saves nothing when a rule is refused, keeps the earlier ones and tells the caller`() {
        val id = save("Road", never)
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER refuse BEFORE INSERT ON smart_rule WHEN NEW.value = 'bad' BEGIN SELECT RAISE(ABORT, 'no'); END",
        )
        val bad = SmartSpec(listOf(SmartRule(SmartThing.Genre, Comparison.AnyOf, names = listOf("good", "bad"))))

        assertNull(save("Renamed", bad, id))
        assertNull(save("Other", bad))

        assertEquals(listOf("Road" to never), rules())
        assertEquals(listOf(true, true), failed)
    }

    // Spec 042, REQ-1
    @Test
    fun `has a new one in the list by the time it says it is saved`() {
        runBlocking { playlists.all.first { it != null } }

        repeat(20) {
            val id = save("Road $it", never)!!

            assertEquals(true, playlists.all.value.orEmpty().any { saved -> saved.id == id })
        }
    }

    // Spec 042, REQ-1
    @Test
    fun `refuses a name held by either kind or by Favorites, and edits one that is there`() {
        runBlocking { database.playlists().create(PlaylistEntity("Manual")) }
        val id = save("Smart", never)!!

        assertNull(save("manual", never))
        assertNull(save("SMART", never))
        assertNull(save("Favorites", never))
        assertEquals(id, save("smart", spec(SmartThing.Favorite, Comparison.Yes), id))
        assertNull(save("Ghost", never, id + 10))
        assertEquals(listOf("smart" to spec(SmartThing.Favorite, Comparison.Yes)), rules())
    }

    // Spec 042, REQ-8
    @Test
    fun `changes its songs when Favorites or what was heard does`() {
        save("Road", SmartSpec(listOf(SmartRule(SmartThing.Favorite, Comparison.No), never.rules.single())))
        assertEquals(listOf(song), songs { it?.size == 1 })

        favorites.value = listOf(PATH)
        songs { it?.isEmpty() == true }
        favorites.value = emptyList()
        songs { it?.size == 1 }
        listens.value = listOf(SongListens(PATH, 1, NOW))
        songs { it?.isEmpty() == true }
    }

    // Spec 042, AC-19
    @Test
    fun `still has the songs once nothing is looking, so Home keeps its place on coming back`() {
        save("Road", never)
        songs { it?.size == 1 }

        Thread.sleep(200)

        assertEquals(listOf(listOf(song)), playlists.songs.value?.values?.toList())
    }

    // Spec 042, NFR-4
    @Test
    fun `gives no songs and one notice when what was heard throws`() {
        failing = true
        save("Road", never)

        assertNull(songs { it == null })
        assertNull(songs { it == null })

        assertEquals(1, unread)
    }

    // Spec 042, NFR-4
    @Test
    fun `gives no notice when no rule needs what was heard`() {
        failing = true
        save("Road", spec(SmartThing.Favorite, Comparison.No))

        assertEquals(listOf(song), songs { it != null })
        assertEquals(0, unread)
    }

    // Spec 042, REQ-6 AC-10
    @Test
    fun `hands the number of the opening to what orders at random`() = runBlocking {
        playlists.seed.value = 5
        assertEquals(5L, playlists.facts.first().seed)
    }
}
