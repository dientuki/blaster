package com.dientuki.blaster

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.withContext

enum class FolderState { Connected, Unavailable, AccessLost }

data class Folder(val uri: Uri, val path: FolderPath, val state: FolderState)

data class Refusal(@param:StringRes val message: Int, val folder: FolderPath? = null)

private val foldersKey = stringSetPreferencesKey("folders")
private const val LOCAL_STORAGE = "com.android.externalstorage.documents"

// Spec 005, REQ-5 REQ-6 REQ-7 NFR-2 NFR-3 NFR-4
class LibraryFolders(private val context: Context, scope: CoroutineScope) {
    private val resolver = context.contentResolver
    private val collator = Collator.getInstance(Locale.ROOT)

    val folders: Flow<List<Folder>> = channelFlow {
        context.settings.data
            .map { saved -> saved[foldersKey].orEmpty() }
            .distinctUntilChanged()
            .collectLatest { saved ->
                while (true) {
                    send(read(saved))
                    delay(2000)
                }
            }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1)

    // Spec 006, REQ-11
    suspend fun saved(): Set<String> = context.settings.data.first()[foldersKey].orEmpty()

    suspend fun connected(): List<Folder> {
        val saved = saved()
        return withContext(Dispatchers.IO) { read(saved).filter { it.state == FolderState.Connected } }
    }

    suspend fun isConnected(uri: Uri): Boolean =
        withContext(Dispatchers.IO) { stateOf(uri) == FolderState.Connected }

    suspend fun isConnected(address: String): Boolean = isConnected(address.toUri())

    // Spec 007, REQ-11
    suspend fun isReachable(address: String): Boolean = address in saved() && isConnected(address)

    // Spec 005, REQ-1 REQ-2 REQ-3 REQ-4 NFR-1
    suspend fun add(uri: Uri): Refusal? {
        var refusal: Refusal? = null
        context.settings.edit { settings ->
            val saved = settings[foldersKey].orEmpty()
            refusal = refusalOf(uri, saved) ?: takeAccess(uri)
            if (refusal == null) settings[foldersKey] = saved + uri.toString()
        }
        return refusal
    }

    // Spec 005, REQ-8
    suspend fun remove(folder: Folder) {
        context.settings.edit { settings ->
            settings[foldersKey] = settings[foldersKey].orEmpty() - folder.uri.toString()
            if (holdsAccess(folder.uri)) {
                resolver.releasePersistableUriPermission(folder.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun refusalOf(uri: Uri, saved: Set<String>): Refusal? {
        if (uri.authority != LOCAL_STORAGE) return Refusal(R.string.folder_not_local)
        val path = pathOf(uri)
        val listed = saved.map { it.toUri() }
        val same = listed.firstOrNull { pathOf(it) == path }
        if (same != null) {
            return Refusal(R.string.folder_already_added, path).takeIf { holdsAccess(same) }
        }
        return listed.map(::pathOf).firstOrNull(path::overlaps)?.let { Refusal(R.string.folder_overlaps, it) }
    }

    private fun takeAccess(uri: Uri): Refusal? =
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            null
        } catch (_: SecurityException) {
            Refusal(R.string.folder_add_failed)
        }

    private fun holdsAccess(uri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

    private fun read(saved: Set<String>): List<Folder> =
        saved
            .map { address ->
                val uri = address.toUri()
                Folder(uri, pathOf(uri), stateOf(uri))
            }
            .sortedWith { first, second -> collator.compare(first.path.path, second.path.path) }

    fun pathOf(address: String): FolderPath = pathOf(address.toUri())

    private fun pathOf(uri: Uri): FolderPath = FolderPath.of(DocumentsContract.getTreeDocumentId(uri))

    private fun stateOf(uri: Uri): FolderState = when {
        !holdsAccess(uri) -> FolderState.AccessLost
        exists(uri) -> FolderState.Connected
        else -> FolderState.Unavailable
    }

    private fun exists(uri: Uri): Boolean {
        val folder = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        return try {
            resolver.query(folder, columns, null, null, null)?.use { it.moveToFirst() } == true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}
