/*
 * Defends against a gain that outlives its file, or that reaches a song it was not measured on: a file
 * that changed, a song that moved to another album, a result that arrives late, an album levelled with
 * a song missing or with a file that already carries a gain.
 */
package com.dientuki.blaster

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.dientuki.blaster.tags.readOpusTags
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val FOLDER = "content://card/music"
private const val RATE = 48_000

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LoudnessStoreTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val database = Room.inMemoryDatabaseBuilder(context, LibraryDatabase::class.java).build()
    private val scope = CoroutineScope(Dispatchers.Default)
    private var cut = false
    private val store = LoudnessStore(database.loudness(), scope, { setOf(FOLDER) }, { _, _ -> cut }, {})
    private val names = KnownNames(mutableMapOf(), mutableMapOf(), mutableMapOf())

    @After
    fun close() {
        scope.cancel()
        database.close()
    }

    private fun file(path: String, modified: Long = 1) = ScanFile(FOLDER, path, 10, modified)

    private suspend fun scan(path: String, album: String? = "Dusk", gainDb: Double? = null, albumDb: Double? = null, modified: Long = 1) =
        database.dao().save(
            file(path, modified),
            SongRow(path, listOf("Nina"), emptyList(), album?.let { AlbumKey(it, listOf("Nina")) }, null, null, null, false, 1_000, gainDb, albumDb, null),
            names,
            true,
            0,
        )

    private fun meter(dbfs: Int): LoudnessMeter {
        val sound = ByteBuffer.allocate(RATE * 2 * 4).order(ByteOrder.nativeOrder())
        val amplitude = 10.0.pow(dbfs / 20.0) * 32_767
        repeat(RATE * 2) {
            val sample = (amplitude * sin(2 * PI * 1_000 * it / RATE)).toInt().toShort()
            sound.putShort(sample).putShort(sample)
        }
        sound.flip()
        return LoudnessMeter(RATE, 2).apply { add(sound) }
    }

    private suspend fun pending() = store.pending(listOf(FOLDER))

    private suspend fun measure(path: String, dbfs: Int?) {
        val song = pending().first { it.file.path == path }
        store.measured(song, dbfs?.let(::meter))
    }

    private suspend fun songs() = database.loudness().songs().first().map { it.gainDb }

    private suspend fun albums() = database.loudness().albums().first()

    @Test
    fun `keeps the gain of a song and no longer holds it pending`() = runBlocking {
        scan("a.opus")
        measure("a.opus", -13)

        assertEquals(-10.0, songs().single()!!, 0.1)
        assertEquals(emptyList<PendingSong>(), pending())
    }

    @Test
    fun `holds pending only the songs without a track gain that are there`() = runBlocking {
        scan("a.opus", gainDb = -5.0)
        scan("b.opus", albumDb = -5.0)
        scan("c.opus")
        database.dao().loseTrack(FOLDER, "c.opus")

        assertEquals(listOf("b.opus"), pending().map { it.file.path })
        assertEquals(emptyList<PendingSong>(), store.pending(emptyList()))
    }

    // Spec 004, REQ-6
    @Test
    fun `discards what was measured when the file changes`() = runBlocking {
        scan("a.opus")
        measure("a.opus", -13)
        scan("a.opus", modified = 2)

        assertEquals(emptyList<Double>(), songs())
        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())
        assertEquals(1, pending().size)
    }

    @Test
    fun `drops a result that arrives after the file changed`() = runBlocking {
        scan("a.opus")
        val song = pending().single()
        scan("a.opus", modified = 2)
        store.measured(song, meter(-13))

        assertEquals(emptyList<Double>(), songs())
    }

    // Spec 004, NFR-6
    @Test
    fun `keeps the gain of a song that is gone`() = runBlocking {
        scan("a.opus")
        measure("a.opus", -13)
        database.dao().loseTrack(FOLDER, "a.opus")

        assertEquals(1, songs().size)
    }

    // Spec 004, NFR-5
    @Test
    fun `marks a song cut short or silent as not measurable and tries it no more`() = runBlocking {
        scan("a.opus")
        scan("b.opus")
        cut = true
        measure("a.opus", -13)
        cut = false
        measure("b.opus", null)

        assertEquals(listOf(null, null), songs())
        assertEquals(emptyList<PendingSong>(), pending())
        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())
    }

    // Spec 004, REQ-9
    @Test
    fun `measures an album once all its songs are, over all of them`() = runBlocking {
        scan("a.opus")
        scan("b.opus")
        measure("a.opus", -13)
        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())
        measure("b.opus", -33)

        assertEquals(-10.0, albums().single().gainDb, 0.1)
    }

    @Test
    fun `takes the album gain away when a song joins the album`() = runBlocking {
        scan("a.opus")
        measure("a.opus", -13)
        scan("b.opus")

        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())
    }

    @Test
    fun `measures again the album a song left`() = runBlocking {
        scan("a.opus")
        scan("b.opus")
        measure("a.opus", -13)
        measure("b.opus", -33)
        scan("b.opus", album = "Dawn", modified = 2)
        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())

        store.measureAlbums()

        assertEquals(-10.0, albums().single().gainDb, 0.1)
    }

    @Test
    fun `gives no album gain where a file carries one`() = runBlocking {
        val tags = javaClass.getResourceAsStream("/r128.opus")!!.use { readOpusTags(it) }!!
        scan("r128.opus", gainDb = tags.trackGainDb, albumDb = tags.albumGainDb)
        scan("a.opus")
        measure("a.opus", -13)
        store.measureAlbums()

        assertEquals(emptyList<AlbumLoudnessEntity>(), albums())
    }

    // Spec 004, REQ-8
    @Test
    fun `saves what was heard only if it is whole and of the same file`() = runBlocking {
        scan("a.opus")
        val id = pending().single().id.toString()
        val song = Song(id, "a", listOf("Nina"), seconds = 2, modified = 1)

        store.heard(song.copy(seconds = 4), meter(-13))
        store.heard(song.copy(seconds = null), meter(-13))
        cut = true
        store.heard(song, meter(-13))
        store.heard(song.copy(modified = 2), meter(-13))
        Thread.sleep(500)
        assertEquals(emptyList<Double>(), songs())

        cut = false
        store.heard(song, meter(-13))
        database.loudness().songs().first { it.isNotEmpty() }
        assertEquals(-10.0, songs().single()!!, 0.1)
    }

    @Test
    fun `reads the gains by song and album`() = runBlocking {
        scan("a.opus")
        val id = pending().single()
        measure("a.opus", -13)
        database.loudness().albums().first { it.isNotEmpty() }
        store.read()
        var gains = store.gains
        repeat(100) {
            if (gains.albums.isEmpty()) {
                Thread.sleep(20)
                gains = store.gains
            }
        }

        assertEquals(-10.0, gains.songs[id.id.toString()]!!, 0.1)
        assertEquals(-10.0, gains.albums[id.albumId.toString()]!!, 0.1)
        assertNull(gains.songs["none"])
    }
}
