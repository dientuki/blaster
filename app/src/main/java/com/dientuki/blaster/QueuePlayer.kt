package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

// Spec 002, REQ-14
@OptIn(UnstableApi::class)
class QueuePlayer(player: Player) : ForwardingPlayer(player) {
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
}
