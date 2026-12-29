package com.dientuki.blaster

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlin.math.roundToInt

const val MAX_PLAYLIST_BYTES = 4 * 1024 * 1024
private const val MAX_ENTRIES = 50_000
private const val MAX_NAME_BYTES = 200
private const val FALLBACK_NAME = "playlist"
private const val FORBIDDEN = "/\\:*?\"<>|"
private const val EXTINF = "#EXTINF:"

private val audioExtensions = setOf(
    "opus", "mp3", "flac", "m4a", "m4b", "mp4", "ogg", "oga", "aac", "wav", "wma", "aif", "aiff", "ape", "alac", "wv",
    "mpc", "mka",
)

private val lineBreak = Regex("\r\n|\r|\n")
private val webAddress = Regex("^[A-Za-z][A-Za-z0-9+.-]+://")

data class PlaylistEntry(val path: String, val seconds: Int? = null, val text: String? = null)

// Spec 038, REQ-11
fun isWebAddress(path: String): Boolean =
    webAddress.containsMatchIn(path) && !path.startsWith("file://", ignoreCase = true)

// Spec 038, REQ-13 NFR-1
// https://en.wikipedia.org/wiki/M3U#Extended_M3U
fun playlistText(paths: List<String>, library: Library, unknownArtists: Set<String>): String = buildString {
    append("#EXTM3U\n")
    for (path in paths) {
        val song = library.songAt(path)
        val artists = song?.artists.orEmpty().filterNot { it in unknownArtists }.joinToString(", ")
        val title = song?.title ?: fileName(path)
        val text = if (artists.isEmpty()) title else "$artists - $title"
        append(EXTINF).append(song?.seconds ?: -1).append(',').append(oneLine(text)).append('\n')
        val written = oneLine(FolderPath.of(path).path)
        if (written.startsWith("#")) append("./")
        append(written).append('\n')
    }
}

private fun oneLine(text: String): String = text.replace(lineBreak, " ")

// Spec 038, REQ-14
fun playlistFileName(name: String): String {
    val kept = name.filterNot { it in FORBIDDEN || it.isISOControl() }.trim(::isPadding)
    val cut = StringBuilder()
    var bytes = 0
    var at = 0
    while (at < kept.length) {
        val point = kept.codePointAt(at)
        val piece = String(Character.toChars(point))
        bytes += piece.toByteArray(Charsets.UTF_8).size
        if (bytes > MAX_NAME_BYTES) break
        cut.append(piece)
        at += Character.charCount(point)
    }
    return cut.toString().trim(::isPadding).ifEmpty { FALLBACK_NAME } + ".m3u8"
}

private fun isPadding(char: Char): Boolean = char == '.' || char.isWhitespace()

// Spec 038, REQ-17 NFR-2 NFR-9
fun parsePlaylist(bytes: ByteArray): List<PlaylistEntry>? {
    if (bytes.size > MAX_PLAYLIST_BYTES) return null
    val text = decoded(bytes)?.removePrefix("\uFEFF") ?: return null
    if ('\u0000' in text) return null
    val entries = mutableListOf<PlaylistEntry>()
    var extended = false
    var seconds: Int? = null
    var called: String? = null
    for (line in text.split(lineBreak)) {
        when {
            line.isBlank() -> Unit
            line.startsWith("#EXT-X-") -> return null
            line.startsWith("#EXTM3U") -> extended = true
            line.startsWith(EXTINF) -> {
                val rest = line.substring(EXTINF.length)
                seconds = secondsOf(rest.takeWhile { it != ',' && it != ' ' })
                called = rest.substringAfter(',', "").trim().takeIf { it.isNotEmpty() }
            }
            line.startsWith("#") -> Unit
            else -> {
                if (entries.size == MAX_ENTRIES) return null
                entries += PlaylistEntry(line, seconds, called)
                seconds = null
                called = null
            }
        }
    }
    val files = entries.filterNot { isWebAddress(it.path) }
    if (files.isEmpty()) return null
    if (!extended && files.any { it.path.substringAfterLast('.', "").trim().lowercase() !in audioExtensions }) return null
    return entries
}

private fun secondsOf(written: String): Int? =
    written.toDoubleOrNull()?.takeIf { it >= 0 && it <= Int.MAX_VALUE }?.roundToInt()

private fun decoded(bytes: ByteArray): String? = try {
    Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes))
        .toString()
} catch (_: CharacterCodingException) {
    null
}
