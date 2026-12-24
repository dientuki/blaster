package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder

// Spec 002, REQ-14
@OptIn(UnstableApi::class)
class QueuePlayer(private val player: ExoPlayer) : ForwardingPlayer(player) {
    override fun seekToPrevious() {
        if (hasPreviousMediaItem()) seekToPreviousMediaItem() else seekTo(0)
        prepare()
        play()
    }

    override fun seekToNext() {
        if (!hasNextMediaItem()) return
        seekToNextMediaItem()
        prepare()
        play()
    }

    override fun addMediaItem(mediaItem: MediaItem) = addMediaItems(listOf(mediaItem))

    override fun addMediaItems(mediaItems: List<MediaItem>) = insert(player.mediaItemCount, mediaItems, next = false)

    override fun addMediaItem(index: Int, mediaItem: MediaItem) = addMediaItems(index, listOf(mediaItem))

    override fun addMediaItems(index: Int, mediaItems: List<MediaItem>) =
        insert(index.coerceAtMost(player.mediaItemCount), mediaItems, next = index == player.currentMediaItemIndex + 1)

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
