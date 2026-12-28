package com.dientuki.blaster

import android.util.JsonReader
import android.util.JsonToken
import androidx.room.withTransaction
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_COPY_BYTES = 16 * 1024 * 1024
private const val BUFFER_BYTES = 64 * 1024
private const val FORMAT = 1L
private const val NANOS_PER_MS = 1_000_000

sealed interface CopyRead {
    data class Copy(val copy: BlasterCopy) : CopyRead
    data object NotACopy : CopyRead
    data object Newer : CopyRead
    data object Failed : CopyRead
}

// Spec 035, REQ-13 REQ-14 REQ-15 NFR-8
fun readCopy(open: () -> InputStream?, limit: Int = MAX_COPY_BYTES): CopyRead {
    val bytes = try {
        (open() ?: return CopyRead.Failed).use { it.readUpTo(limit) } ?: return CopyRead.NotACopy
    } catch (_: Exception) {
        return CopyRead.Failed
    }
    return try {
        if (isNewer(bytes)) CopyRead.Newer else parsed(bytes)?.let(CopyRead::Copy) ?: CopyRead.NotACopy
    } catch (_: IOException) {
        CopyRead.NotACopy
    } catch (_: IllegalStateException) {
        CopyRead.NotACopy
    } catch (_: NumberFormatException) {
        CopyRead.NotACopy
    }
}

private fun InputStream.readUpTo(limit: Int): ByteArray? {
    val read = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_BYTES)
    while (true) {
        val count = read(buffer)
        if (count < 0) return read.toByteArray()
        read.write(buffer, 0, count)
        if (read.size() > limit) return null
    }
}

private fun reader(bytes: ByteArray) = JsonReader(bytes.inputStream().reader(Charsets.UTF_8))

// Spec 035, REQ-14
private fun isNewer(bytes: ByteArray): Boolean = reader(bytes).use { json ->
    var app: String? = null
    var format: Long? = null
    json.beginObject()
    while (json.hasNext()) {
        when (json.nextName()) {
            "app" -> app = json.text()
            "format" -> format = json.number()
            else -> json.skipValue()
        }
        if (app == "Blaster" && (format ?: FORMAT) > FORMAT) return@use true
    }
    false
}

private fun parsed(bytes: ByteArray): BlasterCopy? = reader(bytes).use { json ->
    var app: String? = null
    var format: Long? = null
    var favorites: List<CopySong>? = null
    var playlists: List<CopyPlaylist>? = null
    json.fields { name ->
        when (name) {
            "app" -> app = json.text()
            "format" -> format = json.number()
            "favorites" -> favorites = json.list { json.song() }
            "playlists" -> playlists = json.list { json.playlist() }
            else -> json.skipValue()
        }
    }
    if (json.peek() != JsonToken.END_DOCUMENT || app != "Blaster" || format != FORMAT) return@use null
    BlasterCopy(favorites ?: return@use null, playlists ?: return@use null)
}

private fun JsonReader.fields(read: (String) -> Unit) {
    beginObject()
    while (hasNext()) read(nextName())
    endObject()
}

private fun <T> JsonReader.list(read: () -> T): List<T> {
    val entries = mutableListOf<T>()
    beginArray()
    while (hasNext()) entries += read()
    endArray()
    return entries
}

private fun JsonReader.text(): String {
    check(peek() == JsonToken.STRING)
    return nextString()
}

private fun JsonReader.number(): Long {
    check(peek() == JsonToken.NUMBER)
    return nextLong()
}

private fun JsonReader.song(): CopySong {
    var path: String? = null
    var title: String? = null
    var artists = emptyList<String>()
    var album: String? = null
    fields { name ->
        when (name) {
            "path" -> path = text()
            "title" -> title = text()
            "artists" -> artists = list { text() }
            "album" -> album = text()
            else -> skipValue()
        }
    }
    return CopySong(checkNotNull(path), title, artists, album)
}

private fun JsonReader.playlist(): CopyPlaylist {
    var called: String? = null
    var songs: List<CopySong>? = null
    fields { name ->
        when (name) {
            "name" -> called = text()
            "songs" -> songs = list { song() }
            else -> skipValue()
        }
    }
    return CopyPlaylist(checkNotNull(called?.takeIf { it.isNotBlank() }), checkNotNull(songs))
}

// Spec 035, REQ-3 REQ-6 REQ-12 REQ-15 NFR-1 NFR-3
class CopyImport(
    private val database: PlaylistDatabase,
    private val scope: CoroutineScope,
    private val library: suspend () -> QueueSources,
    private val unknownArtists: Set<String>,
    private val favoritesName: () -> String,
    private val onDone: (notFound: Int) -> Unit,
    private val onRefused: (CopyRead) -> Unit,
    private val log: (String) -> Unit,
) {
    private val underWay = MutableStateFlow(false)
    val running: StateFlow<Boolean> = underWay.asStateFlow()

    fun start(open: () -> InputStream?) {
        if (!underWay.compareAndSet(expect = false, update = true)) return
        scope.launch {
            try {
                saving({ onRefused(CopyRead.Failed) }) { run(open) }
            } finally {
                underWay.value = false
            }
        }
    }

    private suspend fun run(open: () -> InputStream?) {
        val started = System.nanoTime()
        val read = withContext(Dispatchers.IO) { readCopy(open) }
        if (read !is CopyRead.Copy) return onRefused(read)
        val sources = library()
        val result = withContext(Dispatchers.Default) { save(read.copy, sources) }
        val ms = (System.nanoTime() - started) / NANOS_PER_MS
        log("Import: ${result.songs} songs, ${result.notFound} not found, $ms ms")
        onDone(result.notFound)
    }

    private suspend fun save(copy: BlasterCopy, sources: QueueSources): Imported {
        val finder = SongFinder(sources.library, sources.outOfReach, unknownArtists)
        val favorites = database.favorites()
        val playlists = database.playlists()
        return database.withTransaction {
            val result = imported(
                copy = copy,
                favorites = favorites.read(),
                playlists = playlists.saved().map(SavedPlaylist::toPlaylist),
                favoritesName = favoritesName(),
                finder = finder,
            )
            result.favorites?.let { favorites.rewrite(it) }
            result.playlists.forEach { playlist ->
                val id = playlist.id ?: playlists.create(PlaylistEntity(playlist.name))
                playlists.rewrite(id) { playlist.paths }
            }
            result
        }
    }
}
