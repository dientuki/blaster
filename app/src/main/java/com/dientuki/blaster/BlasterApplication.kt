package com.dientuki.blaster

import android.app.Application
import android.content.res.Configuration
import android.os.SystemClock
import android.util.Log
import androidx.glance.appwidget.updateAll
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface Notice {
    data object SongFailed : Notice
    data object NoSound : Notice
    data class FolderUnavailable(val folder: FolderPath) : Notice
    data object FavoritesSaveFailed : Notice
    data class SongsAdded(val playlists: List<String>) : Notice
    data object PlaylistSaveFailed : Notice
    data object NothingSimilar : Notice
    data object ExportFailed : Notice
    data class CopyImported(val notFound: Int) : Notice
    data class ImportFailed(val text: Int) : Notice
    data object PlaylistExportFailed : Notice
    data class PlaylistImported(val name: String, val notFound: Int) : Notice
    data object RulesSaveFailed : Notice
    data object HeardFailed : Notice
    data class QueueSaved(val name: String) : Notice
    data object OutputFailed : Notice
}

private const val MINI_PLAYER_LINGER_MS = 60_000L
private const val LINGER_CHECK_MS = 1_000L
private const val BLUETOOTH_AGREES_WITHIN_MS = 5_000L
private const val BLUETOOTH_CHECK_MS = 100L

open class BlasterApplication : Application() {
    val scope = MainScope()
    val lockStyle by lazy { LockStyleSetting(this, scope) }
    val crossfade by lazy { CrossfadeSetting(this, scope) }
    val fades by lazy { FadesSetting(this, scope) }
    val gridChoice by lazy { GridChoice(this, scope) }
    val sortChoice by lazy { SortChoice(this, scope) }
    val homeChoice by lazy { ShownChoice(this, scope, "home_sections", ShownOrder(HomeSection.entries)) }
    // Spec 050, REQ-6 NFR-1
    val mute by lazy { NotificationMute(this, scope, nowPlaying.map { it?.playing == true }.distinctUntilChanged()) }

    // Spec 049, REQ-10
    val libraryChoice by lazy { ShownChoice(this, scope, "library_tabs", ShownOrder(Tab.entries, least = 1)) }

    override fun onCreate() {
        super.onCreate()
        guardMainThread()
        gridChoice.current
        sortChoice.current
        homeChoice.current
        libraryChoice.current
        crossfade.current
        fades.current
        followLanguage()
        followEffects()
        followOutputs()
        mute
        savedCovers
        loudness
        showLastQueue()
        scheduleLoudness()
    }

    // Spec 004, REQ-2 NFR-1
    protected open fun scheduleLoudness() = scheduleLoudnessWork(this)

    // Spec 026, NFR-4
    protected open fun guardMainThread() = ignoreUnnamedSenders()

    // Spec 030, REQ-5
    val languages by lazy { MutableStateFlow(resources.configuration.locales) }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        languages.value = newConfig.locales
    }

    private fun followLanguage() {
        val changes = languages.drop(1)
        nameChannels(this)
        scope.launch {
            changes.collect {
                nameChannels(this@BlasterApplication)
                nowPlaying.value = nowPlaying.value?.let { it.copy(queue = it.queue.map(::named)) }
                PlayerWidget().updateAll(this@BlasterApplication)
            }
        }
    }

    val eyeCandy by lazy { EyeCandySetting(this, scope) }

    // Spec 032, REQ-1
    private val batterySaver by lazy { batterySaverOf(this, scope) }

    // Spec 037, REQ-7 REQ-9
    val effects: StateFlow<Effects> by lazy {
        combine(eyeCandy.current, batterySaver, ::effectsOf)
            .stateIn(scope, SharingStarted.Eagerly, effectsOf(eyeCandy.current.value, batterySaver.value))
    }

    // Spec 032, REQ-3
    private fun followEffects() {
        val changes = effects.map { it.others }.distinctUntilChanged().drop(1)
        scope.launch { changes.collect { PlayerWidget().updateAll(this@BlasterApplication) } }
    }

    // Spec 030, REQ-3 NFR-2
    val unknownArtists by lazy { inEveryLanguage(R.string.unknown_artist) }

    fun named(song: Song): Song = song.named(unknownArtists, getString(R.string.unknown_artist))

    open suspend fun redrawWidget() {
        PlayerWidget().updateAll(this)
    }

    // Spec 045, REQ-11
    fun widgetIcon(state: OutputState, playing: Boolean): Int? =
        widgetOutput(state, connectedOutputs.allowed, playing)?.let { outputIcon(it.kind, state.lookOf(it)) }

    private fun followOutputs() {
        output.value = connectedOutputs.state()
        val playing = nowPlaying.map { it?.playing == true }.distinctUntilChanged()
        val changes = combine(output, playing, ::widgetIcon).distinctUntilChanged().drop(1)
        scope.launch { changes.collect { redrawWidget() } }
    }

    // Spec 045, REQ-11 NFR-4
    suspend fun bluetoothChanged(there: Boolean) {
        val started = SystemClock.elapsedRealtime()
        fun listed() = connectedOutputs.state().outputs.any { it.kind == OutputKind.Bluetooth }
        val agreed = withTimeoutOrNull(BLUETOOTH_AGREES_WITHIN_MS) {
            while (listed() != there) delay(BLUETOOTH_CHECK_MS)
        } != null
        lastQueue.restored().await()
        readOutputsAgain()
        redrawWidget()
        val after = SystemClock.elapsedRealtime() - started
        Log.i(PLAYBACK_LOG, "Output: told of Bluetooth, ${if (agreed) "listed" else "not listed"} after $after ms")
    }

    // Spec 018, REQ-5
    // Spec 011, REQ-1
    private fun showLastQueue() {
        scope.launch {
            val queue = lastQueue.restored().await()
            if (queue != null && nowPlaying.value == null) nowPlaying.value = queue.nowPlaying().let { it.copy(queue = it.queue.map(::named)) }
            PlayerWidget().updateAll(this@BlasterApplication)
        }
    }
    val libraryFolders by lazy { LibraryFolders(this, scope) }
    private val libraryDatabase by lazy { openLibraryDatabase(this) }
    val libraryDao by lazy { libraryDatabase.dao() }
    val folderFiles by lazy { FolderFiles(this) }
    // Spec 004, REQ-5 REQ-8 REQ-10
    val loudness by lazy {
        LoudnessStore(
            dao = libraryDatabase.loudness(),
            scope = scope,
            folders = libraryFolders::saved,
            isCut = { file, heard -> isCut(folderFiles, file, heard) },
            log = { Log.i(PLAYBACK_LOG, it) },
        )
    }
    val coverFiles by lazy { CoverFiles(File(filesDir, "covers")) }
    // Spec 036, NFR-5
    val savedCovers by lazy { SavedCovers(this, scope, File(cacheDir, "playlist-covers")) }
    private val coverLooks by lazy { CoverLooks(File(filesDir, "cover-looks"), coverFiles) }
    val scanner by lazy {
        LibraryScanner(this, scope, libraryFolders, libraryDao, coverFiles, coverLooks) { followedListens.follow() }
    }
    // Spec 009, REQ-11
    val unnamedArtists by lazy { unknownArtists + inEveryLanguage(R.string.various_artists) }
    val afterQueue = MutableStateFlow(AfterQueue.Stop)
    // Spec 041, NFR-4
    val sleep = MutableStateFlow<Sleep?>(null)
    private val libraryStore by lazy { LibraryStore(this, scope, libraryDatabase, libraryFolders, coverFiles, coverLooks, languages, unknownArtists) }
    val library by lazy { libraryStore.library }

    // Spec 002, REQ-63
    val spectrum = MutableStateFlow<(() -> FloatArray?)?>(null)

    // Spec 025, REQ-3
    val crossfading = MutableStateFlow<Crossfading?>(null)
    // Spec 045, REQ-1 REQ-6
    val output = MutableStateFlow(OutputState())
    val outputChoice = MutableStateFlow<SoundOutput?>(null)
    val connectedOutputs by lazy { ConnectedOutputs(this) }
    var outputWatch: OutputWatch? = null

    // Spec 045, REQ-10
    fun readOutputsAgain() {
        outputWatch?.refresh() ?: run { output.value = connectedOutputs.state() }
    }
    // Spec 044, REQ-1
    val queueEditor = MutableStateFlow<QueueEditor?>(null)

    // Spec 028, NFR-3
    val spectrumWatch by lazy {
        SpectrumWatch(effects.map { it.visualizer }) { watched ->
            Log.i(PLAYBACK_LOG, if (watched) "Spectrum: analysing" else "Spectrum: not analysing")
        }
    }

    // Spec 002, REQ-16 REQ-17
    val nowPlaying = MutableStateFlow<NowPlaying?>(null)

    private val restores = MutableStateFlow(0)

    fun lingerAgain() {
        restores.value++
    }

    private val dismissed = MutableStateFlow(false)

    // Spec 029, REQ-6
    fun dismissMiniPlayer(): Boolean {
        val paused = nowPlaying.value?.playing == false
        if (paused) dismissed.value = true
        return paused
    }

    // Spec 002, REQ-4
    @OptIn(ExperimentalCoroutinesApi::class)
    val miniPlayerVisible: StateFlow<Boolean> =
        combine(nowPlaying.map { it?.playing }.distinctUntilChanged(), restores) { playing, _ -> playing }
        .transformLatest { playing ->
            dismissed.value = false
            emit(playing != null)
            if (playing == false) {
                val hideAt = SystemClock.elapsedRealtime() + MINI_PLAYER_LINGER_MS
                while (SystemClock.elapsedRealtime() < hideAt) delay(LINGER_CHECK_MS)
                emit(false)
            }
        }
        .combine(dismissed) { lingering, away -> lingering && !away }
        .stateIn(scope, SharingStarted.Eagerly, false)

    // Spec 002, REQ-41
    val notices = Channel<Notice>()

    // Spec 015, NFR-4 NFR-5
    private val playlistDatabase by lazy { openPlaylistDatabase(this) }
    val favorites by lazy {
        Favorites(playlistDatabase.favorites(), scope) { queue(Notice.FavoritesSaveFailed) }
    }
    val playlists by lazy {
        Playlists(
            dao = playlistDatabase.playlists(),
            scope = scope,
            onAdded = { queue(Notice.SongsAdded(it)) },
            onSaveFailed = { queue(Notice.PlaylistSaveFailed) },
        )
    }

    // Spec 042, REQ-1 REQ-8 NFR-4
    val smartPlaylists by lazy {
        SmartPlaylists(
            database = playlistDatabase,
            scope = scope,
            library = library,
            favorites = favorites.paths,
            listened = listens::songs,
            favoritesName = { getString(R.string.playlist_favorites) },
            unknownArtists = unknownArtists,
            onSaveFailed = { queue(if (it) Notice.RulesSaveFailed else Notice.PlaylistSaveFailed) },
            onHeardFailed = { queue(Notice.HeardFailed) },
            log = { Log.i(PLAYBACK_LOG, it) },
        )
    }

    // Spec 042, REQ-22 NFR-8
    val playlistUses by lazy {
        PlaylistUses(playlistDatabase.uses(), scope) { Log.w(PLAYBACK_LOG, "Playlist uses: not read or not saved") }
    }

    // Spec 035, REQ-12 REQ-13 REQ-14 REQ-15 NFR-6
    val copyImport by lazy {
        CopyImport(
            database = playlistDatabase,
            scope = scope,
            library = { libraryStore.read() },
            unknownArtists = unknownArtists,
            favoritesName = { getString(R.string.playlist_favorites) },
            onDone = { queue(Notice.CopyImported(it)) },
            onRefused = { read ->
                val text = when (read) {
                    CopyRead.NotACopy -> R.string.import_not_a_copy
                    CopyRead.Newer -> R.string.import_newer
                    else -> R.string.import_failed
                }
                queue(Notice.ImportFailed(text))
            },
            log = { Log.i(PLAYBACK_LOG, it) },
        )
    }

    // Spec 038, REQ-4 REQ-16 REQ-17 REQ-18
    val playlistImport by lazy {
        PlaylistImport(
            resolver = contentResolver,
            ownAuthority = "$packageName.export",
            database = playlistDatabase,
            scope = scope,
            library = { libraryStore.read() },
            firstVolume = { libraryFolders.folders.first().firstOrNull()?.path?.volume },
            unknownArtists = unknownArtists,
            favoritesName = { getString(R.string.playlist_favorites) },
            unnamedName = { getString(R.string.playlist_import_unnamed) },
            onDone = { name, notFound -> queue(Notice.PlaylistImported(name, notFound)) },
            onRefused = { queue(Notice.ImportFailed(it)) },
            log = { Log.i(PLAYBACK_LOG, it) },
        )
    }

    // Spec 038, REQ-18
    fun exportFailed() = queue(Notice.PlaylistExportFailed)

    fun queueSaved(name: String) = queue(Notice.QueueSaved(name))

    // Spec 018, REQ-3 NFR-6
    // Spec 034, REQ-12
    val loadSpeeds by lazy { LoadSpeeds(playlistDatabase.loadSpeed(), scope) }

    val lastQueue by lazy {
        LastQueue(
            dao = playlistDatabase.queue(),
            scope = scope,
            sources = { libraryStore.read() },
            settle = { scanner.status.first { it is ScanStatus.Idle || it is ScanStatus.Failed } },
            onRead = { songs, left, ms -> Log.i(PLAYBACK_LOG, "Last queue: $songs songs, $left left out, $ms ms") },
            onFailed = { Log.w(PLAYBACK_LOG, "Last queue: not read or not saved") },
        )
    }

    // Spec 046, REQ-4
    val undo by lazy { Undo(scope) { queueEditor.value?.changed() } }
    val changes by lazy { UndoableChanges(favorites, playlists, undo, scope) }

    // Spec 046, REQ-9 NFR-5
    val selection = MutableStateFlow<Selection?>(null)

    // Spec 008, NFR-6
    private fun queue(notice: Notice) {
        scope.launch { notices.send(notice) }
    }

    // Spec 016, REQ-9 NFR-6
    val listens by lazy {
        Listens(playlistDatabase.listens(), scope) { Log.w(PLAYBACK_LOG, "Listens: not read or not saved") }
    }

    // Spec 043, REQ-9 NFR-3 NFR-4
    private val followedListens by lazy {
        FollowedListens(
            dao = playlistDatabase.listens(),
            scope = scope,
            sources = { libraryStore.read() },
            unknownArtists = unknownArtists,
            log = { Log.i(PLAYBACK_LOG, it) },
            onFailed = { Log.w(PLAYBACK_LOG, "Followed listens: not read or not saved") },
        )
    }

    // Spec 016, REQ-7
    val dailyArtist by lazy { DailyArtistSetting(this) }

    // Spec 002, REQ-32
    // Spec 019, REQ-4 NFR-4
    val history by lazy {
        History(playlistDatabase.history(), scope) { Log.w(PLAYBACK_LOG, "History: not read or not saved") }
    }
}
