// Defends against songs lost, repeated or out of order in a playlist, with no error anywhere.
package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistsTest {
    private val one = song("one")
    private val two = song("two")
    private val three = song("three")

    // Spec 008, AC-5 AC-12
    @Test
    fun `refuses blank and repeated names`() {
        val others = listOf("Road", "ñandú")
        fun check(name: String) = checkName(name, others, "Favorites")

        assertEquals(NameCheck.Blank, check(""))
        assertEquals(NameCheck.Blank, check("   "))
        assertEquals(NameCheck.Taken, check(" road "))
        assertEquals(NameCheck.Taken, check("ÑANDÚ"))
        assertEquals(NameCheck.Taken, check("favorites"))
        assertEquals(NameCheck.Fine, check("Chill"))
    }

    // Spec 008, AC-12 AC-15
    @Test
    fun `adds only the missing songs, first, in the order sent and once`() {
        assertEquals(listOf("a", "c", "b"), withAdded(listOf("b"), listOf("a", "b", "c", "a")))
        assertEquals(listOf("a"), withAdded(listOf("a"), emptyList()))
    }

    // Spec 008, AC-3 AC-15
    @Test
    fun `puts several songs before those a playlist had, one of them already in it`() =
        withPlaylists { playlists, dao, _, _ ->
            playlists.send(listOf(two, three), listOf(1)).await()
            playlists.paths(1) { it.size == 2 }

            assertTrue(playlists.send(listOf(one, three), listOf(1)).await())

            assertEquals(listOf(one.path, two.path, three.path), dao.paths(1))
        }

    // Spec 008, AC-12 AC-15
    @Test
    fun `holds an album already only with all the songs sent`() {
        assertTrue(allIn(listOf(one, two), listOf(two.path, "other", one.path)))
        assertFalse(allIn(listOf(one, two), listOf(one.path)))
    }

    // Spec 008, AC-12
    @Test
    fun `moves a song and leaves the rest in order, the unavailable one too`() {
        val saved = listOf("a", "gone", "b", "c")

        assertEquals(listOf("c", "a", "gone", "b"), moved(saved, "c", 0))
        assertEquals(listOf("gone", "b", "c", "a"), moved(saved, "a", 3))
        assertEquals(listOf("a", "b", "gone", "c"), moved(saved, "b", 1))
        assertEquals(saved, moved(saved, "gone", 1))
        assertEquals(saved, moved(saved, "not there", 0))
        assertEquals(listOf("a", "b", "c"), without(saved, "gone"))
    }

    // Spec 008, AC-12
    @Test
    fun `keeps a song that cannot be played in its place and out of the queue`() {
        val gone = song("gone", available = false)
        val removed = song("removed", available = false)
        val library = Library(
            listOf(Album("1", "Orbits", listOf("Nina"), null, emptyList(), null, listOf(one, gone))),
            removed = listOf(removed),
        )
        val unknown = "primary:Music/Band/Not.scanned.opus"

        val songs = songsAt(listOf(gone.path, one.path, removed.path, unknown), library, "Unknown artist")

        assertEquals(listOf("gone", "one", "removed", "Not.scanned"), songs.map { it.title })
        assertEquals(listOf(false, true, false, false), songs.map { it.available })
        assertEquals(listOf(one), playableOf(songs))
    }

    // Spec 008, AC-12
    @Test
    fun `keeps two changes made one after the other`() = withPlaylists { playlists, _, _, _ ->
        playlists.send(listOf(one, two, three), listOf(1)).await()
        val first = playlists.remove(1, one.path)
        val second = playlists.move(1, three.path, 0)

        assertTrue(first.await() && second.await())
        assertEquals(listOf(three.path, two.path), playlists.paths(1) { it.size == 2 })
    }

    // Spec 008, AC-3 AC-4 AC-12
    @Test
    fun `sends songs to two playlists and a new one`() = withPlaylists { playlists, dao, added, _ ->
        assertTrue(playlists.send(listOf(one), listOf(1, 2), " Night ").await())

        assertEquals(listOf("Chill", "Night", "Road"), playlists.all.first { it?.size == 3 }?.map { it.name })
        listOf(1L, 2L, 3L).forEach { assertEquals(listOf(one.path), dao.paths(it)) }
        assertEquals(listOf(listOf("Chill", "Road", "Night")), added)
    }

    // Spec 008, AC-16
    @Test
    fun `renames a playlist and keeps its songs`() = withPlaylists { playlists, dao, _, _ ->
        playlists.send(listOf(two, one), listOf(1)).await()

        assertTrue(playlists.rename(1, " Autumn ").await())

        assertEquals(
            listOf("Autumn", "Chill"),
            playlists.all.first { lists -> lists?.any { it.name == "Autumn" } == true }?.map { it.name },
        )
        assertEquals(listOf(two.path, one.path), dao.paths(1))
    }

    // Spec 008, AC-12
    @Test
    fun `raises the notice and keeps what is saved when saving fails`() = withPlaylists { playlists, dao, added, failures ->
        playlists.send(listOf(one, two), listOf(1)).await()
        playlists.paths(1) { it.size == 2 }
        val before = playlists.all.value
        val sent = added.size
        dao.failing = true

        assertFalse(playlists.send(listOf(three), listOf(1, 2), "Night").await())
        assertFalse(playlists.remove(1, one.path).await())
        assertFalse(playlists.move(1, two.path, 0).await())
        assertFalse(playlists.rename(1, "Autumn").await())
        assertFalse(playlists.delete(1).await())
        // Spec 046, AC-13
        assertEquals(null, playlists.takeOut(1, listOf(one.path, two.path)).await())

        assertEquals(6, failures.size)
        assertEquals(before, playlists.all.value)
        assertEquals(sent, added.size)
    }

    private fun withPlaylists(
        block: suspend (Playlists, MemoryDao, List<List<String>>, List<Unit>) -> Unit,
    ) = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        val added = mutableListOf<List<String>>()
        val failures = mutableListOf<Unit>()
        val dao = MemoryDao("Road", "Chill")
        val playlists = Playlists(dao, scope, onAdded = { added += it }, onSaveFailed = { failures += Unit })
        playlists.all.first { it != null }
        block(playlists, dao, added, failures)
        scope.cancel()
    }

    private suspend fun Playlists.paths(id: Long, until: (List<String>) -> Boolean): List<String> =
        all.first { lists -> lists?.first { it.id == id }?.paths?.let(until) == true }!!.first { it.id == id }.paths

    private class MemoryDao(vararg names: String) : PlaylistDao {
        private val rows = MutableStateFlow(
            names.mapIndexed { index, name -> SavedPlaylist(PlaylistEntity(name, index + 1L), emptyList()) },
        )
        var failing = false

        override fun playlists() = rows

        override suspend fun saved() = rows.value

        override suspend fun paths(id: Long): List<String> =
            rows.value.first { it.playlist.id == id }.songs.sortedBy { it.position }.map { it.path }

        override suspend fun create(playlist: PlaylistEntity): Long {
            check(!failing) { "No space left" }
            val id = rows.value.size + 1L
            rows.value += SavedPlaylist(playlist.copy(id = id), emptyList())
            return id
        }

        override suspend fun insert(songs: List<PlaylistSongEntity>) {
            check(!failing) { "No space left" }
            songs.groupBy { it.playlistId }.forEach { (id, added) -> change(id) { it + added } }
        }

        override suspend fun clear(id: Long) {
            check(!failing) { "No space left" }
            change(id) { emptyList() }
        }

        override suspend fun rename(id: Long, name: String) {
            check(!failing) { "No space left" }
            rows.value = rows.value.map {
                if (it.playlist.id == id) it.copy(playlist = it.playlist.copy(name = name)) else it
            }
        }

        override suspend fun remove(id: Long) {
            check(!failing) { "No space left" }
            rows.value = rows.value.filterNot { it.playlist.id == id }
        }

        override suspend fun forget(id: Long) = Unit

        private fun change(id: Long, songs: (List<PlaylistSongEntity>) -> List<PlaylistSongEntity>) {
            rows.value = rows.value.map { if (it.playlist.id == id) it.copy(songs = songs(it.songs)) else it }
        }
    }

    private fun song(name: String, available: Boolean = true) =
        Song(id = name, title = name, artists = listOf("Nina"), path = "primary:Music/$name.opus", available = available)
}
