package com.dientuki.blaster

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

// Spec 015, REQ-1 REQ-2 NFR-1 NFR-2
class Favorites(
    private val dao: FavoriteDao,
    private val scope: CoroutineScope,
    private val onSaveFailed: () -> Unit,
) {
    val paths: StateFlow<List<String>?> = dao.paths().stateIn(scope, SharingStarted.Eagerly, null)

    fun toggle(songs: List<Song>): Deferred<Boolean> = scope.async {
        saving(onSaveFailed) { dao.change(songs) }
    }

    // Spec 046, REQ-1 REQ-3 REQ-4 REQ-13
    fun change(songs: List<Song>): Deferred<FavoriteChange?> = saved { dao.change(songs) }

    fun add(songs: List<Song>): Deferred<List<String>?> = saved { dao.addMissing(songs) }

    fun remove(paths: List<String>): Deferred<List<String>?> = saved { dao.take(paths) }

    fun putBack(before: List<String>, removed: List<String>): Deferred<Boolean> = scope.async {
        saving(onSaveFailed) { dao.bringBack(before, removed) }
    }

    private fun <T : Any> saved(block: suspend () -> T): Deferred<T?> = scope.async {
        var result: T? = null
        saving(onSaveFailed) { result = block() }
        result
    }
}

// Spec 015, NFR-2
// Spec 008, NFR-6
suspend fun saving(onFailed: () -> Unit, block: suspend () -> Unit): Boolean =
    try {
        block()
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        onFailed()
        false
    }

// Spec 015, REQ-2
fun allIn(songs: List<Song>, saved: Collection<String>): Boolean {
    val paths = saved.toHashSet()
    return songs.isNotEmpty() && songs.all { it.path in paths }
}

// Spec 015, REQ-4 REQ-8
fun missingFrom(songs: List<Song>, saved: Collection<String>): List<String> {
    val paths = saved.toHashSet()
    return songs.map { it.path }.distinct().filterNot { it in paths }.asReversed()
}

// Spec 015, REQ-8 REQ-12
// Spec 008, REQ-7 REQ-14 REQ-15
fun songsAt(saved: List<String>, library: Library, unknownArtist: String): List<Song> =
    saved.map { path ->
        library.songAt(path) ?: Song(
            id = path,
            title = fileName(path),
            artists = listOf(unknownArtist),
            path = path,
            available = false,
        )
    }
