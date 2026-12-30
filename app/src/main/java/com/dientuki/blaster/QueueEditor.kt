package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

const val UNDO_MS = 8_000L

data class Offer(val cleared: Boolean, val number: Int)

private class TakenOut(val item: MediaItem, var place: Int, var turn: Int, val ahead: Boolean, val brought: Boolean)

private class Cleared(
    val items: List<MediaItem>,
    val at: Int,
    val order: List<Int>?,
    val radio: RadioOrigin?,
    val atEnd: AfterQueue,
)

// Spec 044, REQ-1 REQ-2 REQ-3 REQ-4 REQ-5 REQ-11 NFR-1
@OptIn(UnstableApi::class)
class QueueEditor(
    private val scope: CoroutineScope,
    private val player: () -> QueuePlayer?,
    private val end: QueueEnd,
    private val choice: MutableStateFlow<AfterQueue>,
    private val edited: (QueuePlayer) -> Unit,
    private val load: (QueuePlayer) -> Unit,
    private val saveAs: (List<Song>, String) -> Deferred<Boolean>,
) {
    private val offered = MutableStateFlow<Offer?>(null)
    val offer: StateFlow<Offer?> get() = offered

    private var removed: TakenOut? = null
    private var cleared: Cleared? = null
    private var expiring: Job? = null
    private var offers = 0

    var takenOut = emptySet<String>()
        private set

    fun takeOut(place: Int, id: String) {
        val player = player() ?: return
        player.finishAdding()
        if (place !in 0 until player.mediaItemCount || place == player.currentMediaItemIndex) return
        val item = player.getMediaItemAt(place)
        if (item.mediaId != id) return
        val order = player.playOrder()
        val turn = order.indexOf(place)
        val brought = place >= player.mediaItemCount - end.brought
        val entry = TakenOut(item, place, turn, turn > order.indexOf(player.currentMediaItemIndex), brought)
        if (player.radio != null || brought) takenOut = takenOut + songOf(item).path
        if (brought) end.lost()
        player.drop(place)
        removed = entry
        cleared = null
        offer(cleared = false)
        edited(player)
    }

    fun clear() {
        val player = player() ?: return
        player.finishAdding()
        if (player.mediaItemCount == 0) return
        val radio = player.radio
        val atEnd = choice.value
        val repeats = atEnd == AfterQueue.Repeat && radio == null
        end.takeBack(player)
        val current = player.currentMediaItemIndex
        val order = player.playOrder()
        val follows = order.drop(order.indexOf(current) + 1)
        val pending = player.pending()
        val shuffled = player.shuffleModeEnabled
        val ahead = follows.isNotEmpty() || pending.after.isNotEmpty() || (shuffled && pending.before.isNotEmpty())
        if (!ahead && !repeats) return
        val items = pending.before + List(player.mediaItemCount, player::getMediaItemAt) + pending.after
        val snapshot = Cleared(
            items = items,
            at = pending.before.size + current,
            order = if (shuffled) orderWithPending(order, pending.before.size, items.size) else null,
            radio = radio,
            atEnd = atEnd,
        )
        choice.value = AfterQueue.Stop
        player.stopRadio()
        if (ahead) {
            if (shuffled) player.keepHeard() else player.dropFollowing()
        }
        removed = null
        cleared = snapshot
        offer(cleared = true)
        edited(player)
    }

    private fun orderWithPending(loaded: List<Int>, before: Int, size: Int): List<Int> {
        val there = loaded.map { it + before }
        val known = there.toHashSet()
        return there + (0 until size).filterNot { it in known }.shuffled()
    }

    fun undo() {
        val player = player() ?: return
        if (offered.value == null) return
        withdraw()
        removed?.let { putBack(player, it) }
        cleared?.let { bringBack(player, it) }
        removed = null
        cleared = null
    }

    private fun putBack(player: QueuePlayer, entry: TakenOut) {
        val current = player.currentMediaItemIndex
        val turnNow = player.playOrder().indexOf(current)
        val passed = entry.ahead && turnNow >= entry.turn
        val shuffled = player.shuffleModeEnabled
        val place = when {
            passed && !shuffled -> current + 1
            else -> entry.place.coerceAtMost(player.mediaItemCount)
        }
        takenOut = takenOut - songOf(entry.item).path
        if (entry.brought) end.regained()
        player.restore(place, entry.item, if (passed) turnNow + 1 else entry.turn)
        edited(player)
    }

    private fun bringBack(player: QueuePlayer, snapshot: Cleared) {
        end.takeBack(player)
        player.bringBack(snapshot.items, snapshot.at, snapshot.order) {
            choice.value = snapshot.atEnd
            snapshot.radio?.let { player.markRadio(it) }
        }
        if (player.loading) load(player) else edited(player)
    }

    fun changed() {
        withdraw()
        removed = null
        cleared = null
    }

    fun newQueue(leftOut: Set<String>) {
        changed()
        takenOut = leftOut
    }

    fun addedAtStart(count: Int) {
        removed?.let {
            it.place += count
            it.turn += count
        }
    }

    suspend fun save(name: String): Boolean {
        val player = player() ?: return false
        changed()
        player.finishLoading()
        val songs = player.playOrder().map { songOf(player.getMediaItemAt(it)) }
        return saveAs(songs, name).await()
    }

    private fun offer(cleared: Boolean) {
        expiring?.cancel()
        offered.value = Offer(cleared, ++offers)
        expiring = scope.launch {
            delay(UNDO_MS)
            changed()
        }
    }

    private fun withdraw() {
        expiring?.cancel()
        offered.value = null
    }
}
