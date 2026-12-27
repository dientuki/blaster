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
class QueuePlayer(private val player: ExoPlayer, private val onLoaded: (Player) -> Unit) : ForwardingPlayer(player) {
    private var expected: Pair<RestoredQueue, List<MediaItem>>? = null

    var loading = false
        private set

    // Spec 026, REQ-18
    private var goingBack = false

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) goingBack = false
            }
        })
    }

    fun skipFailed() {
        val back = goingBack
        goingBack = false
        if (back) {
            if (!player.hasPreviousMediaItem()) return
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
        if (hasPreviousMediaItem()) seekToPreviousMediaItem() else seekTo(0)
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
