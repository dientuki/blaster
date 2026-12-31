// Defends against a playback test that passes or fails by the speed of the computer, or that checks a player the app never uses.
package com.dientuki.blaster

import android.app.Application
import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import android.provider.DocumentsContract
import android.view.KeyEvent
import androidx.datastore.preferences.core.edit
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.analytics.DefaultAnalyticsCollector
import androidx.media3.exoplayer.drm.DrmSessionEventListener
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MediaSourceEventListener
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSessionService
import androidx.media3.test.utils.FakeAudioRenderer
import androidx.media3.test.utils.FakeClock
import androidx.media3.test.utils.FakeMediaPeriod
import androidx.media3.test.utils.FakeMediaSource
import androidx.media3.test.utils.FakeSampleStream
import androidx.media3.test.utils.FakeTimeline
import com.google.common.collect.ImmutableList
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.util.ReflectionHelpers

private const val DOCUMENTS = "com.android.externalstorage.documents"
private const val STEP_MS = 10L
private const val PATIENCE_MS = 10_000L
private const val SAMPLES = 10_000
private const val SAMPLE_US = 100_000L
const val BENCH_PHONE = "primary"
const val BENCH_CARD = "1234-5678"
const val BENCH_VOLUME = 5
private const val SINK_ROLE = 2

class Made(
    val name: String,
    val seconds: Int? = 30,
    val album: String? = null,
    val artist: String? = "Artist $name",
    val genre: String = "Genre",
    val volume: String = BENCH_PHONE,
) {
    val path get() = "$volume:Music/$name.opus"
}

class BenchApplication : BlasterApplication() {
    override fun guardMainThread() = Unit

    override fun scheduleLoudness() = Unit

    var redraws = 0
        private set

    override suspend fun redrawWidget() {
        redraws++
    }
}

class FakeDocuments : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor {
        val cursor = MatrixCursor(projection ?: arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID))
        if (uri.lastPathSegment == "children") {
            listing?.await(PATIENCE_MS, TimeUnit.MILLISECONDS)
            return cursor
        }
        val id = DocumentsContract.getDocumentId(uri)
        if (id.substringBefore(':') !in gone) cursor.addRow(arrayOf(id))
        return cursor
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0

    companion object {
        val gone = mutableSetOf<String>()

        @Volatile
        var listing: CountDownLatch? = null
    }
}

class Output(private val renderer: FakeRenderer) {
    val volume get() = renderer.volume
    val sounding get() = renderer.state == Renderer.STATE_STARTED
}

class FakeRenderer(clock: FakeClock, looper: Looper, listener: androidx.media3.exoplayer.audio.AudioRendererEventListener) :
    FakeAudioRenderer(clock.createHandler(looper, null), listener) {
    @Volatile
    var volume = 1f
        private set

    @Volatile
    var song: String? = null
        private set

    @Volatile
    var breaking: String? = null

    @Volatile
    var asked: AudioDeviceInfo? = null
        private set

    override fun handleMessage(messageType: Int, message: Any?) {
        if (messageType == Renderer.MSG_SET_VOLUME) volume = message as Float
        if (messageType == Renderer.MSG_SET_PREFERRED_AUDIO_DEVICE) asked = message as AudioDeviceInfo?
        super.handleMessage(messageType, message)
    }

    override fun onFormatChanged(format: Format) {
        song = format.id
        super.onFormatChanged(format)
    }

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        if (breaking != null && breaking == song) {
            breaking = null
            throw createRendererException(IOException("broken"), null, androidx.media3.common.PlaybackException.ERROR_CODE_DECODING_FAILED)
        }
        super.render(positionUs, elapsedRealtimeUs)
    }
}

private class Loaded(private val path: String, timeline: FakeTimeline, format: Format) : FakeMediaSource(timeline, format) {
    @Volatile
    private var broken = false

    @Synchronized
    override fun prepareSourceInternal(transferListener: androidx.media3.datasource.TransferListener?) {
        broken = path in Bench.bad
        setAllowPreparation(!broken)
        super.prepareSourceInternal(transferListener)
    }

    override fun maybeThrowSourceInfoRefreshError() {
        if (broken) throw IOException("broken")
    }
}

private class Endless(timeline: FakeTimeline, format: Format) : FakeMediaSource(timeline, format) {
    override fun createMediaPeriod(
        id: MediaSource.MediaPeriodId,
        trackGroups: androidx.media3.exoplayer.source.TrackGroupArray,
        allocator: Allocator,
        events: MediaSourceEventListener.EventDispatcher,
        drm: DrmSessionManager,
        drmEvents: DrmSessionEventListener.EventDispatcher,
        transferListener: androidx.media3.datasource.TransferListener?,
    ) = FakeMediaPeriod(
        trackGroups,
        allocator,
        FakeMediaPeriod.TrackDataFactory { _, _ ->
            ImmutableList.copyOf(
                List(SAMPLES) { FakeSampleStream.FakeSampleStreamItem.oneByteSample(it * SAMPLE_US, C.BUFFER_FLAG_KEY_FRAME) },
            )
        },
        events,
        drm,
        drmEvents,
        false,
    )
}

object Bench {
    val clock get() = current!!
    var current: FakeClock? = null
    val looks = mutableListOf<Looper>()
    val players = mutableListOf<ExoPlayer>()
    val renderers = mutableListOf<FakeRenderer>()
    val routes = mutableListOf<TrackRoute>()
    val lengths = mutableMapOf<String, Int?>()
    val bad = mutableSetOf<String>()
}

private class MadeSources : MediaSource.Factory {
    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val path = songOf(mediaItem).path
        val seconds = Bench.lengths.getValue(path)
        val window = FakeTimeline.TimelineWindowDefinition.Builder()
            .setUid(path)
            .setSeekable(true)
            .setDurationUs(seconds?.let { it * 1_000_000L } ?: C.TIME_UNSET)
            .setWindowPositionInFirstPeriodUs(0)
            .setMediaItem(mediaItem)
            .build()
        val format = Format.Builder().setId(path).setSampleMimeType(MimeTypes.AUDIO_AAC).build()
        val timeline = FakeTimeline(window)
        val source = when {
            seconds == null -> Endless(timeline, format)
            else -> Loaded(path, timeline, format)
        }
        return source.apply { setCanUpdateMediaItems(true) }
    }

    override fun getSupportedTypes() = intArrayOf(C.CONTENT_TYPE_OTHER)

    override fun setDrmSessionManagerProvider(provider: DrmSessionManagerProvider) = this

    override fun setLoadErrorHandlingPolicy(policy: LoadErrorHandlingPolicy) = this
}

class BenchService : PlaybackService() {
    override fun trackRoute() = TrackRoute().also { Bench.routes += it }

    override fun playerBuilder(renderers: RenderersFactory, sources: MediaSource.Factory, looper: Looper): ExoPlayer.Builder {
        Bench.looks += looper
        val fake = RenderersFactory { events, _, audio, _, _ ->
            arrayOf<Renderer>(FakeRenderer(Bench.clock, events.looper, audio).also { Bench.renderers += it })
        }
        val collector = object : DefaultAnalyticsCollector(Bench.clock) {
            override fun setPlayer(player: Player, looper: Looper) {
                Bench.players += player as ExoPlayer
                super.setPlayer(player, looper)
            }
        }
        return ExoPlayer.Builder(this, fake, MadeSources())
            .setPlaybackLooper(looper)
            .setClock(Bench.clock)
            .setAnalyticsCollector(collector)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = BenchApplication::class)
abstract class PlaybackBench {
    protected val app get() = RuntimeEnvironment.getApplication() as BenchApplication
    protected val notices = mutableListOf<Notice>()
    private var service: ServiceController<BenchService>? = null
    private var held: MediaController? = null
    protected val controller get() = held!!

    protected val first get() = Bench.players[0]
    protected val second get() = Bench.players[1]
    protected val outputs get() = Bench.renderers.map(::Output)

    @Before
    fun prepare() {
        Bench.current = FakeClock(SystemClock.uptimeMillis())
        Bench.looks.clear()
        Bench.players.clear()
        Bench.renderers.clear()
        Bench.routes.clear()
        Bench.lengths.clear()
        Bench.bad.clear()
        FakeDocuments.gone.clear()
        FakeDocuments.listing = null
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, BENCH_VOLUME, 0)
        Robolectric.setupContentProvider(FakeDocuments::class.java, DOCUMENTS)
        app.scope.launch { for (notice in app.notices) notices += notice }
    }

    @After
    fun finish() {
        stopService()
        runBlocking { app.settings.edit { it.clear() } }
    }

    protected fun stopService() {
        held?.release()
        held = null
        idle()
        service?.destroy()
        service = null
        Bench.looks.clear()
        idle()
        Bench.players.clear()
        Bench.renderers.clear()
        Bench.routes.clear()
    }

    protected fun treeOf(volume: String): String =
        DocumentsContract.buildTreeDocumentUri(DOCUMENTS, "$volume:Music").toString()

    protected fun library(vararg songs: Made) {
        songs.forEach { Bench.lengths[it.path] = it.seconds }
        runBlocking {
            songs.map { it.volume }.distinct().forEach { app.libraryFolders.add(Uri.parse(treeOf(it))) }
            val names = KnownNames(mutableMapOf(), mutableMapOf(), mutableMapOf())
            songs.forEachIndexed { index, made ->
                val row = SongRow(
                    title = made.name,
                    artists = listOfNotNull(made.artist),
                    genres = listOf(made.genre),
                    album = made.album?.let { AlbumKey(it, listOfNotNull(made.artist)) },
                    track = index + 1,
                    disc = 1,
                    year = 2000,
                    compilation = false,
                    durationMs = made.seconds?.let { it * 1_000L },
                    trackGainDb = null,
                    albumGainDb = null,
                    coverHash = null,
                )
                app.libraryDao.save(ScanFile(treeOf(made.volume), made.path, 1, 1), row, names, true, 1)
            }
        }
    }

    protected fun start(vararg songs: Made) {
        if (songs.isNotEmpty()) library(*songs)
        val started = Robolectric.buildService(BenchService::class.java).create()
        service = started
        await("the library") { app.library.value != null }
        val binder = started.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE))!!
        shadowOf(app as Application).setComponentNameAndServiceForBindService(
            ComponentName(app, PlaybackService::class.java),
            binder,
        )
        val future = buildController(app)
        await("the controller") { future.isDone }
        held = future.get()
    }

    protected fun startService(): BenchService {
        val started = Robolectric.buildService(BenchService::class.java).create()
        service = started
        return started.get()
    }

    protected fun BenchService.press(code: Int, action: Int = KeyEvent.ACTION_DOWN, startId: Int = 1) {
        val intent = Intent(Intent.ACTION_MEDIA_BUTTON).setClass(app, PlaybackService::class.java)
            .putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, code))
        onStartCommand(intent, 0, startId)
        idle()
    }

    protected val running get() = service!!.get()

    protected fun save(queue: SavedQueue) {
        val saved = app.lastQueue.save(queue, false)!!
        await("the queue to be saved") { saved.isCompleted }
    }

    protected fun savedQueue(): SavedQueue? = read { database ->
        val state = database.queue().state() ?: return@read null
        val songs = database.queue().songs()
        SavedQueue(songs.map { it.path }, songs.map { it.turn }, state.place, state.positionMs, state.shuffled, state.kind, state.origin, state.atEnd, queueNameOf(state.name), database.queue().takenOut().toSet())
    }

    protected fun <T> read(query: suspend (PlaylistDatabase) -> T): T {
        val database = openPlaylistDatabase(app)
        return try {
            runBlocking { query(database) }
        } finally {
            database.close()
        }
    }

    protected fun song(made: Made): Song = app.library.value!!.songAt(made.path)!!

    protected fun play(vararg songs: Made, from: Made = songs.first(), shuffled: Boolean = false, kind: QueueKind = QueueKind.Ordinary, name: QueueName? = null) {
        controller.playQueue(songs.map(::song), song(from), shuffled, kind, name)
        await("${from.name} to be the current song") { current() == from.name }
    }

    protected fun current(): String? = app.nowPlaying.value?.song?.title

    protected fun queued(): List<String> = app.nowPlaying.value!!.queue.map { it.title }

    protected fun soundingSongs(): List<String> =
        Bench.players.filter { it.isPlaying }.map { it.currentMediaItem!!.let(::songOf).title }

    protected fun soundsAlone(title: String): Boolean =
        app.crossfading.value == null && soundingSongs() == listOf(title)

    protected fun setCrossfade(seconds: Int, offForAlbums: Boolean = true) {
        app.crossfade.turn(true)
        app.crossfade.last(seconds)
        app.crossfade.leaveAlbumsOut(offForAlbums)
        await("the crossfade choice") {
            app.crossfade.current.value == CrossfadeChoices(true, seconds, offForAlbums)
        }
    }

    private var devices = 0

    private val audio get() = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    protected fun volumeWithoutNotice(level: Int) = audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)

    protected fun setVolume(level: Int) {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
        announce("android.media.VOLUME_CHANGED_ACTION")
    }

    protected fun mute(on: Boolean) {
        val direction = if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        announce("android.media.STREAM_MUTE_CHANGED_ACTION")
    }

    protected fun connect(type: Int = AudioDeviceInfo.TYPE_WIRED_HEADPHONES, name: String = "", address: String = ""): AudioDeviceInfo {
        val device = AudioDeviceInfoBuilder.newBuilder().setType(type).build()
        val port = ReflectionHelpers.getField<Any>(device, "mPort")
        ReflectionHelpers.setField(port, "mRole", SINK_ROLE)
        ReflectionHelpers.setField(port, "mName", name)
        ReflectionHelpers.setField(port, "mAddress", address)
        ReflectionHelpers.setField(ReflectionHelpers.getField<Any>(port, "mHandle"), "mId", ++devices)
        shadowOf(audio).addOutputDevice(device, true)
        idle()
        return device
    }

    protected fun disconnect(device: AudioDeviceInfo) {
        announce(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        shadowOf(audio).removeOutputDevice(device, true)
        idle()
    }

    protected fun otherAppPlays(playing: Boolean) {
        val attributes = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .build()
        shadowOf(audio).setActivePlaybackConfigurationsFor(if (playing) listOf(attributes) else emptyList())
    }

    protected fun call(ringing: Boolean) {
        audio.mode = if (ringing) AudioManager.MODE_IN_CALL else AudioManager.MODE_NORMAL
    }

    private fun announce(action: String) {
        app.sendBroadcast(Intent(action))
        idle()
    }

    protected fun setFades(out: Boolean, into: Boolean, onOutput: Boolean) {
        app.fades.turnFadeOut(out)
        app.fades.turnFadeIn(into)
        app.fades.turnOnOutput(onOutput)
        await("the fade choices") { app.fades.current.value == FadeChoices(out, into, onOutput) }
    }

    protected fun loseFocus(change: Int) {
        val manager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val request = shadowOf(manager).lastAudioFocusRequest
        request.listener.onAudioFocusChange(change)
        advance(100)
    }

    protected fun idle() {
        repeat(3) {
            Bench.looks.filter { it.thread.isAlive }.distinct().forEach { shadowOf(it).idle() }
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    protected fun advance(ms: Long) {
        repeat((ms / STEP_MS).toInt()) {
            Bench.clock.advanceTime(STEP_MS)
            idle()
        }
    }

    protected fun advanceUntil(what: String, limitMs: Long = 120_000, condition: () -> Boolean) {
        var spent = 0L
        while (!condition()) {
            check(spent < limitMs) { "Never happened: $what" }
            advance(100)
            spent += 100
        }
    }

    protected fun await(what: String, condition: () -> Boolean) {
        val end = System.nanoTime() + PATIENCE_MS * 1_000_000
        while (true) {
            idle()
            if (condition()) return
            check(System.nanoTime() < end) { "Still waiting for $what" }
            Thread.sleep(5)
        }
    }
}
