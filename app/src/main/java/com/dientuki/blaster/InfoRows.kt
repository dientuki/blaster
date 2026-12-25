package com.dientuki.blaster

import com.dientuki.blaster.tags.SongFormat
import com.dientuki.blaster.tags.TagField
import java.util.Locale
import kotlin.math.roundToInt

private val inHeader = setOf("TITLE", "ARTIST", "ARTISTS", "ALBUM", "DATE", "GENRE", "METADATA_BLOCK_PICTURE", "COVERART")

private val pairs = listOf("TRACKNUMBER" to "TRACKTOTAL", "DISCNUMBER" to "DISCTOTAL")

private val alwaysShown = pairs.flatMap { it.toList() }.toSet()

data class InfoRows(
    val shown: List<List<TagField?>> = emptyList(),
    val folded: List<List<TagField?>> = emptyList(),
)

data class SongFile(val bytes: Long, val headerBytes: Long, val format: SongFormat)

data class AlbumFiles(val bytes: Long, val kbps: Int?, val formats: List<SongFormat>)

// Spec 002, REQ-54
fun albumFiles(files: List<SongFile?>, seconds: List<Int?>): AlbumFiles? {
    val read = files.filterNotNull()
    if (read.isEmpty() || read.size < files.size) return null
    val length = if (seconds.all { it != null }) seconds.filterNotNull().sum() else null
    return AlbumFiles(
        bytes = read.sumOf { it.bytes },
        kbps = averageKbps(read.sumOf { it.bytes - it.headerBytes }, length),
        formats = read.map { it.format }.distinct().sorted(),
    )
}

// Spec 002, REQ-52
fun averageKbps(audioBytes: Long, seconds: Int?): Int? {
    if (seconds == null || seconds <= 0 || audioBytes <= 0) return null
    return (audioBytes * 8.0 / seconds / 1000).roundToInt()
}

// Spec 002, REQ-52
fun infoRows(fields: List<TagField>, artists: List<String>): InfoRows {
    val listed = fields
        .associateBy { it.name.uppercase(Locale.ROOT) }
        .filter { (name, field) ->
            name !in inHeader && !(name == "ALBUMARTIST" && artists.containsAll(field.values))
        }
    val placed = mutableSetOf<String>()
    val rows = listed.keys.mapNotNull { name ->
        if (name in placed) return@mapNotNull null
        val pair = pairs.firstOrNull { name == it.first || name == it.second }
        if (pair == null) return@mapNotNull listOf(listed[name])
        placed += listOf(pair.first, pair.second)
        listOf(listed[pair.first], listed[pair.second])
    }
    val (shown, folded) = rows.partition { row ->
        row.any { it != null && it.name.uppercase(Locale.ROOT) in alwaysShown }
    }
    return InfoRows(shown, folded)
}
