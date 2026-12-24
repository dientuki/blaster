package com.dientuki.blaster

import android.app.Application
import android.os.SystemClock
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

private const val MINI_PLAYER_LINGER_MS = 60_000L
private const val LINGER_CHECK_MS = 1_000L

class BlasterApplication : Application() {
    val scope = MainScope()
    val lockStyle by lazy { LockStyleSetting(this, scope) }
    val libraryFolders by lazy { LibraryFolders(this, scope) }
    val libraryDao by lazy { openLibraryDatabase(this).dao() }
    val scanner by lazy { LibraryScanner(this, scope, libraryFolders, libraryDao) }
    val afterQueue = MutableStateFlow(AfterQueue.Stop)
    val library: Library by lazy { mockLibrary(resources) }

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
    val songFailures = Channel<Unit>()

    // Spec 002, REQ-32
    val history by lazy { MutableStateFlow(library.pastSongs) }
}
