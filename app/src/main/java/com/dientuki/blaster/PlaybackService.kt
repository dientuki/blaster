package com.dientuki.blaster

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.OptIn
import androidx.glance.appwidget.updateAll
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.launch

const val PLAYBACK_LOG = "BlasterPlayback"
private const val ARTWORK_PIXELS = 256

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var lockScreen: LockScreenNotifier? = null
    private val artworks = mutableMapOf<Int, ByteArray>()
    private val app get() = application as BlasterApplication

    // Spec 002, REQ-16
    private val publisher = object : Player.Listener {
        @OptIn(UnstableApi::class)
        override fun onEvents(player: Player, events: Player.Events) {
            if (player.mediaItemCount == 0) return
            val order = playOrder(player)
            val nowPlaying = NowPlaying(
                queue = order.map { app.library.song(player.getMediaItemAt(it).mediaId) },
                index = order.indexOf(player.currentMediaItemIndex),
                playing = !Util.shouldShowPlayButton(player),
                shuffled = player.shuffleModeEnabled,
            )
            if (player.isPlaying) remember(nowPlaying.song)
            publish(nowPlaying)
            lockScreen?.update(nowPlaying)
        }
    }

    private val resolver = object : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> =
            Futures.immediateFuture(mediaItems.map { mediaItem(app.library.song(it.mediaId)) })
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this, renderers(), sources())
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        app.lockStyle
        lockScreen = LockScreenNotifier(this)
        player.addListener(shuffleFromCurrent(player))
        player.addListener(skipFailed(player))
        player.addListener(publisher)
        refreshWidget()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.playback_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification)
        setMediaNotificationProvider(notificationProvider)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, QueuePlayer(player))
            .setCallback(resolver)
            .setSessionActivity(openApp)
            .build()
    }

    // Spec 010, REQ-1
    @OptIn(UnstableApi::class)
    private fun renderers() = object : DefaultRenderersFactory(this) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioOutputPlaybackParams: Boolean,
        ): AudioSink =
            DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                .setAudioProcessors(arrayOf(TrackGainProcessor()))
                .build()
    }

    // Spec 010, REQ-5
    @OptIn(UnstableApi::class)
    private fun sources() = DefaultMediaSourceFactory(this).setLoadErrorHandlingPolicy(
        object : DefaultLoadErrorHandlingPolicy() {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo) = C.TIME_UNSET
        },
    )

    // Spec 010, REQ-5 NFR-1 NFR-3
    private fun skipFailed(player: ExoPlayer) = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            Log.w(PLAYBACK_LOG, "${player.mediaMetadata.title}: ${error.errorCodeName}, ${error.cause}")
            app.songFailures.trySend(Unit)
            if (!player.hasNextMediaItem()) return
            player.seekToNextMediaItem()
            player.prepare()
        }
    }

    // Spec 002, REQ-29
    @OptIn(UnstableApi::class)
    private fun shuffleFromCurrent(player: ExoPlayer) = object : Player.Listener {
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (!shuffleModeEnabled) return
            val current = player.currentMediaItemIndex
            val others = (0 until player.mediaItemCount).filter { it != current }.shuffled()
            val order = (listOf(current) + others).toIntArray()
            player.setShuffleOrder(DefaultShuffleOrder(order, System.nanoTime()))
        }
    }

    @OptIn(UnstableApi::class)
    private fun playOrder(player: Player): List<Int> {
        val timeline = player.currentTimeline
        val shuffled = player.shuffleModeEnabled
        return generateSequence(timeline.getFirstWindowIndex(shuffled)) { index ->
            timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffled).takeIf { it != C.INDEX_UNSET }
        }.toList()
    }

    private fun remember(song: Song) {
        val history = app.history.value
        if (history.firstOrNull() == song) return
        app.history.value = listOf(song) + (history - song)
    }

    // Spec 002, REQ-16
    private fun publish(nowPlaying: NowPlaying?) {
        if (app.nowPlaying.value == nowPlaying) return
        app.nowPlaying.value = nowPlaying
        refreshWidget()
    }

    private fun refreshWidget() {
        val context = app
        context.scope.launch { PlayerWidget().updateAll(context) }
    }

    // Spec 002, REQ-33
    private fun artwork(cover: Int): ByteArray = artworks.getOrPut(cover) {
        ByteArrayOutputStream().use { bytes ->
            coverBitmap(this, cover, ARTWORK_PIXELS).compress(Bitmap.CompressFormat.PNG, 100, bytes)
            bytes.toByteArray()
        }
    }

    private fun mediaItem(song: Song): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(song.source)
            .setTag(song.trackGainDb)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artists.joinToString(getString(R.string.detail_separator)))
                    .setArtworkData(artwork(app.library.albumOf(song).cover), MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    .build(),
            )
            .build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        lockScreen?.release()
        lockScreen = null
        publish(null)
        super.onDestroy()
    }
}
