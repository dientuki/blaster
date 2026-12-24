package com.dientuki.blaster

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow

class BlasterApplication : Application() {
    val scope = MainScope()
    val lockStyle by lazy { LockStyleSetting(this, scope) }
    val libraryFolders by lazy { LibraryFolders(this, scope) }
    val libraryDao by lazy { openLibraryDatabase(this).dao() }
    val scanner by lazy { LibraryScanner(this, scope, libraryFolders, libraryDao) }
    val afterQueue = MutableStateFlow(AfterQueue.Stop)
    val library: Library by lazy { mockLibrary(resources) }

    // Spec 002, REQ-16 REQ-17
    val initialNowPlaying: NowPlaying by lazy { NowPlaying(library.openingAlbum.songs, 0, false) }
    val nowPlaying by lazy { MutableStateFlow(initialNowPlaying) }

    // Spec 002, REQ-32
    val history by lazy { MutableStateFlow(library.pastSongs) }
}
