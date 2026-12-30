package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val RECENT_MS = 30L * 24 * 60 * 60 * 1_000

// Spec 016, REQ-9 NFR-5
// Spec 019, REQ-1
class Listening(
    private val now: () -> Long,
    private val onHeard: (String) -> Unit,
    private val onLeft: (String) -> Unit = {},
) {
    private var path: String? = null
    private var lengthMs: Long? = null
    private var soundingSince: Long? = null
    private var soundedMs = 0L
    private var counted = 0
    private var left = 0

    fun start(next: String?, leftAtItsEnd: Boolean = false) {
        if (leftAtItsEnd) end() else leave()
        path = next
        lengthMs = null
        soundingSince = null
        soundedMs = 0
        counted = 0
        left = 0
    }

    fun update(sounding: Boolean, length: Long?) {
        if (length != null && length > 0) lengthMs = length
        settle()
        soundingSince = if (sounding) now() else null
    }

    fun end() {
        settle()
        val ended = path ?: return
        if (lengthMs == null && soundedMs > 0) {
            soundedMs = 0
            soundingSince = null
            counted++
            onHeard(ended)
        }
        leave()
    }

    private fun leave() {
        settle()
        val current = path ?: return
        if (counted == left) return
        left = counted
        onLeft(current)
    }

    private fun settle() {
        soundingSince?.let {
            val time = now()
            soundedMs += time - it
            soundingSince = time
        }
        val current = path ?: return
        val length = lengthMs ?: return
        while (soundedMs * 2 >= length * (2 * counted + 1)) {
            counted++
            onHeard(current)
        }
    }
}

data class Listened(val songs: List<SongListens>, val recent: List<ListenEntity>)

// Spec 016, REQ-9 REQ-14 NFR-1 NFR-6
class Listens(
    private val dao: ListenDao,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val onFailed: () -> Unit,
) {
    fun add(path: String) {
        val listen = ListenEntity(path, now())
        scope.launch { saving(onFailed) { dao.insert(listen) } }
    }

    // Spec 042, NFR-4
    fun songs(): Flow<List<SongListens>?> = orNull { dao.songs() }

    fun read(): Flow<Listened?> = orNull { combine(dao.songs(), dao.since(now() - RECENT_MS), ::Listened) }

    // Spec 043, REQ-2 REQ-8 NFR-4
    fun between(from: Long, until: Long): Flow<List<SongListens>?> = orNull { dao.between(from, until) }

    fun count(from: Long, until: Long): Flow<Int?> = orNull { dao.count(from, until) }

    fun moments(): Flow<LongArray?> = orNull { dao.moments().map { it.toLongArray() } }

    private fun <T : Any> orNull(source: () -> Flow<T>): Flow<T?> =
        flow<T?> { emitAll(source()) }
            .catch {
                onFailed()
                emit(null)
            }
}
