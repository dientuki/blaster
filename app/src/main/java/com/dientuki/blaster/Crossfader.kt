package com.dientuki.blaster

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val LOAD_AHEAD_MS = 10_000L
private const val SHORTEST_FADE_MS = 250L
private const val SOON_MS = 50L
private const val POLL_MS = 500L
private const val FADE_STEP_MS = 40L

class Deck(val exo: ExoPlayer, val player: QueuePlayer, val heard: () -> FloatArray?)

// Spec 017, REQ-5 REQ-7 REQ-8 NFR-3 NFR-4 NFR-8
@OptIn(UnstableApi::class)
class Crossfader(
    first: Deck,
    private val second: () -> Deck,
    private val attributes: AudioAttributes,
    private val choices: StateFlow<CrossfadeChoices>,
    private val scope: CoroutineScope,
    private val usable: (Song) -> Boolean,
    private val onSwap: (Deck, Long) -> Unit,
    private val onEnd: () -> Unit,
) {
    var active = first
        private set
    private var resting: Deck? = null
    private var loaded = false
    private var fading: Job? = null
    private var watching: Job? = null
    private var told: NoCrossfade? = null
    private var toldFailure = false
    private var volumes = Volumes(0f, 1f)

    // Spec 040, REQ-14 NFR-4
    var level = 1f
        set(value) {
            if (field == value) return
            field = value
            apply()
        }

    var leaving = false
        set(value) {
            field = value
            if (!value) wake()
        }

    // Spec 041, REQ-3
    var stopsAtEnd = false
        set(value) {
            field = value
            active.exo.pauseAtEndOfMediaItems = value
            if (value) discard() else wake()
        }

    init {
        first.exo.addListener(listenerOf(first.exo))
        scope.launch {
            choices.collect {
                discard()
                forget()
                wake()
            }
        }
    }

    fun release() {
        fading?.cancel()
        watching?.cancel()
        resting?.exo?.release()
        active.exo.release()
    }

    // Spec 017, NFR-5
    fun letGo() {
        end()
        discard()
    }

    private fun wake() {
        if (watching?.isActive == true || !due()) return
        watching = scope.launch {
            while (due()) delay(look())
        }
    }

    private fun due() = choices.value.on && !stopsAtEnd && !leaving && fading == null && active.exo.isPlaying

    private fun look(): Long {
        val exo = active.exo
        val chosen = choices.value
        val current = exo.currentMediaItem?.let(::songOf) ?: return POLL_MS
        val length = exo.duration.takeIf { it != C.TIME_UNSET }
        if (length == null) {
            tell(NoCrossfade.UnknownLength)
            return POLL_MS
        }
        val left = length - exo.currentPosition
        val early = left - chosen.seconds * 1_000L - LOAD_AHEAD_MS
        if (early > 0) return early.coerceAtMost(POLL_MS)
        if (active.player.loading) return SOON_MS
        val nextIndex = exo.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) {
            tell(NoCrossfade.LastSong)
            return POLL_MS
        }
        val next = songOf(exo.getMediaItemAt(nextIndex))
        if (!usable(next)) {
            tellFailure("the next song is on an ejected card")
            return POLL_MS
        }
        val album = exo.albumInOrder
        fun planned(nextLength: Long?) = transitionBetween(
            choices = chosen,
            current = Sounding(current.albumId, length),
            positionMs = 0,
            next = Sounding(next.albumId, nextLength),
            albumInOrder = album,
        )
        val copy = resting?.takeIf { loaded }?.exo
        if (copy == null) {
            val before = planned(next.seconds?.let { it * 1_000L })
            if (before == Transition.Cut(NoCrossfade.SameAlbum)) {
                tell(NoCrossfade.SameAlbum)
                return POLL_MS
            }
            load(nextIndex)
            return SOON_MS
        }
        if (copy.playerError != null) {
            tellFailure("the next song did not load")
            return POLL_MS
        }
        if (copy.playbackState != Player.STATE_READY) return SOON_MS
        when (val transition = planned(copy.duration.takeIf { it != C.TIME_UNSET })) {
            is Transition.Cut -> tell(transition.why)
            is Transition.Fade -> {
                val wait = left - transition.ms
                if (wait > 0) return wait.coerceIn(SOON_MS, POLL_MS)
                if (left < SHORTEST_FADE_MS) tell(NoCrossfade.NoTime) else start(minOf(transition.ms, left))
            }
        }
        return POLL_MS
    }

    private fun load(index: Int) {
        val from = active.exo
        val to = (resting ?: second().also { resting = it; it.exo.addListener(listenerOf(it.exo)) }).exo
        to.volume = 0f
        to.shuffleModeEnabled = false
        to.playlistMetadata = MediaMetadata.EMPTY
        to.setMediaItems(List(from.mediaItemCount, from::getMediaItemAt), index, 0)
        to.shuffleModeEnabled = from.shuffleModeEnabled
        if (from.shuffleModeEnabled) {
            to.setShuffleOrder(DefaultShuffleOrder(from.playOrder().toIntArray(), System.nanoTime()))
        }
        to.playlistMetadata = from.playlistMetadata
        to.repeatMode = from.repeatMode
        to.prepare()
        loaded = true
    }

    private fun start(ms: Long) {
        val from = active
        val to = resting ?: return
        val outgoing = from.exo.currentMediaItem?.let(::songOf) ?: return
        val incoming = to.exo.currentMediaItem?.let(::songOf) ?: return
        Log.i(PLAYBACK_LOG, "Crossfade: ${outgoing.title} -> ${incoming.title}, $ms ms")
        from.exo.setAudioAttributes(attributes, false)
        to.exo.setAudioAttributes(attributes, true)
        from.exo.pauseAtEndOfMediaItems = true
        to.exo.play()
        loaded = false
        forget()
        active = to
        resting = from
        volumes = volumesAt(0, ms)
        fading = scope.launch {
            while (to.exo.currentPosition < ms) {
                volumes = volumesAt(to.exo.currentPosition, ms)
                apply()
                delay(FADE_STEP_MS)
            }
            end()
        }
        onSwap(to, ms)
    }

    private fun end() {
        val job = fading ?: return
        fading = null
        job.cancel()
        onEnd()
        volumes = Volumes(0f, 1f)
        apply()
        resting?.let { rest(it.exo) }
        wake()
    }

    private fun apply() {
        active.exo.volume = volumes.incoming * level
        if (fading != null) resting?.exo?.volume = volumes.outgoing * level
    }

    private fun discard() {
        if (!loaded) return
        loaded = false
        resting?.let { rest(it.exo) }
    }

    private fun rest(exo: ExoPlayer) {
        exo.pause()
        exo.stop()
        exo.clearMediaItems()
        exo.pauseAtEndOfMediaItems = false
    }

    private fun tell(why: NoCrossfade) {
        if (told == why) return
        told = why
        log(why.name)
    }

    private fun tellFailure(why: String) {
        if (toldFailure) return
        toldFailure = true
        log(why)
    }

    private fun log(why: String) {
        val current = active.exo.currentMediaItem?.let(::songOf) ?: return
        Log.i(PLAYBACK_LOG, "No crossfade after ${current.title}: $why")
    }

    private fun forget() {
        told = null
        toldFailure = false
    }

    private fun listenerOf(exo: ExoPlayer) = object : Player.Listener {
        private val isActive get() = exo === active.exo

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isActive && isPlaying) wake()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (isActive && !playWhenReady) end()
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (isActive && playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) end()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (!isActive) return
            val moved = reason == Player.DISCONTINUITY_REASON_SEEK ||
                reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                reason == Player.DISCONTINUITY_REASON_REMOVE
            if (moved) end()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (isActive) {
                end()
                discard()
                return
            }
            val title = exo.currentMediaItem?.mediaMetadata?.title
            Log.w(PLAYBACK_LOG, "$title, in the resting player: ${error.errorCodeName}, ${error.cause}")
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!isActive) return
            val unexplained = told == null && !toldFailure
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && choices.value.on && unexplained) {
                Log.i(PLAYBACK_LOG, "No crossfade into ${mediaItem?.mediaMetadata?.title}: it was not ready in time")
            }
            discard()
            forget()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (isActive && reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) discard()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (isActive) discard()
        }

        override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) {
            if (isActive) discard()
        }
    }
}

fun songOf(item: MediaItem): Song = item.localConfiguration?.tag as Song
