package com.dientuki.blaster

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dientuki.blaster.tags.TagField
import com.dientuki.blaster.tags.formatOfPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

// Spec 002, REQ-54
@Composable
fun AlbumInfoScreen(album: Album, onBack: () -> Unit) {
    val context = LocalContext.current
    val files by produceState<AlbumFiles?>(null, album.id, album.songs) {
        value = withContext(Dispatchers.IO) {
            albumFiles(album.songs.map { songFileOf(context, it) }, album.songs.map { it.seconds })
        }
    }
    val seconds = album.songs.map { it.seconds }
    val separator = stringResource(R.string.genre_separator)
    val format = files?.let { read ->
        field(R.string.info_format, read.formats.map { formatName(it) }.joinToString(separator))
    }
    val bitrate = files?.kbps?.let { field(R.string.info_bitrate, stringResource(R.string.info_kbps, it)) }
    val duration = seconds.takeIf { all -> all.all { it != null } }
        ?.let { field(R.string.info_duration, formatTime(it.filterNotNull().sum().toLong())) }
    val size = files?.let { field(R.string.info_size, Formatter.formatShortFileSize(context, it.bytes)) }
    val rows = listOf(
        listOf(format, bitrate),
        listOf(
            field(R.string.info_songs, album.songs.size.toString()),
            field(R.string.info_discs, album.songs.distinctBy { it.disc }.size.toString()),
        ),
        listOf(duration, size),
    ).filter { row -> row.any { it != null } }

    Column(Modifier.fillMaxSize()) {
        TitleBar("", onBack)
        Header(album)
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            items(rows) { TagRow(it) }
        }
    }
}

@Composable
private fun field(name: Int, value: String) = TagField(stringResource(name), listOf(value))

private fun songFileOf(context: Context, song: Song): SongFile? =
    try {
        val address = addressOf(song.folder, song.path)
        val size = context.contentResolver.openFileDescriptor(address, "r")?.use { it.statSize }
        val format = formatOfPath(song.path)
        val comments = context.contentResolver.openInputStream(address)?.use { format.readComments(it.buffered()) }
        if (size == null || comments == null) null else SongFile(size, comments.headerBytes, format)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

@Composable
private fun Header(album: Album) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Cover(album.cover, Modifier.size(132.dp), radius = 10.dp, greyed = !album.available)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(album.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = album.artists.joinToString(stringResource(R.string.detail_separator)),
                style = MaterialTheme.typography.bodyMedium,
            )
            val details = listOfNotNull(
                album.year?.toString(),
                album.genres.joinToString(stringResource(R.string.genre_separator)).ifEmpty { null },
            ).joinToString(stringResource(R.string.detail_separator))
            if (details.isNotEmpty()) Detail(details)
        }
    }
}
