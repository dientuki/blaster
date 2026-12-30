package com.dientuki.blaster

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Spec 043, REQ-9 REQ-10 REQ-13
fun movedPaths(
    heard: List<String>,
    library: Library,
    outOfReach: Set<String>,
    unknownArtists: Set<String>,
): Map<String, String> {
    val finder = SongFinder(library, outOfReach, unknownArtists)
    return heard.mapNotNull { path ->
        val song = library.songAt(path) ?: return@mapNotNull null
        val album = library.album(song.albumId) ?: return@mapNotNull null
        val title = album.title.takeUnless { album.id.startsWith(NO_ALBUM_PREFIX) }
        val found = finder.find(CopySong(path, song.title, song.artists, title))
        found.replaces?.let { it to found.path }
    }.toMap()
}

// Spec 043, REQ-11 REQ-12 NFR-3 NFR-4 NFR-6
class FollowedListens(
    private val dao: ListenDao,
    private val scope: CoroutineScope,
    private val sources: suspend () -> QueueSources,
    private val unknownArtists: Set<String>,
    private val log: (String) -> Unit,
    private val onFailed: () -> Unit,
    private val elapsed: () -> Long = SystemClock::elapsedRealtime,
) {
    private val mutex = Mutex()

    fun follow(): Job = scope.launch {
        mutex.withLock {
            saving(onFailed) {
                val started = elapsed()
                val heard = dao.paths()
                if (heard.isEmpty()) return@saving
                val found = sources()
                val moves = withContext(Dispatchers.Default) {
                    movedPaths(heard, found.library, found.outOfReach, unknownArtists)
                }
                if (moves.isNotEmpty()) dao.moveAll(moves)
                log("Followed listens: ${moves.size} paths moved, ${elapsed() - started} ms")
            }
        }
    }
}
