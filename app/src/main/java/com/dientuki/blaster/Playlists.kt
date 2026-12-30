package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class Playlist(val id: Long, val name: String, val paths: List<String>)

// Spec 008, REQ-5
fun withAdded(saved: List<String>, paths: List<String>): List<String> = (paths - saved.toSet()).distinct() + saved

// Spec 008, REQ-10
fun <T> without(saved: List<T>, entry: T): List<T> = saved.filterNot { it == entry }

// Spec 008, REQ-11
fun <T> moved(saved: List<T>, entry: T, to: Int): List<T> {
    if (entry !in saved) return saved
    return without(saved, entry).toMutableList().apply { add(to.coerceIn(0, size), entry) }
}

enum class NameCheck { Fine, Blank, Taken }

// Spec 008, REQ-2
fun sameName(first: String, second: String): Boolean = first.trim().equals(second.trim(), ignoreCase = true)

// Spec 008, REQ-2
fun checkName(name: String, others: List<String>, favorites: String): NameCheck {
    val wanted = name.trim()
    return when {
        wanted.isEmpty() -> NameCheck.Blank
        (others + favorites).any { sameName(it, wanted) } -> NameCheck.Taken
        else -> NameCheck.Fine
    }
}

fun SavedPlaylist.toPlaylist(): Playlist =
    Playlist(playlist.id, playlist.name, songs.sortedBy { it.position }.map { it.path })

// Spec 008, REQ-3 REQ-6 REQ-10 REQ-12 REQ-16 NFR-1 NFR-6
class Playlists(
    private val dao: PlaylistDao,
    private val scope: CoroutineScope,
    private val onAdded: (List<String>) -> Unit,
    private val onSaveFailed: () -> Unit,
) {
    val all: StateFlow<List<Playlist>?> = dao.playlists()
        .map { saved -> saved.map(SavedPlaylist::toPlaylist).sortedByName { it.name } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun send(
        songs: List<Song>,
        ids: List<Long>,
        newName: String? = null,
        added: (List<String>) -> Unit = onAdded,
    ): Deferred<Boolean> = scope.async {
        val names = all.value.orEmpty().filter { it.id in ids }.map { it.name } + listOfNotNull(newName?.trim())
        saving(onSaveFailed) {
            dao.send(songs.map { it.path }, ids, newName?.trim())
            if (songs.isNotEmpty()) added(names)
        }
    }

    fun remove(id: Long, path: String): Deferred<Boolean> = change { dao.rewrite(id) { without(it, path) } }

    // Spec 046, REQ-3 REQ-14 NFR-2
    fun takeOut(id: Long, paths: List<String>): Deferred<List<String>?> = scope.async {
        var before: List<String> = emptyList()
        val saved = saving(onSaveFailed) {
            dao.rewrite(id) { now ->
                before = now
                now - paths.toHashSet()
            }
        }
        before.takeIf { saved }
    }

    // Spec 046, REQ-4 NFR-2
    fun putBack(id: Long, before: List<String>, removed: List<String>): Deferred<Boolean> =
        change { dao.rewrite(id) { com.dientuki.blaster.putBack(it, before, removed) } }

    fun move(id: Long, path: String, to: Int): Deferred<Boolean> = change { dao.rewrite(id) { moved(it, path, to) } }

    fun rename(id: Long, name: String): Deferred<Boolean> = change { dao.rename(id, name.trim()) }

    fun delete(id: Long): Deferred<Boolean> = change { dao.delete(id) }

    private fun change(block: suspend () -> Unit): Deferred<Boolean> = scope.async { saving(onSaveFailed, block) }
}
