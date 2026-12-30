package com.dientuki.blaster

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SHARE_DIRECTORY = "export"
private const val PLAYLIST_DIRECTORY = "$SHARE_DIRECTORY/playlists"
private const val DAY_MS = 24 * 60 * 60 * 1000L

// Spec 024, REQ-5 REQ-7 NFR-2 NFR-3
suspend fun shareCopy(
    context: Context,
    favorites: List<String>,
    playlists: List<Playlist>,
    library: Library,
    smart: List<SmartPlaylist>,
): Boolean =
    share(context, "application/json") {
        val text = copyText(favorites, playlists, library, OffsetDateTime.now(), smart)
        writeCopy(File(context.cacheDir, SHARE_DIRECTORY), copyName(LocalDate.now()), text)
    }

// Spec 038, REQ-12 REQ-18 NFR-6
suspend fun sharePlaylist(
    context: Context,
    name: String,
    paths: List<String>,
    library: Library,
    unknownArtists: Set<String>,
): Boolean =
    share(context, "audio/x-mpegurl") {
        writeCopy(
            File(context.cacheDir, PLAYLIST_DIRECTORY),
            playlistFileName(name),
            playlistText(paths, library, unknownArtists),
            ::isOld,
        )
    }

fun isOld(file: File): Boolean = System.currentTimeMillis() - file.lastModified() > DAY_MS

private suspend fun share(context: Context, type: String, write: () -> File): Boolean {
    val uri: Uri = try {
        withContext(Dispatchers.IO) {
            FileProvider.getUriForFile(context, "${context.packageName}.export", write())
        }
    } catch (_: IOException) {
        return false
    } catch (_: IllegalArgumentException) {
        return false
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType(type)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    val chooser = Intent.createChooser(send, null)
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
    context.startActivity(chooser)
    return true
}
