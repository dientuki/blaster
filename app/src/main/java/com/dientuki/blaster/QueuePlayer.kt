package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder

// Spec 002, REQ-14
@OptIn(UnstableApi::class)
class QueuePlayer(
    private val player: ExoPlayer,
    private val end: QueueEnd,
    private val onLoaded: (QueuePlayer) -> Unit,
) : ForwardingPlayer(player) {
    private var expected: Pair<RestoredQueue, List<MediaItem>>? = null

    var loading = false
        private set

    // Spec 026, REQ-18
    private var goingBack = false

    // Spec 034, NFR-4
    private val failed = mutableSetOf<String>()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) goingBack = false
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) failed.clear()
            }
        })
    }

    fun skipFailed() {
        val back = goingBack
        goingBack = false
        player.currentMediaItem?.let { failed += it.mediaId }
        if ((0 until player.mediaItemCount).all { player.getMediaItemAt(it).mediaId in failed }) return
        if (back) {
            if (!hasSongBefore()) return
            player.seekToPreviousMediaItem()
            goingBack = true
        } else {
            if (!player.hasNextMediaItem()) return
            player.seekToNextMediaItem()
        }
        player.prepare()
    }

    fun stayPut() {
        goingBack = false
    }

    fun expect(queue: RestoredQueue, items: List<MediaItem>) {
        expected = queue to items
    }

    // Spec 018, REQ-6
    override fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int, startPositionMs: Long) {
        goingBack = false
        val queue = expected
            ?.takeIf { (_, items) -> items.size == mediaItems.size && items.first() === mediaItems.first() }
            ?.first
        end.load(queue?.atEnd ?: AfterQueue.Stop)
        if (queue == null) {
            expected = null
            player.setMediaItems(mediaItems, startIndex, startPositionMs)
            return
        }
        loading = true
        player.shuffleModeEnabled = false
        player.playlistMetadata = MediaMetadata.EMPTY
        player.setMediaItems(mediaItems, startIndex, startPositionMs)
        player.shuffleModeEnabled = queue.shuffled
        if (queue.shuffled) {
            player.setShuffleOrder(DefaultShuffleOrder(queue.order.toIntArray(), System.nanoTime()))
        }
        if (queue.fromPlaylist) player.playlistMetadata = playlistMark
        queue.album?.let { player.playlistMetadata = albumMark(it) }
        queue.radio?.let { player.markRadio(it) }
        loading = false
        onLoaded(this)
    }

    override fun seekToPrevious() {
        goingBack = true
        if (hasSongBefore()) seekToPreviousMediaItem() else seekTo(0)
        prepare()
        play()
    }

    override fun seekToNext() {
        goingBack = false
        if (!hasNextMediaItem()) return
        seekToNextMediaItem()
        prepare()
        play()
    }

    override fun setMediaItems(mediaItems: List<MediaItem>, resetPosition: Boolean) {
        end.load(AfterQueue.Stop)
        player.setMediaItems(mediaItems, resetPosition)
    }

    // Spec 034, REQ-11
    override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
        goingBack = false
        player.seekTo(mediaItemIndex, positionMs)
    }

    // Spec 034, REQ-7
    override fun setShuffleModeEnabled(shuffleModeEnabled: Boolean) {
        if (shuffleModeEnabled != player.shuffleModeEnabled) end.takeBack(this)
        player.shuffleModeEnabled = shuffleModeEnabled
    }

    override fun removeMediaItem(index: Int) = removeMediaItems(index, index + 1)

    override fun removeMediaItems(fromIndex: Int, toIndex: Int) {
        end.takeBack(this)
        player.removeMediaItems(fromIndex, toIndex)
    }

    // Spec 034, REQ-10
    override fun moveMediaItem(currentIndex: Int, newIndex: Int) {
        if (!player.shuffleModeEnabled) {
            player.moveMediaItem(currentIndex, newIndex)
            return
        }
        val order = player.playOrder()
        val reordered = moved(order, currentIndex, order.indexOf(newIndex)).toIntArray()
        player.setShuffleOrder(DefaultShuffleOrder(reordered, System.nanoTime()))
    }

    fun bring(items: List<MediaItem>) = insert(player.mediaItemCount, items, next = false)

    fun dropFrom(index: Int) = player.removeMediaItems(index, player.mediaItemCount)

    private fun hasSongBefore(): Boolean = player.currentTimeline
        .takeUnless { it.isEmpty }
        ?.getPreviousWindowIndex(player.currentMediaItemIndex, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        .let { it != null && it != C.INDEX_UNSET }

    override fun addMediaItem(mediaItem: MediaItem) = addMediaItems(listOf(mediaItem))

    override fun addMediaItems(mediaItems: List<MediaItem>) {
        end.takeBack(this)
        insert(player.mediaItemCount, mediaItems, next = false)
    }

    override fun addMediaItem(index: Int, mediaItem: MediaItem) = addMediaItems(index, listOf(mediaItem))

    override fun addMediaItems(index: Int, mediaItems: List<MediaItem>) {
        end.takeBack(this)
        insert(index.coerceAtMost(player.mediaItemCount), mediaItems, next = index == player.currentMediaItemIndex + 1)
    }

    // Spec 002, REQ-51
    private fun insert(at: Int, items: List<MediaItem>, next: Boolean) {
        if (!player.shuffleModeEnabled) {
            player.addMediaItems(at, items)
            return
        }
        val order = player.playOrder()
        val after = player.currentMediaItemIndex.takeIf { next }
        player.addMediaItems(at, items)
        val reordered = orderWith(order, at, items.size, after).toIntArray()
        player.setShuffleOrder(DefaultShuffleOrder(reordered, System.nanoTime()))
    }
}

@OptIn(UnstableApi::class)
fun Player.playOrder(): List<Int> {
    val timeline = currentTimeline
    val shuffled = shuffleModeEnabled
    return generateSequence(timeline.getFirstWindowIndex(shuffled).takeIf { it != C.INDEX_UNSET }) { index ->
        timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffled).takeIf { it != C.INDEX_UNSET }
    }.toList()
}
