// Defends against an order of the playlists on Home that is wrong with no error, and against a count that stops the music.
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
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
class HomePlaylistsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database by lazy { openPlaylistDatabase(context) }
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)
    private var time = 100L
    private var failed = 0
    private val uses by lazy { PlaylistUses(database.uses(), scope, now = { time }) { failed++ } }

    private val manual = PlaylistRef(PlaylistKind.Manual, 1)
    private val smart = PlaylistRef(PlaylistKind.Smart, 1)

    @After
    fun close() {
        scope.cancel()
        database.close()
    }

    private fun add(ref: PlaylistRef) = runBlocking {
        time++
        uses.add(ref)
        scope.coroutineContext[Job]!!.children.toList().joinAll()
    }

    private fun read() = runBlocking { uses.read() }

    // Spec 042, AC-16
    @Test
    fun `goes from the most used, then the last used, then by name`() {
        val a = PlaylistRef(PlaylistKind.Manual, 2)
        val b = PlaylistRef(PlaylistKind.Manual, 3)
        val named = listOf(a to "Zed", b to "Beta", manual to "Alpha", smart to "ñu", PlaylistRef.favorites to "Favorites")
        val used = mapOf(a to Use(2, 5), manual to Use(1, 9), smart to Use(1, 3))

        assertEquals(listOf(a, manual, smart, b, PlaylistRef.favorites), homeOrder(named, used))
    }

    // Spec 042, AC-15 AC-24
    @Test
    fun `shows ten at most, three at least, and none that is empty or gone`() {
        val refs = (1L..12L).map { PlaylistRef(PlaylistKind.Manual, it) }
        fun songs(count: Int, empty: Int = 0): Map<PlaylistRef, Int?> =
            refs.take(count).mapIndexed { at, ref -> ref to if (at < empty) 0 else 1 }.toMap()

        assertEquals(refs.take(10), onHome(refs, songs(12)))
        assertEquals(refs.subList(1, 11), onHome(refs, songs(12) - refs[0]))
        assertEquals(emptyList<PlaylistRef>(), onHome(refs, songs(2)))
        assertEquals(emptyList<PlaylistRef>(), onHome(refs, songs(4, empty = 2)))
        assertEquals(refs.subList(1, 4), onHome(refs, songs(4, empty = 1)))
        assertEquals(refs.take(3), onHome(refs, songs(2) + (refs[2] to null)))
        assertEquals(listOf(refs[0], refs[2], refs[1]), onHome(listOf(refs[0], refs[2]), songs(3)))
    }

    // Spec 042, REQ-27
    @Test
    fun `counts each kind apart and forgets one that is deleted`() = runBlocking {
        val id = database.playlists().create(PlaylistEntity("Road"))
        val road = PlaylistRef(PlaylistKind.Manual, id)
        val loud = PlaylistRef(PlaylistKind.Smart, id)
        add(road)
        add(loud)
        add(loud)

        assertEquals(mapOf(road to Use(1, 101), loud to Use(2, 103)), read())
        database.playlists().delete(id)
        assertEquals(mapOf(loud to Use(2, 103)), read())
        assertEquals(loud, PlaylistRef.from(loud.saved()))
    }

    // Spec 042, AC-23
    @Test
    fun `goes by name when the count cannot be read, and goes on when it cannot be saved`() {
        add(manual)
        database.openHelper.writableDatabase.execSQL("DROP TABLE playlist_use")

        assertEquals(emptyMap<PlaylistRef, Use>(), read())
        add(manual)
        assertEquals(2, failed)
    }
}
