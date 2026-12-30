package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class UndoOffer(val text: Int, val number: Int, val undo: suspend () -> Unit)

// Spec 046, REQ-4
class Undo(private val scope: CoroutineScope, private val onOffer: () -> Unit = {}) {
    private val offered = MutableStateFlow<UndoOffer?>(null)
    val offer: StateFlow<UndoOffer?> get() = offered

    private var expiring: Job? = null
    private var offers = 0

    fun offer(text: Int, undo: suspend () -> Unit) {
        onOffer()
        expiring?.cancel()
        offered.value = UndoOffer(text, ++offers, undo)
        expiring = scope.launch {
            delay(UNDO_MS)
            offered.value = null
        }
    }

    fun take() {
        val taken = offered.value ?: return
        withdraw()
        scope.launch { taken.undo() }
    }

    fun withdraw() {
        expiring?.cancel()
        offered.value = null
    }
}

// Spec 046, REQ-4 REQ-13 REQ-14
fun putBack(now: List<String>, before: List<String>, removed: Collection<String>): List<String> {
    val gone = removed.toHashSet()
    val there = now.toHashSet()
    val after = mutableMapOf<String?, MutableList<String>>()
    var previous: String? = null
    before.forEach { path ->
        if (path in there) {
            previous = path
        } else if (path in gone) {
            after.getOrPut(previous) { mutableListOf() } += path
        }
    }
    val result = ArrayList<String>(now.size + gone.size)
    after[null]?.let(result::addAll)
    now.forEach { path ->
        result += path
        after[path]?.let(result::addAll)
    }
    return result
}

// Spec 046, REQ-1 REQ-3 REQ-4 REQ-13 REQ-14
class UndoableChanges(
    private val favorites: Favorites,
    private val playlists: Playlists,
    private val undo: Undo,
    private val scope: CoroutineScope,
) {
    fun addToFavorites(songs: List<Song>): Deferred<Boolean> = scope.async {
        val added = favorites.add(songs).await() ?: return@async false
        offerToTakeOut(added)
        true
    }

    fun removeFromFavorites(songs: List<Song>): Deferred<Boolean> = scope.async {
        val paths = songs.map { it.path }
        val before = favorites.remove(paths).await() ?: return@async false
        offerToBringBack(before, paths)
        true
    }

    fun toggleFavorites(songs: List<Song>): Deferred<Boolean> = scope.async {
        val changed = favorites.change(songs).await() ?: return@async false
        offerToTakeOut(changed.added)
        offerToBringBack(changed.before, changed.removed)
        true
    }

    fun removeFromPlaylist(id: Long, songs: List<Song>): Deferred<Boolean> = scope.async {
        val paths = songs.map { it.path }
        val before = playlists.takeOut(id, paths).await() ?: return@async false
        if (paths.any { it in before }) {
            undo.offer(R.string.playlist_song_removed) { playlists.putBack(id, before, paths).await() }
        }
        true
    }

    private fun offerToTakeOut(added: List<String>) {
        if (added.isEmpty()) return
        undo.offer(R.string.favorites_added) { favorites.remove(added).await() }
    }

    private fun offerToBringBack(before: List<String>, removed: List<String>) {
        if (removed.none { it in before }) return
        undo.offer(R.string.favorites_removed) { favorites.putBack(before, removed).await() }
    }
}
