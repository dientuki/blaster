package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.channels.FileChannel

// Spec 012, REQ-1
enum class SongFormat(
    val extension: String,
    val readTags: (InputStream) -> SongTags?,
    val readComments: (InputStream) -> FileComments?,
    val readDurationMs: (FileChannel) -> Long?,
) {
    FLAC("flac", ::readFlacTags, ::readFlacComments, ::readFlacDurationMs),
    MP3("mp3", ::readMp3Tags, ::readMp3Comments, ::readMp3DurationMs),
    OPUS("opus", ::readOpusTags, ::readOpusComments, ::readOpusDurationMs),
}

fun songFormatOf(name: String): SongFormat? =
    SongFormat.entries.firstOrNull { name.endsWith(".${it.extension}", ignoreCase = true) }

// Spec 012, NFR-5
fun formatOfPath(path: String): SongFormat = songFormatOf(path) ?: SongFormat.OPUS
