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
fun withAdded(saved: List<String>, paths: List<String>): List<String> = (saved + paths).distinct()

// Spec 008, REQ-10
fun without(saved: List<String>, path: String): List<String> = saved.filterNot { it == path }

// Spec 008, REQ-11
fun moved(saved: List<String>, path: String, to: Int): List<String> {
    if (path !in saved) return saved
    return without(saved, path).toMutableList().apply { add(to.coerceIn(0, size), path) }
}

enum class NameCheck { Fine, Blank, Taken }

// Spec 008, REQ-2
fun checkName(name: String, others: List<String>, favorites: String): NameCheck {
    val wanted = name.trim()
    return when {
        wanted.isEmpty() -> NameCheck.Blank
        (others + favorites).any { it.trim().equals(wanted, ignoreCase = true) } -> NameCheck.Taken
        else -> NameCheck.Fine
    }
}

// Spec 008, REQ-3 REQ-6 REQ-10 REQ-12 NFR-1 NFR-6
class Playlists(
    private val dao: PlaylistDao,
    private val scope: CoroutineScope,
    private val onAdded: (List<String>) -> Unit,
    private val onSaveFailed: () -> Unit,
) {
    val all: StateFlow<List<Playlist>?> = dao.playlists()
        .map { saved ->
            saved
                .map { entry ->
                    Playlist(entry.playlist.id, entry.playlist.name, entry.songs.sortedBy { it.position }.map { it.path })
                }
                .sortedByName { it.name }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun send(songs: List<Song>, ids: List<Long>, newName: String? = null): Deferred<Boolean> = scope.async {
        val names = all.value.orEmpty().filter { it.id in ids }.map { it.name } + listOfNotNull(newName?.trim())
        saving(onSaveFailed) {
            dao.send(songs.map { it.path }, ids, newName?.trim())
            if (songs.isNotEmpty()) onAdded(names)
        }
    }

    fun remove(id: Long, path: String): Deferred<Boolean> = change { dao.rewrite(id) { without(it, path) } }

    fun move(id: Long, path: String, to: Int): Deferred<Boolean> = change { dao.rewrite(id) { moved(it, path, to) } }

    fun delete(id: Long): Deferred<Boolean> = change { dao.delete(id) }

    private fun change(block: suspend () -> Unit): Deferred<Boolean> = scope.async { saving(onSaveFailed, block) }
}
