package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.channels.FileChannel

// Spec 012, REQ-1
enum class SongFormat(
    val extension: String,
    val readTags: (InputStream) -> SongTags?,
    val readComments: (InputStream) -> FileComments?,
    val readDurationMs: (FileChannel) -> Long?,
    val skips: (FileChannel) -> Boolean = { false },
    val readsAhead: Boolean = true,
    val isCut: (FileChannel, Long) -> Boolean,
) {
    FLAC("flac", ::readFlacTags, ::readFlacComments, ::readFlacDurationMs, isCut = { file, heard ->
        fallsShort(readFlacDurationMs(file), heard)
    }),
    // Spec 014, REQ-2 NFR-2
    M4A("m4a", ::readM4aTags, ::readM4aComments, ::readM4aDurationMs, skips = ::skipsM4a, readsAhead = false, isCut = { file, heard ->
        val declared = readM4aDurationMs(file)
        declared == null || fallsShort(declared, heard)
    }),
    MP3("mp3", ::readMp3Tags, ::readMp3Comments, ::readMp3DurationMs, isCut = { file, heard ->
        fallsShort(readMp3StatedDurationMs(file), heard)
    }),
    OPUS("opus", ::readOpusTags, ::readOpusComments, ::readOpusDurationMs, isCut = { file, _ -> endsMidPage(file) }),
}

// Spec 004, NFR-5
private const val TOLERATED_MS = 1_000

private fun fallsShort(declaredMs: Long?, heardMs: Long) = declaredMs != null && declaredMs - heardMs > TOLERATED_MS

fun songFormatOf(name: String): SongFormat? =
    SongFormat.entries.firstOrNull { name.endsWith(".${it.extension}", ignoreCase = true) }

// Spec 012, NFR-5
fun formatOfPath(path: String): SongFormat = songFormatOf(path) ?: SongFormat.OPUS
