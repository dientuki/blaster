package com.dientuki.blaster

import android.app.Application
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

sealed interface Notice {
    data object SongFailed : Notice
    data class FolderUnavailable(val folder: FolderPath) : Notice
    data object FavoritesSaveFailed : Notice
    data class SongsAdded(val playlists: List<String>) : Notice
    data object PlaylistSaveFailed : Notice
    data object NothingSimilar : Notice
}

private const val MINI_PLAYER_LINGER_MS = 60_000L
private const val LINGER_CHECK_MS = 1_000L

class BlasterApplication : Application() {
    val scope = MainScope()
    val lockStyle by lazy { LockStyleSetting(this, scope) }
    val gridChoice by lazy { GridChoice(this, scope) }

    override fun onCreate() {
        super.onCreate()
        gridChoice.current
    }
    val libraryFolders by lazy { LibraryFolders(this, scope) }
    private val libraryDatabase by lazy { openLibraryDatabase(this) }
    val libraryDao by lazy { libraryDatabase.dao() }
    val coverFiles by lazy { CoverFiles(File(filesDir, "covers")) }
    val scanner by lazy { LibraryScanner(this, scope, libraryFolders, libraryDao, coverFiles) }
    // Spec 009, REQ-11
    val unnamedArtists by lazy { setOf(getString(R.string.unknown_artist), getString(R.string.various_artists)) }
    val afterQueue = MutableStateFlow(AfterQueue.Stop)
    val library by lazy { LibraryStore(this, scope, libraryDatabase, libraryFolders, coverFiles).library }

    // Spec 002, REQ-16 REQ-17
    val nowPlaying = MutableStateFlow<NowPlaying?>(null)

    // Spec 002, REQ-4
    @OptIn(ExperimentalCoroutinesApi::class)
    val miniPlayerVisible: StateFlow<Boolean> = nowPlaying
        .map { it?.playing }
        .distinctUntilChanged()
        .transformLatest { playing ->
            emit(playing != null)
            if (playing == false) {
                val hideAt = SystemClock.elapsedRealtime() + MINI_PLAYER_LINGER_MS
                while (SystemClock.elapsedRealtime() < hideAt) delay(LINGER_CHECK_MS)
                emit(false)
            }
        }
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

    // Spec 008, NFR-6
    private fun queue(notice: Notice) {
        scope.launch { notices.send(notice) }
    }

    // Spec 002, REQ-32
    val history = MutableStateFlow(emptyList<Song>())
}
