// Defends against a change to Favorites or a playlist saved by halves, or undone into another order.
package com.dientuki.blaster

import android.app.Application
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PlaylistUndoTest {
    private val songs = listOf("a", "b", "c", "d", "e").map {
        Song(id = it, title = it, artists = listOf("Nina"), path = "primary:Music/$it.opus")
    }
    private val paths = songs.map { it.path }

    @Test
    fun `takes songs out of favorites and puts them back in order`() = withDatabase { database, scope ->
        val favorites = Favorites(database.favorites(), scope) {}
        favorites.add(songs).await()
        val saved = database.favorites().read()

        val before = favorites.remove(listOf(songs[0].path, songs[2].path)).await()!!
        assertEquals(listOf(paths[1], paths[3], paths[4]), database.favorites().read())
        favorites.putBack(before, listOf(paths[0], paths[2])).await()

        assertEquals(saved, database.favorites().read())
    }

    @Test
    fun `toggling favorites says what it did, and only that is undone`() = withDatabase { database, scope ->
        val favorites = Favorites(database.favorites(), scope) {}
        favorites.add(listOf(songs[1])).await()

        val changed = favorites.change(songs.take(3)).await()!!
        assertEquals(listOf(paths[0], paths[2]), changed.added)
        assertEquals(listOf(paths[0], paths[2], paths[1]), database.favorites().read())
        favorites.remove(changed.added).await()

        assertEquals(listOf(paths[1]), database.favorites().read())
    }

    @Test
    fun `takes songs out of a playlist and puts each back in its place`() = withDatabase { database, scope ->
        val playlists = Playlists(database.playlists(), scope, onAdded = {}, onSaveFailed = {})
        playlists.send(songs, emptyList(), "Road").await()
        val id = playlists.all.first { it?.isNotEmpty() == true }!!.single().id

        val before = playlists.takeOut(id, listOf(paths[0], paths[2], paths[4])).await()!!
        assertEquals(listOf(paths[1], paths[3]), database.playlists().paths(id))
        playlists.putBack(id, before, listOf(paths[0], paths[2], paths[4])).await()

        assertEquals(paths, database.playlists().paths(id))
    }

    private fun withDatabase(block: suspend (PlaylistDatabase, CoroutineScope) -> Unit) = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), PlaylistDatabase::class.java)
            .build()
        val scope = CoroutineScope(coroutineContext + Job())
        try {
            block(database, scope)
        } finally {
            scope.cancel()
            database.close()
        }
    }
}
