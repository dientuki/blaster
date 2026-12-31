package com.dientuki.blaster

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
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
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.random.Random
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield

const val PLAYBACK_LOG = "BlasterPlayback"

private const val POSITION_SAVE_MS = 5_000L

// Spec 041, NFR-2
private val SILENT_EVENTS =
    setOf(Player.EVENT_VOLUME_CHANGED, Player.EVENT_AUDIO_ATTRIBUTES_CHANGED, Player.EVENT_MEDIA_METADATA_CHANGED)

private val TOGGLE_KEYS = setOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK)

private val PLAY_KEYS =
    setOf(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK)

private const val HEARD_WITHIN_MS = 5_000L
private const val MEASURED_SONGS = 500

private class AlbumInOrder {
    @Volatile
    var id: String? = null
}

open class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var lockScreen: LockScreenNotifier? = null
    private var order = emptyList<Int>()
    private var queue = emptyList<Song>()
    private var paths = emptyList<String>()
    private var turns = emptyList<Int>()
    private var restoredFrom: Library? = null
    private var crossfader: Crossfader? = null
    private var editor: QueueEditor? = null
    private var gate: SoundGate? = null
    private var sleep: SleepWatch? = null
    private var outputs: OutputWatch? = null
    private var playback: HandlerThread? = null
    private var seed: Deferred<RadioSeed?>? = null
    private var seeded: RadioOrigin? = null
    private val ejected = mutableSetOf<String>()
    private var adding: Job? = null
    private var ticking: Job? = null
    // Spec 034, REQ-12
    private var filling: Job? = null
    // Spec 018, NFR-4
    private var settled = false
    private var answering: Job? = null
    private var lastStartId = 0
    private val scope = MainScope()
    private var ejection: BroadcastReceiver? = null
    private val app get() = application as BlasterApplication
    // Spec 034, NFR-2
    private val queueEnd by lazy {
        QueueEnd(
            choice = app.afterQueue,
            scope = scope,
            library = { app.library.value ?: restoredFrom },
            folders = { app.libraryFolders.connected().mapTo(HashSet()) { it.uri.toString() } },
            itemOf = ::mediaItem,
            stops = { app.sleep.value == Sleep.QueueEnd },
            leftOut = { editor?.takenOut.orEmpty() },
            unnamed = { app.unnamedArtists },
        )
    }
    // Spec 018, NFR-3
    private val lastRead by lazy { app.lastQueue.restored() }
    private val listening = Listening(
        now = SystemClock::elapsedRealtime,
        onHeard = { path ->
            app.listens.add(path)
            Log.i(PLAYBACK_LOG, "Heard: $path")
        },
        onLeft = { path -> app.history.add(path) },
    )

    private val resolver = object : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            val library = app.library.value
            val resolve = { mediaItems.mapNotNull { library?.song(it.mediaId)?.let(::mediaItem) } }
            // Spec 046, NFR-3
            if (mediaItems.size <= REST_PART) return Futures.immediateFuture(resolve())
            val resolved = SettableFuture.create<List<MediaItem>>()
            scope.launch {
                val started = SystemClock.elapsedRealtime()
                resolved.set(withContext(Dispatchers.Default) { resolve() })
                Log.i(PLAYBACK_LOG, "Prepared ${mediaItems.size} songs in ${SystemClock.elapsedRealtime() - started} ms")
            }
            return resolved
        }

        // Spec 040, REQ-8
        @OptIn(UnstableApi::class)
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent,
        ): Boolean {
            val key = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
            if (gate?.waiting != true || key.keyCode !in TOGGLE_KEYS) return false
            if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) session.player.play()
            return true
        }

        // Spec 034, REQ-12 NFR-1
        @OptIn(UnstableApi::class)
        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val at = SystemClock.elapsedRealtime()
            val player = crossfader?.active?.player
            val library = app.library.value
            if (player == null || library == null) {
                return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
            }
            val itemOf = { id: String -> app.library.value?.song(id)?.let(::mediaItem) }
            val ids = mediaItems.map { it.mediaId }.filter { library.song(it) != null }
            val size = partSize(app.loadSpeeds.last)
            val start = startIndex.coerceIn(0, (ids.size - 1).coerceAtLeast(0))
            val part = if (ids.size > size) firstPart(ids.size, start, size) else ids.indices
            val items = part.mapNotNull { itemOf(ids[it]) }
            val rest = if (items.size == ids.size) {
                null
            } else {
                QueueRest(ids.subList(0, part.first), ids.subList(part.last + 1, ids.size), max(size, REST_PART), itemOf)
            }
            player.ask(items, at, rest)
            val place = if (startIndex == C.INDEX_UNSET) startIndex else start - part.first
            return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(items, place, startPositionMs))
        }

        // Spec 018, REQ-4 REQ-8
        @OptIn(UnstableApi::class)
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val resumed = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            scope.launch {
                val restored = lastRead.await()
                app.loudness.read()
                if (restored == null) {
                    resumed.setException(UnsupportedOperationException("No queue to resume"))
                    return@launch
                }
                val items = expect(restored)
                resumed.set(MediaSession.MediaItemsWithStartPosition(items, restored.place, restored.positionMs))
            }
            return resumed
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        // Spec 017, REQ-5
        val thread = HandlerThread("BlasterAudio", Process.THREAD_PRIORITY_AUDIO).apply { start() }
        playback = thread
        app.lockStyle
        app.loadSpeeds
        lockScreen = LockScreenNotifier(this)
        // Spec 040, REQ-5
        gate = SoundGate(
            context = this,
            scope = scope,
            crossfader = { crossfader },
            choices = app.fades.current,
            // Spec 041, REQ-8
            over = { sleep?.expire() == true },
            // Spec 045, REQ-4
            followsAndroid = { outputs?.followsAndroid != false },
        ) {
            app.notices.trySend(Notice.NoSound)
            // Spec 040, REQ-5
            app.lingerAgain()
        }
        // Spec 041, REQ-6
        sleep = SleepWatch(
            timer = app.sleep,
            scope = scope,
            crossfader = { crossfader },
            gate = { gate },
            playing = app.nowPlaying,
            languages = app.languages,
            text = { resources.sleepText(it) },
            onChange = ::followSleep,
        )
        // Spec 044, REQ-1 REQ-11
        editor = QueueEditor(
            scope = scope,
            player = { crossfader?.active?.player },
            end = queueEnd,
            choice = app.afterQueue,
            edited = ::followEdit,
            load = ::fillRest,
        ) { songs, name ->
            app.playlists.send(songs, emptyList(), name) { app.queueSaved(name) }
        }
        app.queueEditor.value = editor
        // Spec 045, REQ-1
        outputs = OutputWatch(
            context = this,
            connected = app.connectedOutputs,
            scope = scope,
            state = app.output,
            choice = app.outputChoice,
            crossfader = { crossfader },
            gate = { gate },
        ) {
            app.notices.trySend(Notice.OutputFailed)
        }
        app.outputWatch = outputs
        val first = deck(audioAttributes, thread.looper, sounds = true)
        app.spectrum.value = first.heard
        ejection = releaseBeforeEjection()
        refreshWidget()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.playback_channel_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification)
        setMediaNotificationProvider(notificationProvider)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            openAppIntent(this),
            PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, first.player)
            .setCallback(resolver)
            .setSessionActivity(openApp)
            .build()
        crossfader = Crossfader(
            first = first,
            second = { deck(audioAttributes, thread.looper, sounds = false) },
            attributes = audioAttributes,
            choices = app.crossfade.current,
            scope = scope,
            usable = { volumeOf(it) !in ejected },
            // Spec 025, REQ-3 REQ-7
            onSwap = { deck, ms ->
                app.crossfading.value = Crossfading(SystemClock.elapsedRealtime(), ms)
                // Spec 041, REQ-6
                sleep?.tell()
                show(deck)
                outputs?.refresh()
            },
            onEnd = { app.crossfading.value = null },
        )
        // Spec 030, REQ-5 NFR-1
        // Spec 034, NFR-2
        scope.launch {
            app.library.collect {
                renameUnnamed()
                crossfader?.active?.player?.let(queueEnd::follow)
            }
        }
        restore(first.player)
        // Spec 034, REQ-6 REQ-8
        scope.launch {
            app.afterQueue.collect {
                val player = crossfader?.active?.player ?: return@collect
                queueEnd.follow(player)
                keep(player)
            }
        }
        sleep?.start()
        outputs?.start()
    }

    // Spec 041, REQ-4 REQ-5 REQ-7
    private fun followSleep() {
        val player = crossfader?.active?.player ?: return
        queueEnd.follow(player)
        goOnWithRadio(player)
    }

    // Spec 044, REQ-1 REQ-4
    @OptIn(UnstableApi::class)
    private fun followEdit(player: QueuePlayer) {
        queueEnd.follow(player)
        goOnWithRadio(player)
        refresh(player, reordered = true)
    }

    @OptIn(UnstableApi::class)
    private fun fillRest(player: QueuePlayer) {
        filling?.cancel()
        filling = scope.launch {
            while (player.addPart()) yield()
            followEdit(player)
        }
    }

    // Spec 046, NFR-3
    @OptIn(UnstableApi::class)
    private fun addRest(player: QueuePlayer) {
        val started = SystemClock.elapsedRealtime()
        scope.launch {
            while (player.addPart()) yield()
            followEdit(player)
            Log.i(PLAYBACK_LOG, "Queue of ${player.mediaItemCount} songs after adding, ${SystemClock.elapsedRealtime() - started} ms")
        }
    }

    // Spec 017, REQ-9 NFR-7
    @OptIn(UnstableApi::class)
    private fun deck(attributes: AudioAttributes, looper: Looper, sounds: Boolean): Deck {
        val feed = SpectrumFeed()
        val album = AlbumInOrder()
        val route = trackRoute()
        val exo = playerBuilder(renderers(feed, album, route), sources(), looper)
            .setAudioAttributes(attributes, sounds)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val player = QueuePlayer(
            exo,
            queueEnd,
            gate!!,
            getString(R.string.detail_separator),
            onLoaded = {
                queueEnd.follow(it)
                keep(it)
            },
            onAsked = ::fill,
            editor = { editor },
            onLongAdd = ::addRest,
        )
        exo.addListener(shuffleFromCurrent(exo))
        exo.addListener(skipFailed(exo, player))
        exo.addListener(followEnd(exo, player))
        exo.addListener(countListens(exo))
        exo.addListener(followAlbum(exo, album))
        exo.addListener(noteSettled())
        exo.addListener(gate!!.follow(exo))
        exo.addListener(sleep!!.follow(exo))
        exo.addListener(outputs!!.follow(exo, route))
        player.addListener(publisher(exo))
        player.addListener(keepRadioGoing(exo))
        return Deck(exo, player, heardBy(exo, feed))
    }

    // Spec 018, NFR-4 NFR-7
    @OptIn(UnstableApi::class)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val key = intent?.takeIf { it.action == Intent.ACTION_MEDIA_BUTTON }
            ?.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
        if (settled || key == null) return super.onStartCommand(intent, flags, startId)
        lastStartId = startId
        startForeground(
            DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
            waitingNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        if (answering?.isActive != true) answering = scope.launch { answer(intent, key, flags) }
        return START_NOT_STICKY
    }

    // Spec 018, REQ-4 REQ-8 NFR-4 NFR-6
    private suspend fun answer(intent: Intent, key: KeyEvent, flags: Int) {
        if (key.action == KeyEvent.ACTION_DOWN && key.keyCode in PLAY_KEYS) {
            val ready = lastRead.isReadyToPlay { Log.i(PLAYBACK_LOG, it) }
            if (settled) return
            if (ready) {
                settled = true
                super.onStartCommand(intent, flags, lastStartId)
                return
            }
        } else {
            Log.i(PLAYBACK_LOG, "Key dropped: ${KeyEvent.keyCodeToString(key.keyCode)} starts no music")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(lastStartId)
    }

    // Spec 018, NFR-7
    @OptIn(UnstableApi::class)
    private fun waitingNotification(): Notification =
        NotificationCompat.Builder(this, DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setSilent(true)
            .build()

    private fun noteSettled() = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState != Player.STATE_IDLE) settled = true
        }
    }

    // Spec 045, NFR-1
    protected open fun trackRoute() = TrackRoute()

    // Spec 026, NFR-4
    @OptIn(UnstableApi::class)
    protected open fun playerBuilder(
        renderers: RenderersFactory,
        sources: MediaSource.Factory,
        looper: Looper,
    ): ExoPlayer.Builder = ExoPlayer.Builder(this, renderers, sources).setPlaybackLooper(looper)

    // Spec 020, REQ-4 REQ-7 NFR-2
    private fun followAlbum(exo: ExoPlayer, album: AlbumInOrder) = object : Player.Listener {
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            album.id = exo.albumInOrder
        }

        override fun onPlaylistMetadataChanged(mediaMetadata: MediaMetadata) {
            album.id = exo.albumInOrder
        }
    }

    // Spec 028, REQ-1
    private fun heardBy(exo: ExoPlayer, feed: SpectrumFeed): () -> FloatArray? {
        val clock = HeardClock()
        return {
            val timeline = exo.currentTimeline
            if (timeline.isEmpty) {
                null
            } else {
                val song = timeline.getUidOfPeriod(exo.currentPeriodIndex)
                feed.at(song, clock.at(song, exo.currentPosition * 1_000, exo.isPlaying))
            }
        }
    }

    private fun isActive(exo: ExoPlayer) = crossfader?.active?.exo.let { it == null || it === exo }

    // Spec 034, REQ-6 REQ-7
    private fun followEnd(exo: ExoPlayer, queuePlayer: QueuePlayer) = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val changed = events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_PLAYLIST_METADATA_CHANGED,
            )
            if (changed && isActive(exo)) queueEnd.follow(queuePlayer)
        }
    }

    // Spec 002, REQ-16
    private fun publisher(exo: ExoPlayer) = object : Player.Listener {
        @OptIn(UnstableApi::class)
        override fun onEvents(player: Player, events: Player.Events) {
            // Spec 017, NFR-7
            val silent = (0 until events.size()).all { events.get(it) in SILENT_EVENTS }
            if (silent || !isActive(exo)) return
            // Spec 007, NFR-3
            val reordered = events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)
            refresh(player, reordered)
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) keepPosition(player)
        }
    }

    // Spec 016, REQ-9 NFR-5
    private fun countListens(exo: ExoPlayer) = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!isActive(exo)) return
            val atItsEnd = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            listening.start(mediaItem?.let { songOf(it).path }, atItsEnd)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (isActive(exo) && playbackState == Player.STATE_ENDED) listening.end()
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (isActive(exo)) listen(player)
        }
    }

    private fun listen(player: Player) {
        listening.update(player.isPlaying, player.duration.takeIf { it != C.TIME_UNSET })
    }

    private fun refresh(player: Player, reordered: Boolean) {
        if (player.mediaItemCount == 0) return
        if (reordered || queue.size != player.mediaItemCount) {
            order = player.playOrder()
            queue = order.map { songOf(player.getMediaItemAt(it)) }
            turns = turnsOf(order)
            paths = turns.map { queue[it].path }
        }
        val missing = crossfader?.active?.player?.missingIds.orEmpty()
        val nowPlaying = NowPlaying(
            queue = queue,
            index = order.indexOf(player.currentMediaItemIndex),
            playing = !Util.shouldShowPlayButton(player),
            shuffled = player.shuffleModeEnabled,
            radio = player.radio != null,
            order = order,
            repeats = player.repeatMode == Player.REPEAT_MODE_ALL,
            name = player.queueName,
            missing = missing.size,
            missingSeconds = missing.sumOf { id -> app.library.value?.song(id)?.takeIf { it.available }?.seconds?.toLong() ?: 0L },
            albumBrought = queueEnd.albumBrought,
        )
        publish(nowPlaying)
        lockScreen?.update(nowPlaying)
        keep(player)
    }

    // Spec 017, REQ-8
    @OptIn(UnstableApi::class)
    private fun show(deck: Deck) {
        app.spectrum.value = deck.heard
        session?.player = deck.player
        queueEnd.follow(deck.player)
        listening.start(deck.player.currentMediaItem?.let { songOf(it).path })
        listen(deck.player)
        refresh(deck.player, reordered = true)
        keepPosition(deck.player)
        goOnWithRadio(deck.player)
    }

    // Spec 018, REQ-5 REQ-6
    @OptIn(UnstableApi::class)
    private fun restore(player: QueuePlayer) {
        scope.launch {
            val restored = lastRead.await() ?: return@launch
            // Spec 004, REQ-10
            app.loudness.read()
            if (player.mediaItemCount > 0) return@launch
            player.setMediaItems(expect(restored), restored.place, restored.positionMs)
            app.lingerAgain()
        }
    }

    // Spec 034, REQ-12 NFR-1
    @OptIn(UnstableApi::class)
    private fun fill(player: QueuePlayer, asked: Long, songs: Int) {
        filling?.cancel()
        filling = scope.launch {
            val heard = withTimeoutOrNull(HEARD_WITHIN_MS) { player.awaitPlaying() } != null
            if (heard && (player.loading || songs >= MEASURED_SONGS)) {
                val took = SystemClock.elapsedRealtime() - asked
                app.loadSpeeds.measured(songs, took)
                Log.i(PLAYBACK_LOG, "Loaded $songs songs in $took ms")
            }
            if (!player.loading) return@launch
            while (player.addPart()) yield()
            Log.i(PLAYBACK_LOG, "Queue of ${player.mediaItemCount} songs complete in ${SystemClock.elapsedRealtime() - asked} ms")
        }
    }

    private suspend fun Player.awaitPlaying() = suspendCancellableCoroutine { continuation ->
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) return
                removeListener(this)
                continuation.resume(Unit)
            }
        }
        addListener(listener)
        continuation.invokeOnCancellation { removeListener(listener) }
    }

    private fun expect(restored: RestoredQueue): List<MediaItem> {
        restoredFrom = restored.library
        val items = restored.songs.map(::mediaItem)
        crossfader?.active?.player?.expect(restored, items)
        return items
    }

    // Spec 018, REQ-3 NFR-2
    private fun keep(player: Player) {
        if (player.mediaItemCount == 0 || paths.size != player.mediaItemCount || crossfader?.active?.player?.loading == true) return
        val library = app.library.value ?: restoredFrom
        val radio = player.radio?.let { library?.savedOrigin(it) }
        // Spec 017, REQ-6
        val album = player.albumPlayed?.let { library?.albumPath(it) }?.let { QueueKind.Album to it }
        val origin = radio ?: album
        val fromPlaylist = player.playlistMetadata.mediaType == MediaMetadata.MEDIA_TYPE_PLAYLIST
        // Spec 034, REQ-8
        val own = queueEnd.ownSongs(player)
        val queue = SavedQueue(
            paths = paths.take(own),
            turns = turns.take(own),
            place = player.currentMediaItemIndex,
            positionMs = if (player.playbackState == Player.STATE_ENDED) 0 else player.currentPosition,
            shuffled = player.shuffleModeEnabled,
            kind = origin?.first ?: if (fromPlaylist) QueueKind.Playlist else QueueKind.Ordinary,
            origin = origin?.second,
            atEnd = app.afterQueue.value,
            name = player.queueName,
            takenOut = editor?.takenOut.orEmpty(),
        )
        app.lastQueue.save(queue, player.isPlaying)
    }

    private fun keepPosition(player: Player) {
        ticking?.cancel()
        if (!player.isPlaying) return
        ticking = scope.launch {
            while (isActive) {
                delay(POSITION_SAVE_MS)
                keep(player)
                listen(player)
            }
        }
    }

    // Spec 010, REQ-1
    @OptIn(UnstableApi::class)
    private fun renderers(feed: SpectrumFeed, album: AlbumInOrder, route: TrackRoute) = object : DefaultRenderersFactory(this) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioOutputPlaybackParams: Boolean,
        ): AudioSink =
            DefaultAudioSink.Builder(context)
                // Spec 045, REQ-1
                .setAudioOutputProvider(route.provider(context))
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                .setAudioProcessors(
                    arrayOf(
                        // Spec 004, REQ-8
                        LoudnessProcessor(app.loudness::isPending, app.loudness::heard),
                        TrackGainProcessor({ album.id }, app.loudness::gains),
                        SpectrumProcessor(feed, app.spectrumWatch),
                    ),
                )
                .build()
    }

    // Spec 010, REQ-5
    @OptIn(UnstableApi::class)
    private fun sources() = DefaultMediaSourceFactory(
        this,
        // Spec 014, REQ-10
        // Spec 020, REQ-1
        endingOpusWhereItSays(
            DefaultExtractorsFactory().setFragmentedMp4ExtractorFlags(FragmentedMp4Extractor.FLAG_READ_MFRA_FOR_SEEK_MAP),
        ),
    ).setLoadErrorHandlingPolicy(
        object : DefaultLoadErrorHandlingPolicy() {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo) = C.TIME_UNSET
        },
    )

    // Spec 007, REQ-11 REQ-12
    // Spec 010, REQ-5 NFR-1 NFR-3
    private fun skipFailed(player: ExoPlayer, queuePlayer: QueuePlayer) = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            if (!isActive(player)) return
            val song = player.currentMediaItem?.let(::songOf) ?: return
            Log.w(PLAYBACK_LOG, "${song.title}: ${error.errorCodeName}, ${error.cause}")
            scope.launch {
                val reachable = app.libraryFolders.isReachable(song.folder)
                if (player.playerError !== error) return@launch
                if (!reachable) {
                    queuePlayer.stayPut()
                    pauseOutOfReach(player, song)
                    return@launch
                }
                app.notices.trySend(Notice.SongFailed)
                // Spec 034, REQ-6
                queueEnd.ready()
                if (player.playerError !== error) return@launch
                // Spec 041, REQ-9
                if (!queuePlayer.skipFailed()) sleep?.musicEnded()
            }
        }
    }

    private fun pauseOutOfReach(player: Player, song: Song) {
        gate?.cardGone()
        player.pause()
        val folder = app.libraryFolders.pathOf(song.folder)
        Log.w(PLAYBACK_LOG, "Paused, folder out of reach: ${song.title}, ${folder.volume}:${folder.path}")
        app.notices.trySend(Notice.FolderUnavailable(folder))
    }

    private fun volumeOf(song: Song) = app.libraryFolders.pathOf(song.folder).volume

    // Spec 007, REQ-11 NFR-6
    // Spec 017, NFR-5
    private fun releaseBeforeEjection(): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val volume = intent.data?.lastPathSegment ?: return
                if (intent.action == Intent.ACTION_MEDIA_MOUNTED) {
                    ejected -= volume
                    return
                }
                ejected += volume
                crossfader?.letGo()
                val player = crossfader?.active?.exo ?: return
                val song = player.currentMediaItem?.let(::songOf) ?: return
                if (volumeOf(song) != volume) return
                player.stop()
                pauseOutOfReach(player, song)
            }
        }
        val filter = IntentFilter(Intent.ACTION_MEDIA_EJECT)
        filter.addAction(Intent.ACTION_MEDIA_MOUNTED)
        filter.addDataScheme("file")
        registerReceiver(receiver, filter)
        return receiver
    }

    private fun keepRadioGoing(exo: ExoPlayer) = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (!events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_PLAYLIST_METADATA_CHANGED)) return
            if (isActive(exo)) crossfader?.let { goOnWithRadio(it.active.player) }
        }
    }

    // Spec 009, REQ-4 REQ-5 NFR-1 NFR-2 NFR-3
    @OptIn(UnstableApi::class)
    private fun goOnWithRadio(player: QueuePlayer) {
        adding?.cancel()
        val origin = player.radio
        if (origin == null) {
            seed?.cancel()
            seed = null
            seeded = null
            return
        }
        val library = app.library.value ?: restoredFrom ?: return
        val kept = seed?.takeIf { seeded == origin } ?: seedFor(origin, library)
        // Spec 041, REQ-5
        if (app.sleep.value == Sleep.QueueEnd) return
        if (!radioIsDue(player.mediaItemCount, player.currentMediaItemIndex)) return
        adding = scope.launch { kept.await()?.let { addGroup(player, library, it) } }
    }

    // Spec 047, REQ-13
    private fun seedFor(origin: RadioOrigin, library: Library): Deferred<RadioSeed?> {
        seed?.cancel()
        seeded = origin
        return scope.async {
            val heard = if (origin is RadioOrigin.OfDecade) app.listens.songs().first().orEmpty() else emptyList()
            library.seedOf(origin, app.unnamedArtists, heard).also { if (it == null) seeded = null }
        }.also { seed = it }
    }

    @OptIn(UnstableApi::class)
    private suspend fun addGroup(player: QueuePlayer, library: Library, seed: RadioSeed) {
        val started = SystemClock.elapsedRealtime()
        val folders = app.libraryFolders.connected().mapTo(HashSet()) { it.uri.toString() }
        val queue = songsOf(player)
        val leftOut = editor?.takenOut.orEmpty()
        val group = withContext(Dispatchers.Default) { library.radioGroup(seed, queue, folders, Random.Default, leftOut) }
        if (player.radio != seed.origin || songsOf(player).map { it.id } != queue.map { it.id }) return
        player.bring(group.songs.map(::mediaItem))
        val took = SystemClock.elapsedRealtime() - started
        Log.i(PLAYBACK_LOG, "Radio ${seed.origin.text}: added ${group.songs.size}, left ${group.left}, $took ms")
    }

    private fun songsOf(player: Player): List<Song> =
        (0 until player.mediaItemCount).map { songOf(player.getMediaItemAt(it)) }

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

    // Spec 030, REQ-5 NFR-2
    @OptIn(UnstableApi::class)
    private fun renameUnnamed() {
        val player = crossfader?.active?.player ?: return
        val songs = songsOf(player)
        if (songs.all { app.named(it) === it }) return
        player.replaceMediaItems(0, songs.size, songs.map(::mediaItem))
    }

    private fun mediaItem(original: Song): MediaItem {
        val song = app.named(original)
        return MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(addressOf(song.folder, song.path))
            .setTag(song)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artists.joinToString(getString(R.string.detail_separator)))
                    .setArtworkUri(song.cover?.let(Uri::fromFile))
                    .build(),
            )
            .build()
    }

    // Spec 040, NFR-1
    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (gate?.waiting == true && isPlaybackOngoing) return
        super.onTaskRemoved(rootIntent)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        listening.start(null)
        gate?.release()
        app.outputWatch = null
        outputs?.release()
        scope.cancel()
        ejection?.let(::unregisterReceiver)
        session?.run {
            keep(player)
            crossfader?.release()
            release()
        }
        session = null
        crossfader = null
        gate = null
        sleep = null
        outputs = null
        editor = null
        app.queueEditor.value = null
        app.crossfading.value = null
        app.spectrum.value = null
        playback?.quitSafely()
        playback = null
        lockScreen?.release()
        lockScreen = null
        publish(app.nowPlaying.value?.copy(playing = false))
        // Spec 050, NFR-1
        app.mute.serviceEnded()
        super.onDestroy()
    }
}
