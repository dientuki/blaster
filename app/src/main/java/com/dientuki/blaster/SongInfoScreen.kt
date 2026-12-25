package com.dientuki.blaster

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dientuki.blaster.tags.SongFormat
import com.dientuki.blaster.tags.TagField
import com.dientuki.blaster.tags.formatOfPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

// Spec 002, REQ-52
@Composable
fun SongInfoScreen(song: Song, onBack: () -> Unit) {
    val context = LocalContext.current
    val info by produceState(FileInfo(), song.folder, song.path) {
        value = withContext(Dispatchers.IO) { fileInfoOf(context, song) }
    }
    var unfolded by rememberSaveable(song.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TitleBar("", onBack)
        SongHeader(song)
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            info.audio?.let { item(key = "audio", contentType = "audio") { AudioRow(it) } }
            items(info.rows.shown) { TagRow(it) }
            if (unfolded) {
                items(info.rows.folded) { TagRow(it) }
            } else if (info.rows.folded.isNotEmpty()) {
                item(key = "more", contentType = "more") { MoreButton { unfolded = true } }
            }
        }
    }
}

@Composable
private fun AudioRow(audio: Audio) {
    val format = TagField(stringResource(R.string.info_format), listOf(formatName(audio.format)))
    val bitrate = audio.kbps?.let {
        TagField(stringResource(R.string.info_bitrate), listOf(stringResource(R.string.info_kbps, it)))
    }
    TagRow(listOf(format, bitrate))
}

// Spec 002, REQ-52
@Composable
fun formatName(format: SongFormat): String = stringResource(
    when (format) {
        SongFormat.FLAC -> R.string.info_format_flac
        SongFormat.M4A -> R.string.info_format_m4a
        SongFormat.MP3 -> R.string.info_format_mp3
        SongFormat.OPUS -> R.string.info_format_opus
    },
)

@Composable
fun TagRow(row: List<TagField?>) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        row.forEach { field ->
            if (field == null) Spacer(Modifier.weight(1f)) else Field(field, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MoreButton(onClick: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.info_more), style = MaterialTheme.typography.titleSmall)
        Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
    }
}

private data class FileInfo(val rows: InfoRows = InfoRows(), val audio: Audio? = null)

private data class Audio(val format: SongFormat, val kbps: Int?)

private fun fileInfoOf(context: Context, song: Song): FileInfo {
    val address = addressOf(song.folder, song.path)
    return try {
        val size = context.contentResolver.openFileDescriptor(address, "r")?.use { it.statSize }
        val format = formatOfPath(song.path)
        val comments = context.contentResolver.openInputStream(address)?.use { format.readComments(it.buffered()) }
        if (size == null || comments == null) return FileInfo()
        FileInfo(
            rows = infoRows(comments.fields, song.artists),
            audio = Audio(format, averageKbps(size - comments.headerBytes, song.seconds)),
        )
    } catch (_: IOException) {
        FileInfo()
    } catch (_: SecurityException) {
        FileInfo()
    } catch (_: IllegalArgumentException) {
        FileInfo()
    }
}

@Composable
private fun SongHeader(song: Song) {
    val album = LocalLibrary.current.album(song.albumId)
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Cover(song.cover, Modifier.size(132.dp), radius = 10.dp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(song.title, style = MaterialTheme.typography.headlineSmall)
            Text(joinedArtists(song), style = MaterialTheme.typography.bodyMedium)
            if (album != null) Detail(album.title)
            val details = listOfNotNull(
                album?.year?.toString(),
                song.genres.joinToString(stringResource(R.string.genre_separator)).ifEmpty { null },
            ).joinToString(stringResource(R.string.detail_separator))
            if (details.isNotEmpty()) Detail(details)
        }
    }
}

@Composable
fun Detail(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Field(field: TagField, modifier: Modifier) {
    Column(modifier) {
        Text(
            text = field.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        field.values.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}
