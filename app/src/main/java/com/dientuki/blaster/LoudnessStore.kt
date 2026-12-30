package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MeasuredGains(
    val songs: Map<String, Double> = emptyMap(),
    val albums: Map<String, Double> = emptyMap(),
    val tried: Set<String> = emptySet(),
)

// Spec 004, REQ-5 REQ-8 REQ-9 REQ-10 NFR-4 NFR-5 NFR-6 NFR-8
class LoudnessStore(
    private val dao: LoudnessDao,
    private val scope: CoroutineScope,
    private val folders: suspend () -> Set<String>,
    private val isCut: (ScanFile, Long) -> Boolean,
    private val log: (String) -> Unit,
) {
    private val state = combine(dao.songs(), dao.albums()) { songs, albums ->
        MeasuredGains(
            songs = songs.mapNotNull { song -> song.gainDb?.let { song.trackId.toString() to it } }.toMap(),
            albums = albums.associate { it.albumId.toString() to it.gainDb },
            tried = songs.mapTo(HashSet()) { it.trackId.toString() },
        )
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val gains: MeasuredGains get() = state.value ?: MeasuredGains()

    suspend fun read(): MeasuredGains = state.filterNotNull().first()

    // Spec 004, REQ-1
    fun isPending(song: Song): Boolean = song.trackGainDb == null && state.value?.let { song.id !in it.tried } == true

    suspend fun pending(connected: List<String>): List<PendingSong> = dao.pending(connected)

    // Spec 004, REQ-8
    fun heard(song: Song, meter: LoudnessMeter) {
        val seconds = song.seconds ?: return
        if (meter.durationMs < (seconds - 1) * 1_000L) return
        scope.launch {
            val saved = dao.song(song.id.toLong())?.takeIf { it.file.modified == song.modified } ?: return@launch
            val loudness = meter.blocks.loudness() ?: return@launch
            if (isCut(saved.file, meter.durationMs)) return@launch
            save(saved.file, saved.id, meter.blocks, loudness)
        }
    }

    // Spec 004, NFR-5
    suspend fun measured(song: PendingSong, meter: LoudnessMeter?) {
        val whole = meter?.takeUnless { isCut(song.file, it.durationMs) }
        val loudness = whole?.blocks?.loudness()
        save(song.file, song.id, whole?.blocks, loudness)
    }

    private suspend fun save(file: ScanFile, id: Long, blocks: BlockHistogram?, loudness: Double?) {
        val gain = loudness?.let(::gainFor)
        val current = dao.store(file, LoudnessEntity(id, gain, blocks?.takeIf { gain != null }?.toBytes())) ?: return
        log("Loudness: ${file.path}: ${gain?.let { "track $it dB" } ?: "not measurable"}")
        current.albumId?.let { measureAlbum(it, folders().toList()) }
    }

    suspend fun measureAlbums() {
        val listed = folders().toList()
        dao.albumsWithoutGain(listed).forEach { measureAlbum(it, listed) }
    }

    private suspend fun measureAlbum(albumId: Long, listed: List<String>) {
        dao.measureAlbum(albumId, listed)?.let { log("Loudness: album $albumId: $it dB") }
    }
}
