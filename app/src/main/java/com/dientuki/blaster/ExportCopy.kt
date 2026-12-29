package com.dientuki.blaster

import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// Spec 024, REQ-4
fun copyName(date: LocalDate): String = "blaster-backup-$date.json"

// Spec 024, REQ-1 REQ-2 REQ-3 NFR-5 NFR-7
fun copyText(favorites: List<String>, playlists: List<Playlist>, library: Library, created: OffsetDateTime): String {
    val moment = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(created.truncatedTo(ChronoUnit.SECONDS))
    val lists = playlists.map { playlist ->
        "{ \"name\": ${quoted(playlist.name)}, \"songs\": ${songList(playlist.paths, library, "    ")} }"
    }
    return """{
  "app": "Blaster",
  "format": 1,
  "created": ${quoted(moment)},
  "favorites": ${songList(favorites, library, "  ")},
  "playlists": ${block(lists, "  ")}
}
"""
}

private fun block(entries: List<String>, indent: String): String =
    if (entries.isEmpty()) "[]" else entries.joinToString(",\n", "[\n", "\n$indent]") { "$indent  $it" }

private fun songList(paths: List<String>, library: Library, indent: String): String =
    block(paths.map { songEntry(it, library) }, indent)

private fun songEntry(path: String, library: Library): String {
    val fields = mutableListOf("\"path\": ${quoted(path)}")
    library.songAt(path)?.let { song ->
        fields += "\"title\": ${quoted(song.title)}"
        fields += "\"artists\": ${song.artists.joinToString(", ", "[", "]", transform = ::quoted)}"
        library.album(song.albumId)
            ?.takeUnless { it.id.startsWith(NO_ALBUM_PREFIX) }
            ?.let { fields += "\"album\": ${quoted(it.title)}" }
    }
    return fields.joinToString(", ", "{ ", " }")
}

private fun quoted(text: String): String = buildString {
    append('"')
    for (char in text) {
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char < ' ' -> append("\\u").append(char.code.toString(16).padStart(4, '0'))
            else -> append(char)
        }
    }
    append('"')
}

// Spec 024, REQ-7 NFR-1 NFR-6
fun writeCopy(directory: File, name: String, text: String, stale: (File) -> Boolean = { true }): File {
    directory.mkdirs()
    val copy = File(directory, name)
    val partial = File(directory, "$name.partial")
    try {
        partial.writeText(text)
        if (!partial.renameTo(copy)) throw IOException("Could not keep the copy $name")
    } finally {
        partial.delete()
    }
    directory.listFiles().orEmpty().filter { it.isFile && it.name != name && stale(it) }.forEach { it.delete() }
    return copy
}
