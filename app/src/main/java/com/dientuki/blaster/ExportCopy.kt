package com.dientuki.blaster

import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// Spec 024, REQ-4
fun copyName(date: LocalDate): String = "blaster-backup-$date.json"

// Spec 042, REQ-16
val COPY_THINGS = mapOf(
    "genre" to SmartThing.Genre,
    "artist" to SmartThing.Artist,
    "year" to SmartThing.Year,
    "dateAdded" to SmartThing.Added,
    "timesHeard" to SmartThing.Times,
    "lastHeard" to SmartThing.Heard,
    "favorite" to SmartThing.Favorite,
)
val COPY_COMPARISONS = mapOf(
    "anyOf" to Comparison.AnyOf,
    "noneOf" to Comparison.NoneOf,
    "is" to Comparison.Is,
    "before" to Comparison.Before,
    "after" to Comparison.After,
    "inTheLast" to Comparison.InLast,
    "notInTheLast" to Comparison.NotInLast,
    "beforeTheLast" to Comparison.BeforeLast,
    "moreThan" to Comparison.MoreThan,
    "fewerThan" to Comparison.FewerThan,
    "never" to Comparison.Never,
    "yes" to Comparison.Yes,
    "no" to Comparison.No,
)
val COPY_ORDERS = mapOf(
    "name" to SmartOrder.Name,
    "added" to SmartOrder.Added,
    "mostHeard" to SmartOrder.Most,
    "longestUnheard" to SmartOrder.Unheard,
    "random" to SmartOrder.Random,
)

// Spec 024, REQ-1 REQ-2 REQ-3 NFR-5 NFR-7
fun copyText(
    favorites: List<String>,
    playlists: List<Playlist>,
    library: Library,
    created: OffsetDateTime,
    smart: List<SmartPlaylist> = emptyList(),
): String {
    val moment = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(created.truncatedTo(ChronoUnit.SECONDS))
    val lists = playlists.map { playlist ->
        "{ \"name\": ${quoted(playlist.name)}, \"songs\": ${songList(playlist.paths, library, "    ")} }"
    }
    return """{
  "app": "Blaster",
  "format": 1,
  "created": ${quoted(moment)},
  "favorites": ${songList(favorites, library, "  ")},
  "playlists": ${block(lists, "  ")}${smartEntries(smart)}
}
"""
}

private fun smartEntries(smart: List<SmartPlaylist>): String {
    if (smart.isEmpty()) return ""
    val entries = smart.map { playlist ->
        val spec = playlist.spec
        val rules = spec.rules.map(::ruleEntry)
        "{ \"name\": ${quoted(playlist.name)}, \"order\": ${quoted(wordOf(COPY_ORDERS, spec.order))}, " +
            "\"limit\": ${spec.limit}, \"rules\": ${block(rules, "    ")} }"
    }
    return ",\n  \"smartPlaylists\": ${block(entries, "  ")}"
}

private fun ruleEntry(rule: SmartRule): String {
    val value = if (rule.thing == SmartThing.Genre || rule.thing == SmartThing.Artist) {
        "\"values\": ${rule.names.joinToString(", ", "[", "]", transform = ::quoted)}"
    } else {
        "\"number\": ${rule.number}"
    }
    return "{ \"thing\": ${quoted(wordOf(COPY_THINGS, rule.thing))}, " +
        "\"comparison\": ${quoted(wordOf(COPY_COMPARISONS, rule.comparison))}, $value }"
}

private fun <T> wordOf(words: Map<String, T>, value: T): String = words.entries.first { it.value == value }.key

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
