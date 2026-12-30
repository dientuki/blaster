// Defends against the times a song was heard being lost, repeated or given to another song, silently and for good.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class FollowedListensTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database by lazy { openPlaylistDatabase(context) }
    private val dao by lazy { database.listens() }

    @After
    fun close() {
        database.close()
    }

    private fun song(
        path: String,
        title: String = "Night",
        albumId: String = "1",
        available: Boolean = true,
        folder: String = "internal",
    ) = Song(
        id = "id-$path",
        title = title,
        artists = listOf("Nina"),
        albumId = albumId,
        folder = folder,
        path = path,
        available = available,
    )

    private fun album(id: String, title: String, vararg songs: Song) =
        Album(id, title, listOf("Nina"), null, emptyList(), null, songs.toList())

    private fun moved(library: Library, vararg heard: String, outOfReach: Set<String> = emptySet()) =
        movedPaths(heard.toList(), library, outOfReach, setOf("Unknown artist"))

    private val old = song("a/night.opus", available = false)

    // Spec 043, AC-11
    @Test
    fun `finds a lost path by its title, artists and album`() {
        val library = Library(listOf(album("1", "Dusk", old, song("b/renamed.opus"))))

        assertEquals(mapOf("a/night.opus" to "b/renamed.opus"), moved(library, "a/night.opus"))
    }

    // Spec 043, AC-11
    @Test
    fun `takes the same one every time between two that match, the one with the same file name first`() {
        val two = Library(listOf(album("1", "Dusk", old, song("c/two.opus"), song("b/one.opus"))))
        val named = Library(listOf(album("1", "Dusk", old, song("b/one.opus"), song("z/night.opus"))))

        assertEquals(mapOf("a/night.opus" to "b/one.opus"), moved(two, "a/night.opus"))
        assertEquals(mapOf("a/night.opus" to "z/night.opus"), moved(named, "a/night.opus"))
    }

    // Spec 043, AC-11
    @Test
    fun `gives nothing to a song of another album, or to a folder out of reach`() {
        val other = Library(listOf(album("1", "Dusk", old), album("2", "Dawn", song("b/night.opus", albumId = "2"))))
        val card = song("a/night.opus", available = false, folder = "card")
        val out = Library(listOf(album("1", "Dusk", card, song("b/night.opus"))))

        assertEquals(emptyMap<String, String>(), moved(other, "a/night.opus"))
        assertEquals(emptyMap<String, String>(), moved(out, "a/night.opus", outOfReach = setOf("card")))
    }

    // Spec 043, AC-11
    @Test
    fun `follows a song of a removed folder only when its album is known`() {
        val removed = song("card/night.opus", available = false, folder = "card")
        val unknownAlbum = song("card/other.opus", albumId = "9", available = false, folder = "card")
        val library = Library(listOf(album("1", "Dusk", song("b/night.opus"))), removed = listOf(removed, unknownAlbum))

        assertEquals(mapOf("card/night.opus" to "b/night.opus"), moved(library, "card/night.opus", "card/other.opus"))
    }

    // Spec 043, AC-11
    @Test
    fun `leaves a path the library knows nothing of`() {
        val library = Library(listOf(album("1", "Dusk", song("b/night.opus"))))

        assertEquals(emptyMap<String, String>(), moved(library, "x/night.opus"))
    }

    private fun following(library: Library, dao: ListenDao, failures: MutableList<Unit> = mutableListOf()) =
        FollowedListens(
            dao = dao,
            scope = CoroutineScope(Dispatchers.Unconfined),
            sources = { QueueSources(library, emptySet()) },
            unknownArtists = emptySet(),
            log = {},
            onFailed = { failures.add(Unit) },
            elapsed = { 0 },
        )

    private suspend fun all() = dao.between(Long.MIN_VALUE, Long.MAX_VALUE).first().associate { it.path to it.times }

    private suspend fun heard(vararg paths: String) = paths.forEachIndexed { at, path -> dao.insert(ListenEntity(path, at * 10L)) }

    private suspend fun Job.done() = join()

    // Spec 043, AC-11, NFR-6
    @Test
    fun `adds the times to those the song had, and keeps the total of each period`() = runBlocking {
        val library = Library(listOf(album("1", "Dusk", old, song("b/night.opus"))))
        heard("a/night.opus", "a/night.opus", "b/night.opus", "other")
        val before = listOf(0L to 15L, 15L to 100L).map { dao.count(it.first, it.second).first() }

        following(library, dao).follow().done()

        assertEquals(mapOf("b/night.opus" to 3, "other" to 1), all())
        assertEquals(before, listOf(0L to 15L, 15L to 100L).map { dao.count(it.first, it.second).first() })
    }

    // Spec 043, AC-9, NFR-4
    @Test
    fun `leaves what was heard as it was when a save fails half way`() = runBlocking {
        val second = song("a/day.opus", title = "Day", available = false)
        val library = Library(
            listOf(album("1", "Dusk", old, second, song("b/night.opus"), song("b/day.opus", title = "Day"))),
        )
        heard("a/day.opus", "a/night.opus")
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER break BEFORE UPDATE ON listen WHEN old.path = 'a/night.opus' " +
                "BEGIN SELECT RAISE(ABORT, 'no'); END",
        )
        val failures = mutableListOf<Unit>()

        following(library, dao, failures).follow().done()

        assertEquals(1, failures.size)
        assertEquals(mapOf("a/day.opus" to 1, "a/night.opus" to 1), all())
    }
}
