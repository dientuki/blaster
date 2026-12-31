package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

private const val NANOS_PER_MS = 1_000_000
private const val QUEUE_WAIT_MS = 8_000L

enum class QueueKind { Ordinary, Playlist, Album, SongRadio, AlbumRadio, ArtistRadio, GenreRadio, DecadeRadio }

// Spec 018, REQ-3
data class SavedQueue(
    val paths: List<String>,
    val turns: List<Int>,
    val place: Int,
    val positionMs: Long,
    val shuffled: Boolean,
    val kind: QueueKind,
    val origin: String? = null,
    val atEnd: AfterQueue = AfterQueue.Stop,
    val name: QueueName? = null,
    val takenOut: Set<String> = emptySet(),
) {
    fun sameSongsAs(other: SavedQueue): Boolean =
        copy(place = other.place, positionMs = other.positionMs) == other
}

class RestoredQueue(
    val songs: List<Song>,
    val order: List<Int>,
    val place: Int,
    val positionMs: Long,
    val shuffled: Boolean,
    val fromPlaylist: Boolean,
    val radio: RadioOrigin?,
    val album: String?,
    val left: Int,
    val library: Library,
    val atEnd: AfterQueue,
    val name: QueueName? = null,
    val takenOut: Set<String> = emptySet(),
) {
    fun nowPlaying(): NowPlaying = NowPlaying(
        queue = order.map { songs[it] },
        index = order.indexOf(place),
        playing = false,
        shuffled = shuffled,
        radio = radio != null,
        order = order,
        repeats = atEnd == AfterQueue.Repeat && radio == null,
        name = name,
    )
}

class QueueSources(val library: Library, val outOfReach: Set<String>)

fun turnsOf(order: List<Int>): List<Int> {
    val turns = IntArray(order.size)
    order.forEachIndexed { turn, place -> turns[place] = turn }
    return turns.asList()
}

// Spec 018, REQ-6 NFR-1
fun Library.savedOrigin(origin: RadioOrigin): Pair<QueueKind, String>? = when (origin) {
    is RadioOrigin.OfSong -> song(origin.id)?.let { QueueKind.SongRadio to it.path }
    is RadioOrigin.OfAlbum -> albumPath(origin.id)?.let { QueueKind.AlbumRadio to it }
    is RadioOrigin.OfArtist -> QueueKind.ArtistRadio to origin.name
    is RadioOrigin.OfGenre -> QueueKind.GenreRadio to origin.name
    is RadioOrigin.OfDecade -> QueueKind.DecadeRadio to origin.key
}

// Spec 017, REQ-6
fun Library.albumPath(albumId: String): String? = album(albumId)?.songs?.firstOrNull()?.path

private fun Library.albumAt(saved: String): String? = songAt(saved)?.albumId?.takeIf { album(it) != null }

private fun Library.radioOrigin(kind: QueueKind, saved: String): RadioOrigin? = when (kind) {
    QueueKind.SongRadio -> songAt(saved)?.takeIf { song(it.id) != null }?.let { RadioOrigin.OfSong(it.id) }
    QueueKind.AlbumRadio -> albumAt(saved)?.let(RadioOrigin::OfAlbum)
    QueueKind.ArtistRadio -> artist(saved)?.let { RadioOrigin.OfArtist(it.name) }
    QueueKind.GenreRadio -> genre(saved)?.let { RadioOrigin.OfGenre(it.name) }
    QueueKind.DecadeRadio -> decade(saved)?.let { RadioOrigin.OfDecade(it.key) }
    else -> null
}

// Spec 018, REQ-3 REQ-6 REQ-7 REQ-8
fun restored(saved: SavedQueue, sources: QueueSources): RestoredQueue? {
    val found = saved.paths.map { path ->
        sources.library.songAt(path)?.takeIf { it.available || it.folder in sources.outOfReach }
    }
    val kept = found.indices.filter { found[it] != null }
    if (kept.isEmpty()) return null
    val placeOf = kept.withIndex().associate { (place, was) -> was to place }
    val played = found.indices.sortedBy { saved.turns[it] }
    val at = played.indexOf(saved.place).coerceAtLeast(0)
    val current = (played.drop(at) + played.take(at)).first { it in placeOf }
    return RestoredQueue(
        songs = kept.mapNotNull { found[it] },
        order = played.mapNotNull { placeOf[it] },
        place = placeOf.getValue(current),
        positionMs = if (current == saved.place) saved.positionMs else 0,
        shuffled = saved.shuffled,
        fromPlaylist = saved.kind == QueueKind.Playlist,
        radio = saved.origin?.let { sources.library.radioOrigin(saved.kind, it) },
        album = saved.origin?.takeIf { saved.kind == QueueKind.Album }?.let { sources.library.albumAt(it) },
        left = saved.paths.size - kept.size,
        library = sources.library,
        atEnd = saved.atEnd,
        name = saved.name ?: saved.origin?.let { sources.library.nameOf(saved.kind, it) },
        takenOut = saved.takenOut,
    )
}

// Spec 044, NFR-5
private fun Library.nameOf(kind: QueueKind, saved: String): QueueName? = when (kind) {
    QueueKind.Album -> albumAt(saved)?.let { album(it) }?.let { QueueName.Own(it.title) }
    else -> radioOrigin(kind, saved)?.let { radioName(it) }
}

// Spec 018, REQ-8 NFR-6
suspend fun Deferred<RestoredQueue?>.isReadyToPlay(onDropped: (String) -> Unit): Boolean {
    val why = when {
        withTimeoutOrNull(QUEUE_WAIT_MS) { join() } == null -> "the last queue is not ready"
        await() == null -> "there is no last queue"
        else -> return true
    }
    onDropped("Play dropped: $why")
    return false
}

// Spec 018, REQ-3 REQ-7 NFR-1
class LastQueue(
    private val dao: QueueDao,
    private val scope: CoroutineScope,
    private val sources: suspend () -> QueueSources,
    private val settle: suspend () -> Unit,
    private val onRead: (songs: Int, left: Int, ms: Long) -> Unit,
    private val onFailed: () -> Unit,
) {
    private val access = Mutex()
    private var reading: Deferred<RestoredQueue?>? = null
    private var handedOver = false
    private var written: SavedQueue? = null
    private var held = false
    private var heldAs: SavedQueue? = null

    fun restored(): Deferred<RestoredQueue?> =
        reading?.takeIf { it.isActive || handedOver } ?: scope.async { read() }.also { reading = it }

    // Spec 018, NFR-3
    fun handOver() {
        handedOver = true
    }

    private suspend fun read(): RestoredQueue? {
        var queue: RestoredQueue? = null
        saving(onFailed) {
            val saved = access.withLock { saved() } ?: return@saving
            val started = System.nanoTime()
            var found = restored(saved, sources())
            if (found == null || found.left > 0) {
                settle()
                found = restored(saved, sources())
            }
            val left = found?.left ?: saved.paths.size
            held = left > 0
            heldAs = null
            written = null
            onRead(found?.songs?.size ?: 0, left, (System.nanoTime() - started) / NANOS_PER_MS)
            queue = found
        }
        return queue
    }

    private suspend fun saved(): SavedQueue? {
        val state = dao.state() ?: return null
        val songs = dao.songs()
        if (songs.isEmpty()) return null
        return SavedQueue(
            paths = songs.map { it.path },
            turns = songs.map { it.turn },
            place = state.place,
            positionMs = state.positionMs,
            shuffled = state.shuffled,
            kind = state.kind,
            origin = state.origin,
            atEnd = state.atEnd,
            name = queueNameOf(state.name),
            takenOut = dao.takenOut().toSet(),
        )
    }

    fun save(queue: SavedQueue, playing: Boolean): Job? {
        handedOver = false
        if (held) {
            val first = heldAs ?: queue.also { heldAs = it }
            if (!playing && queue.sameSongsAs(first)) return null
            held = false
        }
        return scope.launch {
            access.withLock {
                saving(onFailed) {
                    if (written?.sameSongsAs(queue) == true) {
                        dao.savePosition(queue.place, queue.positionMs)
                    } else {
                        dao.replace(
                            queue.paths.mapIndexed { place, path -> QueueSongEntity(place, path, queue.turns[place]) },
                            QueueStateEntity(
                                queue.place,
                                queue.positionMs,
                                queue.shuffled,
                                queue.kind,
                                queue.origin,
                                queue.atEnd,
                                name = queue.name?.text,
                            ),
                            queue.takenOut.map(::QueueTakenOutEntity),
                        )
                    }
                    written = queue
                }
            }
        }
    }
}
