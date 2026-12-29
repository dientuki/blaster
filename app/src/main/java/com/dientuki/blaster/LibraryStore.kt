package com.dientuki.blaster

import android.content.Context
import android.os.LocaleList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withContext

private const val REBUILD_PAUSE_MS = 2_000L

private val tables = arrayOf("track", "album", "artist", "genre", "track_artist", "track_genre", "album_artist")

// Spec 007, REQ-6 NFR-2 NFR-4
class LibraryStore(
    private val context: Context,
    scope: CoroutineScope,
    private val database: LibraryDatabase,
    private val folders: LibraryFolders,
    private val covers: CoverFiles,
    private val looks: CoverLooks,
    languages: StateFlow<LocaleList>,
    private val unknownArtists: Set<String>,
) {
    val library: StateFlow<Library?> =
        combine(database.invalidationTracker.createFlow(*tables), folders.folders, languages) { _, listed, _ -> listed }
            .conflate()
            .transform { listed ->
                val songs = database.dao().scannedSongs()
                emit(build(listed, songs, looks.of(songs.mapNotNullTo(mutableSetOf()) { it.row.coverHash })))
                delay(REBUILD_PAUSE_MS)
            }
            .flowOn(Dispatchers.Default)
            .stateIn(scope, SharingStarted.WhileSubscribed(), null)

    // Spec 018, REQ-7
    suspend fun read(): QueueSources = withContext(Dispatchers.Default) {
        val listed = folders.folders.first()
        val outOfReach = listed.filter { it.state != FolderState.Connected }.map { it.uri.toString() }
        QueueSources(build(listed, database.dao().scannedSongs()), outOfReach.toSet())
    }

    private fun build(listed: List<Folder>, songs: List<ScannedSong>, alike: Map<String, String> = emptyMap()): Library =
        buildLibrary(
            songs = songs,
            folders = listed.associate { it.uri.toString() to (it.state == FolderState.Connected) },
            names = UnknownNames(
                artist = context.getString(R.string.unknown_artist),
                album = context.getString(R.string.unknown_album),
                variousArtists = context.getString(R.string.various_artists),
                unknownArtists = unknownArtists,
            ),
            coverFile = covers::file,
            looks = alike,
        )
}
