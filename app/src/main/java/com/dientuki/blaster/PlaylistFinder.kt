package com.dientuki.blaster

import java.io.ByteArrayOutputStream
import java.text.Normalizer
import kotlin.math.abs

private const val PRIMARY = "primary"
private val artistJoins = listOf(", ", " · ", "; ", " & ")
private val storageRoots = listOf("/storage/emulated/0/", "/sdcard/")
private val cardRoot = Regex("^/storage/([^/]+)/(.*)$")
private val playlistExtension = Regex("\\.m3u8?$", RegexOption.IGNORE_CASE)

private data class Written(val volume: String?, val path: String, val absolute: Boolean)

class FoundEntries(val songs: List<FoundSong>, val notFound: Int, val total: Int)

// Spec 038, REQ-6
private fun written(entry: String): Written {
    var text = entry
    val address = text.startsWith("file://", ignoreCase = true)
    if (address) {
        text = percentDecoded(text.substring("file://".length))
        if (text.startsWith("localhost/", ignoreCase = true)) text = text.substring("localhost".length)
    }
    text = text.replace('\\', '/')
    val absolute = address || text.startsWith("/")
    var volume: String? = null
    val root = storageRoots.firstOrNull { text.startsWith(it, ignoreCase = true) }
    if (root != null) {
        volume = PRIMARY
        text = text.substring(root.length)
    } else {
        cardRoot.matchEntire(text)?.let {
            volume = it.groupValues[1]
            text = it.groupValues[2]
        }
    }
    val parts = text.split('/').filter { it.isNotEmpty() && it != "." }
    val kept = parts.subList(parts.lastIndexOf("..") + 1, parts.size)
    return Written(volume, kept.joinToString("/"), absolute)
}

private fun percentDecoded(text: String): String {
    val bytes = ByteArrayOutputStream()
    var at = 0
    while (at < text.length) {
        val code = if (text[at] == '%' && at + 2 < text.length) text.substring(at + 1, at + 3).toIntOrNull(16) else null
        if (code != null && code >= 0) {
            bytes.write(code)
            at += 3
        } else {
            val point = text.codePointAt(at)
            bytes.write(String(Character.toChars(point)).toByteArray(Charsets.UTF_8))
            at += Character.charCount(point)
        }
    }
    return bytes.toString("UTF-8")
}

private fun folded(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC).lowercase()

private fun extensionOf(path: String): String = path.substringAfterLast('/').substringAfterLast('.', "").lowercase()

private fun bare(path: String): String {
    val name = path.substringAfterLast('/')
    val dot = name.lastIndexOf('.')
    return if (dot <= 0) path else path.dropLast(name.length - dot)
}

private fun key(path: String): String = folded(bare(path))

private fun songKey(path: String): String = key(FolderPath.of(path).path)

private fun nameKey(key: String): String = key.substringAfterLast('/')

// Spec 038, REQ-6 REQ-7 REQ-8 REQ-9 REQ-10 REQ-11
class PlaylistFinder(
    private val library: Library,
    private val outOfReach: Set<String>,
    private val unknownArtists: Set<String>,
    private val firstVolume: String?,
) {
    private val kept: List<Song> by lazy { library.known.filterNot(::isLost) }

    private val byPath: Map<String, List<Song>> by lazy { kept.groupBy { songKey(it.path) } }

    private val byName: Map<String, List<String>> by lazy { byPath.keys.groupBy(::nameKey) }

    private val byText: Map<String, List<Song>> by lazy {
        val named = HashMap<String, MutableList<Song>>()
        for (song in library.tracks.filter { it.available }) {
            val artists = song.artists.filterNot { it in unknownArtists }
            if (artists.isEmpty()) continue
            val written = artists + artistJoins.map { artists.joinToString(it) }
            written.map { folded("$it - ${song.title}".trim()) }.distinct().forEach {
                named.getOrPut(it) { mutableListOf() }.add(song)
            }
        }
        named
    }

    private fun isLost(song: Song): Boolean = !song.available && song.folder !in outOfReach

    fun find(entries: List<PlaylistEntry>, saved: List<String>): FoundEntries {
        val (web, files) = entries.partition { isWebAddress(it.path) }
        val written = files.map { written(it.path) }
        val inList = saved.toHashSet()
        val matches = files.indices.map { match(files[it], written[it], inList) }
        val common = matches.filterNotNull()
            .groupingBy { FolderPath.of(it.path).volume }
            .eachCount()
            .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })
            ?.key
        val lost = saved.filter { path -> library.songAt(path)?.let(::isLost) != false }.groupBy(::songKey)
        val savedByKey = saved.groupBy(::songKey)

        val songs = files.indices.flatMap { at ->
            val entry = written[at]
            if (entry.path.isEmpty()) return@flatMap emptyList()
            val wanted = key(entry.path)
            val match = matches[at]
            if (match != null) {
                val greyed = lost[wanted].orEmpty().filter { it != match.path }
                if (greyed.isEmpty()) {
                    listOf(FoundSong(match.path))
                } else {
                    greyed.map { FoundSong(match.path, replaces = it) }
                }
            } else {
                val there = savedByKey[wanted]?.firstOrNull()
                val path = there ?: "${entry.volume ?: common ?: firstVolume ?: PRIMARY}:${entry.path}"
                listOf(FoundSong(path, notFound = true))
            }
        }
        val missing = songs.filter { it.notFound }.map { it.path }.distinct().size
        val addresses = web.map { it.path }.distinct().size
        return FoundEntries(songs, missing + addresses, songs.map { it.path }.distinct().size + addresses)
    }

    private fun match(entry: PlaylistEntry, written: Written, saved: Set<String>): Song? {
        if (written.path.isEmpty()) return null
        val wanted = key(written.path)
        val order = preference(entry, written, saved)
        byPath[wanted]?.let { return it.minWithOrNull(order) }
        if (!written.absolute) {
            val ending = byName[nameKey(wanted)].orEmpty().filter { it.endsWith("/$wanted") }
            ending.singleOrNull()?.let { return byPath.getValue(it).minWithOrNull(order) }
        }
        return entry.text?.let { byText[folded(it.trim())] }?.minWithOrNull(order)
    }

    private fun preference(entry: PlaylistEntry, written: Written, saved: Set<String>): Comparator<Song> {
        val name = nameKey(key(written.path))
        val extension = extensionOf(written.path)
        fun sameName(song: Song) = nameKey(songKey(song.path)) == name
        return compareBy<Song>(
            { written.volume != null && !FolderPath.of(it.path).volume.equals(written.volume, ignoreCase = true) },
            { it.path !in saved },
            { !sameName(it) },
            { !(sameName(it) && extensionOf(it.path) == extension) },
            { song -> entry.seconds?.let { wanted -> song.seconds?.let { abs(it - wanted) } } ?: Int.MAX_VALUE },
            { it.path },
        )
    }
}

// Spec 038, REQ-2
fun playlistTitle(fileName: String?): String? =
    fileName?.substringAfterLast('/')?.replace(playlistExtension, "")?.trim()?.takeIf { it.isNotEmpty() }

// Spec 038, REQ-5
fun importName(title: String, favorites: String): String =
    if (sameName(title, favorites)) "$title (2)" else title

// Spec 038, REQ-4
fun freeName(name: String, others: List<String>): String =
    generateSequence(2) { it + 1 }.map { "$name ($it)" }.first { candidate -> others.none { sameName(it, candidate) } }
