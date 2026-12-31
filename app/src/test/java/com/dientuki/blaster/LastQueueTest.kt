// Defends against a queue that comes back with songs missing, out of order or at another song, with no error anywhere.
package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

private const val CARD = "content://card"
private const val PHONE = "content://phone"

class LastQueueTest {
    private val one = track("1")
    private val two = track("2")
    private val three = track("3")
    private val four = track("4")

    private fun track(id: String, folder: String = PHONE, available: Boolean = true, albumId: String = "a") =
        Song(
            id = id,
            title = "title $id",
            artists = listOf("Nina"),
            albumId = albumId,
            folder = folder,
            path = "primary:Music/$id.opus",
            available = available,
        )

    private fun libraryOf(vararg songs: Song, removed: List<Song> = emptyList()) = Library(
        songs.groupBy { it.albumId }.map { (id, members) ->
            Album(id, "album $id", listOf("Nina"), null, emptyList(), null, members)
        },
        removed,
    )

    private fun saved(
        songs: List<Song>,
        order: List<Int> = songs.indices.toList(),
        place: Int = 0,
        shuffled: Boolean = false,
        kind: QueueKind = QueueKind.Ordinary,
        origin: String? = null,
        atEnd: AfterQueue = AfterQueue.Stop,
    ) = SavedQueue(songs.map { it.path }, turnsOf(order), place, 9_000, shuffled, kind, origin, atEnd)

    private fun sources(library: Library, outOfReach: Set<String> = emptySet()) = QueueSources(library, outOfReach)

    private fun RestoredQueue.played() = order.map { songs[it].id }

    // Spec 018, AC-10
    @Test
    fun `brings back the same songs, place, position and order, plain and shuffled`() {
        val songs = listOf(one, two, three)
        val library = libraryOf(one, two, three)

        val plain = restored(saved(songs, place = 2, kind = QueueKind.Playlist), sources(library))!!
        val shuffled = restored(saved(songs, listOf(1, 2, 0), place = 2, shuffled = true), sources(library))!!

        assertEquals(songs, plain.songs)
        assertEquals(listOf("1", "2", "3"), plain.played())
        assertEquals(2, plain.place)
        assertEquals(9_000L, plain.positionMs)
        assertEquals(true, plain.fromPlaylist)
        assertEquals(AfterQueue.Stop, plain.atEnd)
        assertEquals(0, plain.left)
        assertEquals(songs, shuffled.songs)
        assertEquals(listOf("2", "3", "1"), shuffled.played())
        assertEquals(1, shuffled.nowPlaying().index)
    }

    // Spec 018, AC-10
    @Test
    fun `leaves out the songs that are gone and closes up the rest`() {
        val songs = listOf(one, two, three, four)

        val queue = restored(saved(songs, listOf(3, 1, 0, 2), place = 2), sources(libraryOf(one, three, four)))!!

        assertEquals(listOf("1", "3", "4"), queue.songs.map { it.id })
        assertEquals(listOf("4", "1", "3"), queue.played())
        assertEquals("3", queue.songs[queue.place].id)
        assertEquals(9_000L, queue.positionMs)
        assertEquals(1, queue.left)
    }

    // Spec 018, AC-10
    @Test
    fun `goes to the next song left, or the first, from its beginning`() {
        val songs = listOf(one, two, three)
        val order = listOf(2, 0, 1)

        val next = restored(saved(songs, order, place = 0), sources(libraryOf(two, three)))!!
        val first = restored(saved(songs, order, place = 1), sources(libraryOf(one, three)))!!

        assertEquals("2", next.songs[next.place].id)
        assertEquals(0L, next.positionMs)
        assertEquals("3", first.songs[first.place].id)
        assertEquals(0L, first.positionMs)
    }

    // Spec 018, AC-10
    @Test
    fun `keeps a song out of reach and drops one gone from a connected folder`() {
        val away = track("2", folder = CARD, available = false)
        val gone = track("3", available = false)
        val removed = track("4", folder = "content://removed", available = false)
        val library = libraryOf(one, away, gone, removed = listOf(removed))

        val queue = restored(saved(listOf(one, away, gone, removed)), sources(library, setOf(CARD)))!!

        assertEquals(listOf("1", "2"), queue.songs.map { it.id })
    }

    // Spec 018, AC-10
    @Test
    fun `keeps a song queued twice`() {
        val queue = restored(saved(listOf(one, two, one), place = 2), sources(libraryOf(one, two)))!!

        assertEquals(listOf("1", "2", "1"), queue.played())
        assertEquals(2, queue.place)
    }

    // Spec 018, AC-10
    @Test
    fun `gives no queue when no song is left`() {
        assertNull(restored(saved(listOf(one, two)), sources(libraryOf(three))))
    }

    // Spec 018, AC-7
    @Test
    fun `finds the origin of a radio in a library with other ids`() {
        val before = libraryOf(one, two)
        val after = libraryOf(track("10", albumId = "z").copy(path = one.path), two.copy(id = "11", albumId = "z"))
        fun restoredRadio(origin: RadioOrigin): RadioOrigin? {
            val (kind, text) = before.savedOrigin(origin)!!
            return restored(saved(listOf(one, two), kind = kind, origin = text), sources(after))!!.radio
        }

        assertEquals(RadioOrigin.OfSong("10"), restoredRadio(RadioOrigin.OfSong("1")))
        assertEquals(RadioOrigin.OfAlbum("z"), restoredRadio(RadioOrigin.OfAlbum("a")))
        assertEquals(RadioOrigin.OfArtist("Nina"), restoredRadio(RadioOrigin.OfArtist("Nina")))
    }

    // Spec 018, AC-7
    @Test
    fun `gives an ordinary queue when the origin of a radio is not found`() {
        val queue = saved(listOf(one), kind = QueueKind.SongRadio, origin = two.path)

        assertNull(restored(queue, sources(libraryOf(one)))!!.radio)
        assertNull(libraryOf(one).savedOrigin(RadioOrigin.OfSong("99")))
    }

    // Spec 033, AC-7
    @Test
    fun `brings back a genre radio, and an ordinary queue when the genre is gone`() {
        val ska = one.copy(genres = listOf("Ska"))
        val (kind, origin) = libraryOf(ska).savedOrigin(RadioOrigin.OfGenre("Ska"))!!
        val queue = saved(listOf(ska), kind = kind, origin = origin)
        val after = libraryOf(ska.copy(id = "10"))

        assertEquals(QueueKind.GenreRadio, kind)
        assertEquals(RadioOrigin.OfGenre("Ska"), restored(queue, sources(after))!!.radio)
        assertNull(restored(queue, sources(libraryOf(one)))!!.radio)
        assertEquals(listOf("1"), restored(queue, sources(libraryOf(one)))!!.played())
    }

    // Spec 017, AC-13
    // Spec 047, REQ-13
    @Test
    fun `brings back a decade radio, and an ordinary queue when the decade is gone`() {
        fun libraryFrom(year: Int) = Library(
            listOf(Album("a", "album", listOf("Nina"), year, emptyList(), null, listOf(one))),
        )
        val (kind, origin) = libraryFrom(1994).savedOrigin(RadioOrigin.OfDecade("1990"))!!
        val queue = saved(listOf(one), kind = kind, origin = origin)

        assertEquals(QueueKind.DecadeRadio, kind)
        assertEquals(RadioOrigin.OfDecade("1990"), restored(queue, sources(libraryFrom(1994)))!!.radio)
        assertEquals(QueueName.DecadeRadio("1990"), restored(queue, sources(libraryFrom(1994)))!!.name)
        assertNull(restored(queue, sources(libraryFrom(2003)))!!.radio)
        assertEquals(1, restored(queue, sources(libraryFrom(2003)))!!.songs.size)
    }

    @Test
    fun `brings back an album queue as that album, plain and shuffled, in a library with other ids`() {
        val origin = libraryOf(one, two).albumPath("a")
        val after = libraryOf(track("10", albumId = "z").copy(path = one.path), two.copy(id = "11", albumId = "z"))
        val plain = saved(listOf(one, two), kind = QueueKind.Album, origin = origin)
        val shuffled = saved(listOf(one, two), listOf(1, 0), shuffled = true, kind = QueueKind.Album, origin = origin)

        assertEquals("z", restored(plain, sources(after))!!.album)
        assertEquals("z", restored(shuffled, sources(after))!!.album)
        assertNull(restored(plain, sources(after))!!.radio)
    }

    // Spec 017, AC-13
    @Test
    fun `gives an ordinary queue when the album is not found, and no album to other queues`() {
        val gone = saved(listOf(one), kind = QueueKind.Album, origin = two.path)
        val library = libraryOf(one, two)

        assertNull(restored(gone, sources(libraryOf(one)))!!.album)
        assertNull(restored(saved(listOf(one)), sources(library))!!.album)
        assertNull(restored(saved(listOf(one), kind = QueueKind.Playlist), sources(library))!!.album)
        assertNull(restored(saved(listOf(one), kind = QueueKind.AlbumRadio, origin = one.path), sources(library))!!.album)
    }

    private class FakeQueueDao : QueueDao {
        var state: QueueStateEntity? = null
        var songs = emptyList<QueueSongEntity>()
        var replaced = 0

        override suspend fun state() = state

        override suspend fun songs() = songs

        var out = emptyList<QueueTakenOutEntity>()

        override suspend fun takenOut() = out.map { it.path }

        override suspend fun clearTakenOut() {
            out = emptyList()
        }

        override suspend fun insertTakenOut(paths: List<QueueTakenOutEntity>) {
            out = paths
        }

        override suspend fun clearSongs() {
            songs = emptyList()
        }

        override suspend fun insert(songs: List<QueueSongEntity>) {
            this.songs = songs
            replaced++
        }

        override suspend fun setState(state: QueueStateEntity) {
            this.state = state
        }

        override suspend fun savePosition(place: Int, positionMs: Long) {
            state = state?.copy(place = place, positionMs = positionMs)
        }
    }

    private fun lastQueue(dao: QueueDao, library: Library) = LastQueue(
        dao = dao,
        scope = CoroutineScope(Dispatchers.Unconfined),
        sources = { sources(library) },
        settle = {},
        onRead = { _, _, _ -> },
        onFailed = { throw AssertionError("failed") },
    )

    // Spec 018, AC-10
    @Test
    fun `reads what was saved and writes only the position when the songs do not change`() = runBlocking {
        val dao = FakeQueueDao()
        val queue = lastQueue(dao, libraryOf(one, two))

        queue.save(saved(listOf(one, two)), playing = true)
        queue.save(saved(listOf(one, two), place = 1).copy(positionMs = 4_000), playing = true)
        val read = queue.restored().await()!!

        assertEquals(1, dao.replaced)
        assertEquals(1, read.place)
        assertEquals(4_000L, read.positionMs)
    }

    // Spec 034, REQ-8
    @Test
    fun `brings back the choice, and saves a change of nothing but the choice`() = runBlocking {
        val dao = FakeQueueDao()
        val queue = lastQueue(dao, libraryOf(one, two))

        queue.save(saved(listOf(one, two)), playing = true)
        queue.save(saved(listOf(one, two), atEnd = AfterQueue.Repeat), playing = true)
        val read = queue.restored().await()!!

        assertEquals(2, dao.replaced)
        assertEquals(AfterQueue.Repeat, read.atEnd)
        assertEquals(true, read.nowPlaying().repeats)
    }

    // Spec 018, AC-10
    @Test
    fun `leaves a queue with songs missing as saved until it plays or changes`() = runBlocking {
        val dao = FakeQueueDao()
        lastQueue(dao, libraryOf(one, two)).save(saved(listOf(one, two)), playing = false)
        val queue = lastQueue(dao, libraryOf(one))

        queue.restored().await()
        queue.save(saved(listOf(one)), playing = false)
        queue.save(saved(listOf(one)).copy(positionMs = 1_000), playing = false)
        assertEquals(2, dao.songs.size)

        queue.save(saved(listOf(one)), playing = true)
        assertEquals(1, dao.songs.size)
    }

    // Spec 018, NFR-3
    @Test
    fun `hands a queue already read to whoever asks until something is saved`() = runBlocking {
        val dao = FakeQueueDao()
        lastQueue(dao, libraryOf(one, two)).save(saved(listOf(one, two)), playing = false)
        val queue = lastQueue(dao, libraryOf(one, two))

        val first = queue.restored()
        first.await()
        queue.handOver()
        assertSame(first, queue.restored())
        assertSame(first, queue.restored())

        queue.save(saved(listOf(one, two), place = 1), playing = true)
        assertEquals(1, queue.restored().await()!!.place)
    }

    // Spec 044, NFR-2 NFR-5
    @Test
    fun `keeps the name and the songs taken out, and names an album and a radio saved before`() {
        val library = libraryOf(one, two, track("5", albumId = "b"))
        val songs = listOf(one, two)

        val named = restored(
            saved(songs).copy(name = QueueName.Favorites, takenOut = setOf(three.path)),
            sources(library),
        )!!
        fun from(kind: QueueKind, origin: String?) =
            restored(saved(songs, kind = kind, origin = origin), sources(library))!!.name

        assertEquals(QueueName.Favorites, named.name)
        assertEquals(QueueName.Favorites, named.nowPlaying().name)
        assertEquals(setOf(three.path), named.takenOut)
        assertEquals(QueueName.Own("album a"), from(QueueKind.Album, one.path))
        assertEquals(QueueName.Radio("title 2"), from(QueueKind.SongRadio, two.path))
        assertEquals(QueueName.Radio("album a"), from(QueueKind.AlbumRadio, one.path))
        assertEquals(QueueName.Radio("Nina"), from(QueueKind.ArtistRadio, "Nina"))
        assertNull(from(QueueKind.Playlist, null))
        assertNull(from(QueueKind.Ordinary, null))
    }
}
