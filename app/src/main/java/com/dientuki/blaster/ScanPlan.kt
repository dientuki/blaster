package com.dientuki.blaster

data class ScanFile(val folder: String, val path: String, val size: Long, val modified: Long)

data class KnownTrack(val id: Long, val folder: String, val path: String, val size: Long, val modified: Long, val found: Boolean)

data class Subfolder(val folder: String, val path: String)

data class ScanPlan(val read: List<ScanFile>, val restore: List<Long>, val gone: List<Long>, val forget: List<ScanFile>)

private const val LAST_WIPING_VERSION = 4

// Spec 019, REQ-6
fun isFirstScan(scannedVersion: Int?): Boolean = scannedVersion == null || scannedVersion < LAST_WIPING_VERSION

// Spec 019, REQ-6
fun dateAdded(known: Long?, file: ScanFile, firstScan: Boolean, scanTime: Long): Long =
    known ?: if (firstScan) file.modified else scanTime

// Spec 006, REQ-8 REQ-9 REQ-10 NFR-5
fun planScan(
    listed: List<ScanFile>,
    tracks: List<KnownTrack>,
    unreadable: List<ScanFile>,
    folders: Set<String>,
    failed: List<Subfolder>,
): ScanPlan {
    val files = listed.associateBy { it.folder to it.path }
    val known = tracks.associateBy { it.folder to it.path }
    val broken = unreadable.associateBy { it.folder to it.path }
    fun judged(folder: String, path: String) =
        folder in folders && failed.none { it.folder == folder && path.isUnder(it.path) }

    val read = mutableListOf<ScanFile>()
    val restore = mutableListOf<Long>()
    for (file in listed) {
        val key = file.folder to file.path
        if (broken[key] == file) continue
        val track = known[key]
        if (track == null || track.size != file.size || track.modified != file.modified) {
            read += file
        } else if (!track.found) {
            restore += track.id
        }
    }
    val gone = tracks
        .filter { it.found && (it.folder to it.path) !in files && judged(it.folder, it.path) }
        .map { it.id }
    val forget = unreadable.filter { record ->
        val file = files[record.folder to record.path]
        if (file == null) judged(record.folder, record.path) else file != record
    }
    return ScanPlan(read, restore, gone, forget)
}

private fun String.isUnder(folder: String): Boolean =
    startsWith(if (folder.endsWith(':')) folder else "$folder/")
