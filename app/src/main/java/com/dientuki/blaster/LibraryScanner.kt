package com.dientuki.blaster

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.dientuki.blaster.tags.Cover
import com.dientuki.blaster.tags.formatOfPath
import java.io.FileInputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ScanStatus {
    data object Idle : ScanStatus
    data object Searching : ScanStatus
    data class Reading(val done: Int, val total: Int) : ScanStatus
    data object Failed : ScanStatus
}

private const val TAG = "BlasterScan"
private const val SQL_VARIABLES = 900
internal val lastScanKey = longPreferencesKey("last_scan")
internal val scannedVersionKey = intPreferencesKey("scanned_library_version")

private sealed interface Outcome {
    class Song(val row: SongRow, val cover: Cover?) : Outcome
    data object Unreadable : Outcome
    data object Ignored : Outcome
    data object Failed : Outcome
}

// Spec 006, REQ-1 REQ-2 REQ-3 NFR-3 NFR-4 NFR-8
class LibraryScanner(
    private val context: Context,
    scope: CoroutineScope,
    private val folders: LibraryFolders,
    private val dao: LibraryDao,
    private val covers: CoverFiles,
    private val looks: CoverLooks,
    // Spec 043, REQ-9
    private val onScanned: () -> Unit = {},
) {
    private val files = FolderFiles(context)
    private val requests = Channel<Set<String>>(Channel.CONFLATED)
    private val current = MutableStateFlow<ScanStatus>(ScanStatus.Idle)
    private val finished = MutableStateFlow(emptySet<String>())
    private var running = false
    private var covered = emptySet<String>()

    val status: StateFlow<ScanStatus> = current.asStateFlow()
    val scanned: StateFlow<Set<String>> = finished.asStateFlow()
    val lastScan: Flow<Long?> = context.settings.data.map { it[lastScanKey] }.distinctUntilChanged()

    init {
        scope.launch {
            for (request in requests) {
                running = true
                try {
                    scan()
                    current.value = ScanStatus.Idle
                    onScanned()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.e(TAG, "Scan failed", error)
                    current.value = ScanStatus.Failed
                } finally {
                    dropCovered()
                    running = false
                    covered = emptySet()
                }
            }
        }
    }

    // Spec 006, REQ-2
    fun request(connected: Set<String> = emptySet()) {
        if (running && covered.containsAll(connected)) return
        requests.trySend(connected)
    }

    private fun dropCovered() {
        val waiting = requests.tryReceive().getOrNull() ?: return
        if (!covered.containsAll(waiting)) requests.trySend(waiting)
    }

    private suspend fun scan() {
        val started = SystemClock.elapsedRealtime()
        current.value = ScanStatus.Searching
        val connected = folders.connected()
        if (connected.isEmpty()) {
            Log.i(TAG, "Nothing to scan: no connected folder")
            return
        }
        covered = connected.map { it.uri.toString() }.toSet()
        Log.i(TAG, "Scan started: ${connected.size} folder(s)")

        val listings = withContext(Dispatchers.IO) { connected.map { it to files.list(it.uri) } }
        // Spec 006, NFR-5
        val answered = listings.filter { (folder, _) -> folders.isConnected(folder.uri) }
        val listed = answered.flatMap { (_, listing) -> listing.files }
        val failed = answered.flatMap { (_, listing) -> listing.failed }
        failed.forEach { Log.w(TAG, "Could not list ${it.path}") }

        val judged = answered.map { (folder, _) -> folder.uri.toString() }.toSet()
        val tracks = dao.tracks()
        val unreadable = dao.unreadable()
        val plan = withContext(Dispatchers.Default) { planScan(listed, tracks, unreadable, judged, failed) }
        // Spec 006, REQ-10
        plan.restore.chunked(SQL_VARIABLES).forEach { dao.setFound(it, true) }
        plan.gone.chunked(SQL_VARIABLES).forEach { dao.setFound(it, false) }
        plan.forget.forEach { dao.forgetUnreadable(it.folder, it.path) }

        // Spec 019, REQ-6
        val firstScan = context.settings.data.first()[scannedVersionKey] != LIBRARY_VERSION
        val read = read(plan.read, firstScan, System.currentTimeMillis())
        finished.update { it + covered.intersect(judged) }
        val whole = covered.intersect(judged).size == connected.size
        context.settings.edit {
            it[lastScanKey] = System.currentTimeMillis()
            if (whole) it[scannedVersionKey] = LIBRARY_VERSION
        }
        sweepCovers()
        report(listed.size, read, plan, SystemClock.elapsedRealtime() - started)
    }

    private suspend fun read(pending: List<ScanFile>, firstScan: Boolean, scanTime: Long): Int {
        if (pending.isEmpty()) return 0
        val names = names()
        val stopped = mutableSetOf<String>()
        var read = 0
        current.value = ScanStatus.Reading(0, pending.size)
        pending.forEachIndexed { index, file ->
            // Spec 006, REQ-11
            if (file.folder !in stopped && file.folder !in folders.saved()) stop(file.folder, stopped)
            if (file.folder !in stopped) {
                when (val outcome = open(file)) {
                    is Outcome.Song -> {
                        keepCover(outcome)
                        dao.save(file, outcome.row, names, firstScan, scanTime)
                        read++
                    }
                    Outcome.Unreadable -> {
                        dao.saveUnreadable(file)
                        read++
                    }
                    // Spec 014, REQ-2
                    Outcome.Ignored -> {
                        Log.i(TAG, "Ignored, its audio is not one Blaster plays: ${file.path}")
                        dao.loseTrack(file.folder, file.path)
                    }
                    Outcome.Failed -> if (!folders.isConnected(file.folder)) stop(file.folder, stopped)
                }
            }
            current.value = ScanStatus.Reading(index + 1, pending.size)
        }
        return read
    }

    // Spec 007, REQ-14 REQ-17
    private suspend fun keepCover(song: Outcome.Song) {
        val hash = song.row.coverHash ?: return
        val cover = song.cover ?: return
        withContext(Dispatchers.IO) { covers.save(hash, cover.bytes) }
    }

    private fun stop(folder: String, stopped: MutableSet<String>) {
        Log.w(TAG, "Folder removed or gone, its scan stops: $folder")
        stopped += folder
        covered = covered - folder
    }

    private suspend fun open(file: ScanFile): Outcome = withContext(Dispatchers.IO) {
        try {
            files.open(file)?.use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).use { stream ->
                    val format = formatOfPath(file.path)
                    if (format.skips(stream.channel)) return@use Outcome.Ignored
                    val tags = format.readTags(if (format.readsAhead) stream.buffered() else stream)
                    if (tags == null) {
                        Outcome.Unreadable
                    } else {
                        Outcome.Song(songRow(tags, format.readDurationMs(stream.channel)), tags.cover)
                    }
                }
            } ?: Outcome.Failed
        } catch (error: IOException) {
            Log.w(TAG, "Could not read ${file.path}", error)
            Outcome.Failed
        } catch (error: SecurityException) {
            Log.w(TAG, "Could not read ${file.path}", error)
            Outcome.Failed
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Could not read ${file.path}", error)
            Outcome.Failed
        }
    }

    // Spec 006, REQ-7
    private suspend fun names() = KnownNames(
        artists = dao.artists().associate { it.name to it.id }.toMutableMap(),
        genres = dao.genres().associate { it.name to it.id }.toMutableMap(),
        albums = dao.albumKeys().entries.associate { (id, key) -> key to id }.toMutableMap(),
    )

    // Spec 007, REQ-17 NFR-8
    private suspend fun sweepCovers() {
        val used = dao.coverHashes().toSet()
        val deleted = withContext(Dispatchers.IO) {
            looks.deleteUnused(used)
            covers.deleteUnused(used)
        }
        Log.i(TAG, "Covers: ${used.size} kept, $deleted deleted")
    }

    private suspend fun report(found: Int, read: Int, plan: ScanPlan, millis: Long) {
        val listed = folders.connected().map { it.uri.toString() }
        val unreadable = dao.unreadable().filter { it.folder in listed }
        unreadable.forEach { Log.w(TAG, "Unreadable: ${it.path}") }
        val totals = dao.totals(listed)
        Log.i(
            TAG,
            "Scan ended in ${millis / 1000.0} s: $found found, $read read, ${found - plan.read.size} unchanged, " +
                "${plan.restore.size} restored, ${plan.gone.size} gone, ${unreadable.size} unreadable",
        )
        Log.i(
            TAG,
            "Library: ${totals.songs} songs, ${totals.albums} albums, ${totals.artists} artists, " +
                "${totals.genres} genres",
        )
    }
}
