package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.FlagSet
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import java.util.concurrent.CopyOnWriteArraySet

enum class Held { Waiting, Leaving }

private data class Reported(val playWhenReady: Boolean, val suppression: Int, val playing: Boolean)

// Spec 002, REQ-14
@OptIn(UnstableApi::class)
class QueuePlayer(
    private val player: ExoPlayer,
    private val end: QueueEnd,
    private val gate: SoundGate,
    private val separator: String,
    private val onLoaded: (QueuePlayer) -> Unit,
    private val onAsked: (QueuePlayer, Long, Int) -> Unit,
    private val editor: () -> QueueEditor?,
    private val onLongAdd: (QueuePlayer) -> Unit,
) : ForwardingPlayer(player) {
    // Spec 046, NFR-3
    private class Adding(val items: List<MediaItem>, var done: Int, val at: Int, val next: Boolean)

    private var adding: Adding? = null

    private class Asked(val items: List<MediaItem>, val at: Long, val rest: QueueRest?)

    // Spec 034, REQ-12
    private var asked: Asked? = null
    private var rest: QueueRest? = null
    private var expected: Pair<RestoredQueue, List<MediaItem>>? = null

    var loading = false
        private set

    // Spec 026, REQ-18
    private var goingBack = false

    // Spec 040, REQ-8 REQ-11
    var held: Held? = null
        set(value) {
            field = value
            report()
        }

    // Spec 041, REQ-6
    var note: String? = null
        set(value) {
            if (field == value) return
            field = value
            tellMetadata()
        }

    private val listeners = CopyOnWriteArraySet<Player.Listener>()
    private var forwarding = false
    private var told = Reported(player.playWhenReady, player.playbackSuppressionReason, player.isPlaying)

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

    fun skipFailed(): Boolean {
        val back = goingBack
        goingBack = false
        player.currentMediaItem?.let { failed += it.mediaId }
        if ((0 until player.mediaItemCount).all { player.getMediaItemAt(it).mediaId in failed }) return false
        if (back) {
            if (!hasSongBefore()) return false
            player.seekToPreviousMediaItem()
            goingBack = true
        } else {
            if (!player.hasNextMediaItem()) return false
            player.seekToNextMediaItem()
        }
        player.prepare()
        return true
    }

    override fun getMediaMetadata(): MediaMetadata {
        val own = player.mediaMetadata
        val added = note ?: return own
        val artist = listOfNotNull(own.artist?.toString()?.takeIf { it.isNotEmpty() }, added).joinToString(separator)
        return own.buildUpon().setArtist(artist).build()
    }

    private fun tellMetadata() {
        val metadata = mediaMetadata
        listeners.forEach { it.onMediaMetadataChanged(metadata) }
        val events = Player.Events(FlagSet.Builder().add(Player.EVENT_MEDIA_METADATA_CHANGED).build())
        listeners.forEach { it.onEvents(this, events) }
    }

    fun stayPut() {
        goingBack = false
    }

    fun expect(queue: RestoredQueue, items: List<MediaItem>) {
        expected = queue to items
    }

    // Spec 034, REQ-12
    fun ask(items: List<MediaItem>, at: Long, rest: QueueRest?) {
        asked = Asked(items, at, rest)
    }

    // Spec 034, REQ-12
    fun addPart(): Boolean {
        if (adding != null) return addedPart()
        val waiting = rest ?: return false
        if (!waiting.isEmpty) {
            val current = player.currentMediaItemIndex
            val order = if (player.shuffleModeEnabled && waiting.order == null) player.playOrder() else null
            val (at, items) = waiting.next(player.mediaItemCount)
            if (at == 0) editor()?.addedAtStart(items.size)
            player.addMediaItems(at, items)
            if (order != null) reshuffle(order, current, at, items.size)
        }
        if (!waiting.isEmpty) return true
        rest = null
        waiting.order?.let { setOrder(it) }
        waiting.whenDone()
        loading = false
        onLoaded(this)
        return false
    }

    // Spec 046, NFR-3
    private fun addedPart(): Boolean {
        val waiting = adding ?: return rest != null
        val part = waiting.items.subList(waiting.done, minOf(waiting.done + REST_PART, waiting.items.size))
        val at = waiting.at + waiting.done
        insert(at, part, waiting.next, if (waiting.done == 0) player.currentMediaItemIndex else at - 1)
        waiting.done += part.size
        if (waiting.done < waiting.items.size) return true
        adding = null
        if (rest != null) return true
        loading = false
        onLoaded(this)
        return false
    }

    fun finishAdding() {
        while (adding != null) addedPart()
    }

    private fun setOrder(order: List<Int>) {
        if (order.size != player.mediaItemCount) return
        player.setShuffleOrder(DefaultShuffleOrder(order.toIntArray(), System.nanoTime()))
    }

    // Spec 044, NFR-3
    class Pending(val before: List<MediaItem>, val after: List<MediaItem>)

    fun pending(): Pending = rest?.let { Pending(it.items(it.idsBefore), it.items(it.idsAfter)) }
        ?: Pending(emptyList(), emptyList())

    val missingIds: List<String>
        get() = adding?.let { waiting -> waiting.items.drop(waiting.done).map { it.mediaId } }.orEmpty() +
            rest?.let { if (player.shuffleModeEnabled) it.idsBefore + it.idsAfter else it.idsAfter }.orEmpty()

    // Spec 044, REQ-1
    fun drop(index: Int) {
        finishAdding()
        player.removeMediaItem(index)
    }

    // Spec 044, REQ-2 REQ-3
    fun restore(at: Int, item: MediaItem, turn: Int) {
        finishAdding()
        if (!player.shuffleModeEnabled) {
            player.addMediaItem(at, item)
            return
        }
        val order = player.playOrder().map { if (it >= at) it + 1 else it }
        player.addMediaItem(at, item)
        val place = turn.coerceIn(0, order.size)
        setOrder(order.take(place) + at + order.drop(place))
    }

    // Spec 044, REQ-4
    fun dropFollowing() {
        finishAdding()
        rest?.dropAfter()
        player.removeMediaItems(player.currentMediaItemIndex + 1, player.mediaItemCount)
        finishIfEmpty()
    }

    fun keepHeard() {
        finishAdding()
        val current = player.currentMediaItemIndex
        val order = player.playOrder()
        val heard = order.take(order.indexOf(current))
        val before = heard.filter { it < current }.sorted()
        val after = heard.filter { it > current }.sorted()
        val items = (before + after).map(player::getMediaItemAt)
        rest = null
        loading = false
        player.removeMediaItems(current + 1, player.mediaItemCount)
        player.removeMediaItems(0, current)
        player.addMediaItems(0, items.take(before.size))
        player.addMediaItems(items.drop(before.size))
        val moved = (before + after).withIndex().associate { (index, was) ->
            was to if (index < before.size) index else index + 1
        }
        setOrder(heard.map(moved::getValue) + before.size)
        onLoaded(this)
    }

    private fun finishIfEmpty() {
        if (rest?.isEmpty != true) return
        rest = null
        loading = false
        onLoaded(this)
    }

    fun bringBack(items: List<MediaItem>, at: Int, order: List<Int>?, whenDone: () -> Unit) {
        finishAdding()
        val current = player.currentMediaItemIndex
        player.removeMediaItems(current + 1, player.mediaItemCount)
        player.removeMediaItems(0, current)
        val byId = items.associateBy { it.mediaId }
        val ids = items.map { it.mediaId }
        rest = QueueRest(ids.subList(0, at), ids.subList(at + 1, ids.size), REST_PART, byId::get, order, whenDone)
        loading = true
        if (items.size <= REST_PART) finishLoading()
    }

    fun finishLoading() {
        finishAdding()
        while (addPart()) Unit
    }

    private fun reshuffle(order: List<Int>, current: Int, at: Int, added: Int) {
        val shift = { index: Int -> if (index >= at) index + added else index }
        val heard = order.take(order.indexOf(current) + 1).map(shift)
        val done = heard.toHashSet()
        val others = (0 until player.mediaItemCount).filter { it !in done }.shuffled()
        player.setShuffleOrder(DefaultShuffleOrder((heard + others).toIntArray(), System.nanoTime()))
    }

    // Spec 040, REQ-5 REQ-7
    override fun play() = gate.play()

    override fun pause() = gate.pause()

    override fun setPlayWhenReady(playWhenReady: Boolean) = if (playWhenReady) gate.play() else gate.pause()

    override fun stop() = gate.stop()

    override fun getPlayWhenReady(): Boolean = when (held) {
        Held.Waiting -> true
        Held.Leaving -> false
        null -> player.playWhenReady
    }

    override fun getPlaybackSuppressionReason(): Int = when (held) {
        Held.Waiting -> Player.PLAYBACK_SUPPRESSION_REASON_UNSUITABLE_AUDIO_OUTPUT
        Held.Leaving -> Player.PLAYBACK_SUPPRESSION_REASON_NONE
        null -> player.playbackSuppressionReason
    }

    override fun isPlaying(): Boolean = held == null && player.isPlaying

    override fun addListener(listener: Player.Listener) {
        if (!forwarding) {
            forwarding = true
            told = reported()
            player.addListener(Forwarded(this, listeners, ::report))
        }
        listeners += listener
    }

    override fun removeListener(listener: Player.Listener) {
        listeners -= listener
    }

    private fun reported() = Reported(playWhenReady, playbackSuppressionReason, isPlaying)

    private fun report() {
        val now = reported()
        val before = told
        if (now == before) return
        told = now
        val flags = FlagSet.Builder()
        if (now.playWhenReady != before.playWhenReady) {
            flags.add(Player.EVENT_PLAY_WHEN_READY_CHANGED)
            val reason = Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
            listeners.forEach {
                it.onPlayWhenReadyChanged(now.playWhenReady, reason)
                it.onPlayerStateChanged(now.playWhenReady, playbackState)
            }
        }
        if (now.suppression != before.suppression) {
            flags.add(Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED)
            listeners.forEach { it.onPlaybackSuppressionReasonChanged(now.suppression) }
        }
        if (now.playing != before.playing) {
            flags.add(Player.EVENT_IS_PLAYING_CHANGED)
            listeners.forEach { it.onIsPlayingChanged(now.playing) }
        }
        val events = Player.Events(flags.build())
        listeners.forEach { it.onEvents(this, events) }
    }

    // Spec 018, REQ-6
    override fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int, startPositionMs: Long) {
        goingBack = false
        val queue = expected
            ?.takeIf { (_, items) -> items.size == mediaItems.size && items.first() === mediaItems.first() }
            ?.first
        val sent = asked?.takeIf {
            it.items.size == mediaItems.size && it.items.firstOrNull() === mediaItems.firstOrNull()
        }
        asked = null
        adding = null
        rest = null
        loading = false
        editor()?.newQueue(queue?.takenOut.orEmpty())
        end.load(queue?.atEnd ?: AfterQueue.Stop)
        if (queue == null) {
            expected = null
            rest = sent?.rest
            loading = rest != null
            player.setMediaItems(mediaItems, startIndex, startPositionMs)
            sent?.let { onAsked(this, it.at, mediaItems.size) }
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
        player.playlistMetadata = when {
            queue.fromPlaylist -> playlistMark(queue.name)
            queue.album != null -> albumMark(queue.album, queue.name)
            else -> namedMark(queue.name)
        }
        queue.radio?.let { player.markRadio(it, queue.name) }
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
        if (!hasNextMediaItem()) finishLoading()
        if (!hasNextMediaItem()) return
        seekToNextMediaItem()
        prepare()
        play()
    }

    override fun setMediaItems(mediaItems: List<MediaItem>, resetPosition: Boolean) {
        adding = null
        rest = null
        loading = false
        editor()?.newQueue(emptySet())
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
        if (shuffleModeEnabled != player.shuffleModeEnabled) {
            finishAdding()
            editor()?.changed()
            end.takeBack(this)
        }
        player.shuffleModeEnabled = shuffleModeEnabled
    }

    override fun removeMediaItem(index: Int) = removeMediaItems(index, index + 1)

    override fun removeMediaItems(fromIndex: Int, toIndex: Int) {
        finishAdding()
        editor()?.changed()
        end.takeBack(this)
        if (toIndex >= player.mediaItemCount) rest?.dropAfter()
        if (fromIndex == 0) rest?.dropBefore()
        player.removeMediaItems(fromIndex, toIndex)
    }

    // Spec 034, REQ-10
    override fun moveMediaItem(currentIndex: Int, newIndex: Int) {
        finishAdding()
        editor()?.changed()
        if (!player.shuffleModeEnabled) {
            player.moveMediaItem(currentIndex, newIndex)
            return
        }
        val order = player.playOrder()
        val reordered = moved(order, currentIndex, order.indexOf(newIndex)).toIntArray()
        player.setShuffleOrder(DefaultShuffleOrder(reordered, System.nanoTime()))
    }

    fun bring(items: List<MediaItem>) {
        finishLoading()
        insert(player.mediaItemCount, items, next = false)
    }

    fun dropFrom(index: Int) = player.removeMediaItems(index, player.mediaItemCount)

    private fun hasSongBefore(): Boolean = player.currentTimeline
        .takeUnless { it.isEmpty }
        ?.getPreviousWindowIndex(player.currentMediaItemIndex, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        .let { it != null && it != C.INDEX_UNSET }

    override fun addMediaItem(mediaItem: MediaItem) = addMediaItems(listOf(mediaItem))

    override fun addMediaItems(mediaItems: List<MediaItem>) {
        editor()?.changed()
        finishLoading()
        end.takeBack(this)
        add(player.mediaItemCount, mediaItems, next = false)
    }

    override fun addMediaItem(index: Int, mediaItem: MediaItem) = addMediaItems(index, listOf(mediaItem))

    override fun addMediaItems(index: Int, mediaItems: List<MediaItem>) {
        val next = index == player.currentMediaItemIndex + 1
        if (!next && index >= player.mediaItemCount) {
            addMediaItems(mediaItems)
            return
        }
        editor()?.changed()
        finishAdding()
        end.takeBack(this)
        add(index.coerceAtMost(player.mediaItemCount), mediaItems, next)
    }

    // Spec 046, NFR-3
    private fun add(at: Int, items: List<MediaItem>, next: Boolean) {
        if (items.size <= REST_PART) {
            insert(at, items, next)
            return
        }
        adding = Adding(items, 0, at, next)
        loading = true
        addedPart()
        onLongAdd(this)
    }

    // Spec 002, REQ-51
    private fun insert(at: Int, items: List<MediaItem>, next: Boolean, follows: Int = player.currentMediaItemIndex) {
        if (!player.shuffleModeEnabled) {
            player.addMediaItems(at, items)
            return
        }
        val order = player.playOrder()
        val after = follows.takeIf { next }
        player.addMediaItems(at, items)
        val reordered = orderWith(order, at, items.size, after).toIntArray()
        player.setShuffleOrder(DefaultShuffleOrder(reordered, System.nanoTime()))
    }
}

@OptIn(UnstableApi::class)
class Forwarded(
    private val owner: Player,
    private val listeners: Set<Player.Listener>,
    private val report: () -> Unit,
) : Player.Listener {
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = Unit

    override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) = Unit

    override fun onIsPlayingChanged(isPlaying: Boolean) = Unit

    override fun onPlayerStateChanged(playWhenReady: Boolean, playbackState: Int) =
        tell { it.onPlayerStateChanged(owner.playWhenReady, playbackState) }

    override fun onEvents(player: Player, events: Player.Events) {
        report()
        tell { it.onEvents(owner, events) }
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) = tell { it.onTimelineChanged(timeline, reason) }
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = tell { it.onMediaItemTransition(mediaItem, reason) }
    override fun onTracksChanged(tracks: Tracks) = tell { it.onTracksChanged(tracks) }
    override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) = tell { it.onMediaMetadataChanged(owner.mediaMetadata) }
    override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) = tell { it.onPlaylistMetadataChanged(mediaMetadata) }
    override fun onIsLoadingChanged(isLoading: Boolean) = tell { it.onIsLoadingChanged(isLoading) }
    override fun onLoadingChanged(isLoading: Boolean) = tell { it.onLoadingChanged(isLoading) }
    override fun onAvailableCommandsChanged(availableCommands: Player.Commands) = tell { it.onAvailableCommandsChanged(availableCommands) }
    override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) =
        tell { it.onTrackSelectionParametersChanged(parameters) }
    override fun onPlaybackStateChanged(playbackState: Int) = tell { it.onPlaybackStateChanged(playbackState) }
    override fun onRepeatModeChanged(repeatMode: Int) = tell { it.onRepeatModeChanged(repeatMode) }
    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = tell { it.onShuffleModeEnabledChanged(shuffleModeEnabled) }
    override fun onPlayerError(error: PlaybackException) = tell { it.onPlayerError(error) }
    override fun onPlayerErrorChanged(error: PlaybackException?) = tell { it.onPlayerErrorChanged(error) }
    override fun onPositionDiscontinuity(reason: Int) = tell { it.onPositionDiscontinuity(reason) }
    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) =
        tell { it.onPositionDiscontinuity(oldPosition, newPosition, reason) }
    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
        tell { it.onPlaybackParametersChanged(playbackParameters) }
    override fun onSeekBackIncrementChanged(seekBackIncrementMs: Long) = tell { it.onSeekBackIncrementChanged(seekBackIncrementMs) }
    override fun onSeekForwardIncrementChanged(seekForwardIncrementMs: Long) =
        tell { it.onSeekForwardIncrementChanged(seekForwardIncrementMs) }
    override fun onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs: Long) =
        tell { it.onMaxSeekToPreviousPositionChanged(maxSeekToPreviousPositionMs) }
    override fun onAudioSessionIdChanged(audioSessionId: Int) = tell { it.onAudioSessionIdChanged(audioSessionId) }
    override fun onAudioAttributesChanged(audioAttributes: AudioAttributes) = tell { it.onAudioAttributesChanged(audioAttributes) }
    override fun onVolumeChanged(volume: Float) = tell { it.onVolumeChanged(volume) }
    override fun onSkipSilenceEnabledChanged(skipSilenceEnabled: Boolean) = tell { it.onSkipSilenceEnabledChanged(skipSilenceEnabled) }
    override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) = tell { it.onDeviceInfoChanged(deviceInfo) }
    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) = tell { it.onDeviceVolumeChanged(volume, muted) }
    override fun onVideoSizeChanged(videoSize: VideoSize) = tell { it.onVideoSizeChanged(videoSize) }
    override fun onSurfaceSizeChanged(width: Int, height: Int) = tell { it.onSurfaceSizeChanged(width, height) }
    override fun onRenderedFirstFrame() = tell { it.onRenderedFirstFrame() }
    override fun onCues(cues: List<Cue>) = tell { it.onCues(cues) }
    override fun onCues(cueGroup: CueGroup) = tell { it.onCues(cueGroup) }
    override fun onMetadata(metadata: Metadata) = tell { it.onMetadata(metadata) }

    private fun tell(call: (Player.Listener) -> Unit) = listeners.forEach(call)
}

@OptIn(UnstableApi::class)
fun Player.playOrder(): List<Int> {
    val timeline = currentTimeline
    val shuffled = shuffleModeEnabled
    return generateSequence(timeline.getFirstWindowIndex(shuffled).takeIf { it != C.INDEX_UNSET }) { index ->
        timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffled).takeIf { it != C.INDEX_UNSET }
    }.toList()
}
