package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val QUALITY = 95
private const val PARTIAL = ".partial"
private const val SETTLE_MS = 500L
private const val SHOWN_NAME = 8

// Spec 036, REQ-10 REQ-11 REQ-12
fun pictureName(side: Int, covers: List<File>): String? =
    if (covers.size < 2) null else coverHash("$side ${covers.joinToString(" ") { it.name }}".toByteArray())

// Spec 036, REQ-14
fun nextToMake(names: List<String?>, inSight: Set<Int>, done: Set<String>): Int? {
    val pending = names.indices.filter { at -> names[at].let { it != null && it !in done } }
    return pending.firstOrNull { it !in inSight } ?: pending.firstOrNull()
}

// Spec 036, NFR-6
fun unusedPictures(saved: Set<String>, used: List<List<File>>, side: Int): Set<String> =
    saved - used.mapNotNullTo(HashSet()) { pictureName(side, it) }

// Spec 036, REQ-10 REQ-11 NFR-3 NFR-4 NFR-5 NFR-6
class SavedCovers(private val context: Context, scope: CoroutineScope, private val directory: File) {
    private val files = CoverFiles(directory)
    private val mutex = Mutex()
    private val failed: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val names = MutableStateFlow<Set<String>?>(null)
    val saved: StateFlow<Set<String>?> = names.asStateFlow()

    val side: Int get() = (CARD.value * context.resources.displayMetrics.density).roundToInt()

    init {
        scope.launch(Dispatchers.IO) {
            mutex.withLock { names.value = listed().filterNotTo(HashSet()) { it.endsWith(PARTIAL) } }
        }
    }

    private fun listed(): Set<String> = directory.list().orEmpty().toHashSet()

    fun nameOf(covers: List<File>): String? = pictureName(side, covers)

    fun file(name: String): File = files.file(name)

    fun done(): Set<String> = names.value.orEmpty() + failed

    suspend fun make(covers: List<File>, place: String) {
        val side = side
        val name = pictureName(side, covers) ?: return
        saved.filterNotNull().first()
        mutex.withLock {
            if (name in done()) return
            val made = withContext(Dispatchers.Default) { write(name, covers, side) }
            if (made) {
                names.update { it.orEmpty() + name }
                Log.i(PLAYBACK_LOG, "Saved covers: made ${name.take(SHOWN_NAME)}, $place")
            } else {
                failed += name
                Log.w(PLAYBACK_LOG, "Saved covers: not made ${name.take(SHOWN_NAME)}, $place")
            }
        }
    }

    private suspend fun write(name: String, covers: List<File>, side: Int): Boolean {
        val pictures = covers.map { readCover(context, it, side) ?: return false }
        val bytes = ByteArrayOutputStream()
        if (!arrangedPicture(pictures, side).compress(Bitmap.CompressFormat.JPEG, QUALITY, bytes)) return false
        return try {
            withContext(Dispatchers.IO) { files.save(name, bytes.toByteArray()) }
            true
        } catch (error: IOException) {
            Log.w(PLAYBACK_LOG, "Saved covers: not written", error)
            false
        }
    }

    fun forget(name: String) {
        files.file(name).delete()
        names.update { it?.minus(name) }
        Log.w(PLAYBACK_LOG, "Saved covers: forgot ${name.take(SHOWN_NAME)}, it could not be read")
    }

    suspend fun deleteUnused(used: List<List<File>>) {
        saved.filterNotNull().first()
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val there = listed()
                val unused = unusedPictures(there, used, side)
                if (unused.isEmpty()) return@withContext
                files.deleteUnused(there - unused)
                names.update { it.orEmpty() - unused }
                unused.forEach { Log.i(PLAYBACK_LOG, "Saved covers: deleted ${it.take(SHOWN_NAME)}") }
            }
        }
    }
}

// Spec 036, REQ-13 REQ-14 NFR-4
@Composable
fun SavePictures(list: LazyListState, key: Any?, covers: () -> List<List<File>>) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, list, key) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snapshotFlow { list.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
            val all = withContext(Dispatchers.Default) { covers() }
            val savedCovers = app.savedCovers
            val names = all.map(savedCovers::nameOf)
            savedCovers.saved.filterNotNull().collect {
                while (true) {
                    val inSight = list.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.index }
                    val next = nextToMake(names, inSight, savedCovers.done()) ?: break
                    val seen = if (next in inSight) "in sight" else "out of sight"
                    savedCovers.make(all[next], "place $next $seen")
                }
            }
        }
    }
}

// Spec 036, REQ-5 REQ-12
@Composable
fun SavePicture(covers: List<File>) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    LaunchedEffect(covers) {
        delay(SETTLE_MS)
        app.savedCovers.make(covers, "header")
    }
}
