package com.dientuki.blaster

import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val ON_HOME = 10
private const val FEWEST_ON_HOME = 3

enum class PlaylistKind { Manual, Smart, Favorites }

// Spec 042, REQ-27
data class PlaylistRef(val kind: PlaylistKind, val id: Long = 0) {
    fun saved(): String = "${kind.name}:$id"

    companion object {
        val favorites = PlaylistRef(PlaylistKind.Favorites)

        fun from(text: String) =
            PlaylistRef(PlaylistKind.valueOf(text.substringBefore(':')), text.substringAfter(':').toLong())
    }
}

data class Use(val times: Int, val latest: Long)

// Spec 042, REQ-20
fun homeOrder(named: List<Pair<PlaylistRef, String>>, uses: Map<PlaylistRef, Use>): List<PlaylistRef> {
    val collator = Collator.getInstance(Locale.ROOT)
    return named.sortedWith(
        compareByDescending<Pair<PlaylistRef, String>> { uses[it.first]?.times ?: 0 }
            .thenByDescending { uses[it.first]?.latest ?: 0L }
            .then { first, second -> collator.compare(first.second, second.second) },
    ).map { it.first }
}

// Spec 042, REQ-19 REQ-21 REQ-23
fun onHome(order: List<PlaylistRef>, songs: Map<PlaylistRef, Int?>): List<PlaylistRef> {
    val there = (order + (songs.keys - order.toSet())).filter { it in songs && songs[it] != 0 }
    return if (there.size < FEWEST_ON_HOME) emptyList() else there.take(ON_HOME)
}

// Spec 042, REQ-22 NFR-8 NFR-9
class PlaylistUses(
    private val dao: PlaylistUseDao,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val onFailed: () -> Unit,
) {
    fun add(playlist: PlaylistRef) {
        val at = now()
        scope.launch { saving(onFailed) { dao.count(playlist.kind, playlist.id, at) } }
    }

    suspend fun read(): Map<PlaylistRef, Use> {
        var read = emptyMap<PlaylistRef, Use>()
        saving(onFailed) {
            read = dao.uses().associate { PlaylistRef(it.kind, it.playlistId) to Use(it.times, it.latest) }
        }
        return read
    }
}
