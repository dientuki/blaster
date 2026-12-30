// Defends against favorites lost, repeated, out of order or shown as something they are not.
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

class FavoritesTest {
    private val one = song("one")
    private val two = song("two")
    private val three = song("three")
    private val album = listOf(one, two, three)

    // Spec 015, AC-10
    @Test
    fun `holds an album only with all its songs`() {
        assertTrue(allIn(album, listOf(three.path, "other", one.path, two.path)))
        assertFalse(allIn(album, listOf(one.path, two.path)))
        assertFalse(allIn(emptyList(), listOf(one.path)))
    }

    // Spec 015, AC-10 AC-13
    @Test
    fun `adds only the missing songs, once, last one first`() {
        assertEquals(listOf(three.path, one.path), missingFrom(album + three, listOf(two.path)))
        assertEquals(emptyList<String>(), missingFrom(album, album.map { it.path }))
    }

    // Spec 015, AC-10
    @Test
    fun `keeps a song that cannot be played in its place`() {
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
        assertEquals(listOf("Unknown artist"), songs.last().artists)
        assertEquals(unknown, songs.last().path)
    }

    // Spec 015, AC-11
    @Test
    fun `raises the notice and keeps what is saved when saving fails`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var failures = 0
        val favorites = Favorites(FailingDao(listOf(one.path)), scope) { failures++ }
        favorites.paths.first { it != null }

        assertFalse(favorites.toggle(listOf(two)).await())
        assertFalse(favorites.toggle(listOf(one)).await())

        assertEquals(2, failures)
        assertEquals(listOf(one.path), favorites.paths.value)
        scope.cancel()
    }

    // Spec 046, AC-13
    @Test
    fun `changes nothing and raises the notice when a change to several songs cannot be saved`() = runBlocking {
        val scope = CoroutineScope(coroutineContext + Job())
        var failures = 0
        val favorites = Favorites(FailingDao(listOf(one.path)), scope) { failures++ }
        favorites.paths.first { it != null }

        assertEquals(null, favorites.add(album).await())
        assertEquals(null, favorites.remove(album.map { it.path }).await())
        assertEquals(null, favorites.change(album).await())
        assertFalse(favorites.putBack(listOf(one.path), listOf(two.path)).await())

        assertEquals(4, failures)
        assertEquals(listOf(one.path), favorites.paths.value)
        scope.cancel()
    }

    private class FailingDao(saved: List<String>) : FavoriteDao {
        private val rows = MutableStateFlow(saved)

        override fun paths() = rows

        override suspend fun read() = rows.value

        override suspend fun clear() = error("No space left")

        override suspend fun insert(favorites: List<FavoriteEntity>) = error("No space left")

        override suspend fun deleteSome(paths: List<String>) = error("No space left")
    }

    private fun song(name: String, available: Boolean = true) =
        Song(id = name, title = name, artists = listOf("Nina"), path = "primary:Music/$name.opus", available = available)
}
