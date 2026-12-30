package com.dientuki.blaster

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val NANOS_PER_MS = 1_000_000

data class ImportQuestion(val name: String, val taken: Boolean)

enum class ImportAnswer { Join, Copy, Import }

private class Pending(val question: ImportQuestion, val entries: List<PlaylistEntry>)

// Spec 038, REQ-1 REQ-2 REQ-4 REQ-19 NFR-4 NFR-5 NFR-9
class PlaylistImport(
    private val resolver: ContentResolver,
    private val ownAuthority: String,
    private val database: PlaylistDatabase,
    private val scope: CoroutineScope,
    private val library: suspend () -> QueueSources,
    private val firstVolume: suspend () -> String?,
    private val unknownArtists: Set<String>,
    private val favoritesName: () -> String,
    private val unnamedName: () -> String,
    private val onDone: (name: String, notFound: Int) -> Unit,
    private val onRefused: (text: Int) -> Unit,
    private val log: (String) -> Unit,
) {
    private val pending = MutableStateFlow<Pending?>(null)
    private val asked = MutableStateFlow<ImportQuestion?>(null)
    val question: StateFlow<ImportQuestion?> = asked.asStateFlow()

    private val turn = Mutex()

    fun open(uri: Uri, fromApp: Boolean) = scope.launch {
        turn.withLock {
            saving({ onRefused(R.string.playlist_import_failed) }) { read(uri, fromApp) }
        }
    }

    fun answer(answer: ImportAnswer) = scope.launch {
        val taken = take() ?: return@launch
        turn.withLock {
            saving({ onRefused(R.string.playlist_import_failed) }) {
                save(taken.question.name, taken.entries, answer)
            }
        }
    }

    fun cancel() {
        take()
    }

    private fun take(): Pending? {
        val taken = pending.value
        pending.value = null
        asked.value = null
        return taken
    }

    private suspend fun read(uri: Uri, fromApp: Boolean) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || uri.authority == ownAuthority) {
            return onRefused(R.string.playlist_import_failed)
        }
        val (bytes, name) = withContext(Dispatchers.IO) {
            val bytes = checkNotNull(resolver.openInputStream(uri)).use { it.readUpTo(MAX_PLAYLIST_BYTES) }
            bytes to (playlistTitle(displayName(uri) ?: uri.lastPathSegment))
        }
        val entries = withContext(Dispatchers.Default) { bytes?.let(::parsePlaylist) }
            ?: return onRefused(R.string.playlist_import_invalid)
        val written = importName(name ?: unnamedName(), favoritesName())
        val taken = database.playlists().saved().any { sameName(it.playlist.name, written) }
        if (fromApp || taken) {
            val question = ImportQuestion(written, taken)
            pending.value = Pending(question, entries)
            asked.value = question
        } else {
            save(written, entries, ImportAnswer.Import)
        }
    }

    private fun displayName(uri: Uri): String? = try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { row ->
            if (row.moveToFirst()) row.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private suspend fun save(name: String, entries: List<PlaylistEntry>, answer: ImportAnswer) {
        val started = System.nanoTime()
        val sources = library()
        val first = firstVolume()
        val dao = database.playlists()
        val (saved, found) = withContext(Dispatchers.Default) {
            val finder = PlaylistFinder(sources.library, sources.outOfReach, unknownArtists, first)
            database.withTransaction {
                val lists = dao.saved().map(SavedPlaylist::toPlaylist)
                val there = lists.firstOrNull { sameName(it.name, name) }
                val target = there.takeIf { answer == ImportAnswer.Join }
                val found = finder.find(entries, target?.paths.orEmpty())
                // Spec 042, REQ-15
                val smart = database.smart().saved().map { it.playlist.name }
                val called = target?.name ?: if (there == null && smart.none { sameName(it, name) }) {
                    name
                } else {
                    freeName(name, lists.map { it.name } + smart + favoritesName())
                }
                val id = target?.id ?: dao.create(PlaylistEntity(called))
                dao.rewrite(id) { joined(it, found.songs) }
                called to found
            }
        }
        val ms = (System.nanoTime() - started) / NANOS_PER_MS
        log("Playlist import: ${found.total} songs, ${found.notFound} not found, $ms ms")
        onDone(saved, found.notFound)
    }
}

// Spec 002, REQ-77
// Spec 038, REQ-4 REQ-19
@Composable
fun PlaylistImportDialog(question: ImportQuestion, onAnswer: (ImportAnswer) -> Unit, onCancel: () -> Unit) {
    val title = if (question.taken) R.string.playlist_import_title else R.string.playlist_import_confirm_title
    val text = if (question.taken) R.string.playlist_import_text else R.string.playlist_import_confirm_text
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(title, question.name)) },
        text = { Text(stringResource(text)) },
        confirmButton = {
            if (question.taken) {
                Row {
                    TextButton(onClick = { onAnswer(ImportAnswer.Copy) }) {
                        Text(stringResource(R.string.playlist_import_copy))
                    }
                    TextButton(onClick = { onAnswer(ImportAnswer.Join) }) {
                        Text(stringResource(R.string.playlist_import_join))
                    }
                }
            } else {
                TextButton(onClick = { onAnswer(ImportAnswer.Import) }) {
                    Text(stringResource(R.string.settings_import))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.playlist_cancel)) }
        },
    )
}
