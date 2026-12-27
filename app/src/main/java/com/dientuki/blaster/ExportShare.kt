package com.dientuki.blaster

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Spec 024, REQ-5 REQ-7 NFR-2 NFR-3
suspend fun shareCopy(context: Context, favorites: List<String>, playlists: List<Playlist>, library: Library): Boolean {
    val uri = try {
        withContext(Dispatchers.IO) {
            val text = copyText(favorites, playlists, library, OffsetDateTime.now())
            val copy = writeCopy(File(context.cacheDir, "export"), copyName(LocalDate.now()), text)
            FileProvider.getUriForFile(context, "${context.packageName}.export", copy)
        }
    } catch (_: IOException) {
        return false
    } catch (_: IllegalArgumentException) {
        return false
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    context.startActivity(Intent.createChooser(send, null))
    return true
}
