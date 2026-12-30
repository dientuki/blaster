package com.dientuki.blaster

data class CopySong(
    val path: String,
    val title: String? = null,
    val artists: List<String> = emptyList(),
    val album: String? = null,
)

data class CopyPlaylist(val name: String, val songs: List<CopySong>)

data class CopySmart(val name: String, val spec: SmartSpec)

data class BlasterCopy(
    val favorites: List<CopySong>,
    val playlists: List<CopyPlaylist>,
    val smart: List<CopySmart> = emptyList(),
    val skipped: Int = 0,
)

data class FoundSong(val path: String, val replaces: String? = null, val notFound: Boolean = false)

data class JoinedPlaylist(val id: Long?, val name: String, val paths: List<String>)

class Imported(
    val favorites: List<String>?,
    val playlists: List<JoinedPlaylist>,
    val notFound: Int,
    val songs: Int,
    val smart: List<CopySmart>,
)

private data class SongKey(val title: String, val artists: Set<String>, val album: String?)

// Spec 035, REQ-8 REQ-9 NFR-9
class SongFinder(
    private val library: Library,
    private val outOfReach: Set<String>,
    private val unknownArtists: Set<String>,
) {
    private val byData: Map<SongKey, List<Song>> by lazy {
        library.tracks.filter { it.available }.groupBy { song ->
            val album = library.album(song.albumId)?.takeUnless { it.id.startsWith(NO_ALBUM_PREFIX) }
            key(song.title, song.artists, album?.title)
        }
    }

    fun find(song: CopySong): FoundSong {
        val there = library.songAt(song.path)
        if (there != null && (there.available || there.folder in outOfReach)) return FoundSong(song.path)
        val name = fileName(song.path)
        val match = song.title
            ?.let { byData[key(it, song.artists, song.album)] }
            ?.minWithOrNull(compareBy<Song>({ fileName(it.path) != name }, { it.path }))
        return if (match == null) FoundSong(song.path, notFound = true) else FoundSong(match.path, replaces = song.path)
    }

    private fun key(title: String, artists: List<String>, album: String?): SongKey {
        val named = artists.singleOrNull()?.takeIf { it in unknownArtists }?.let { emptySet<String>() }
        return SongKey(title, named ?: artists.toSet(), album)
    }
}

// Spec 035, REQ-10 REQ-11 NFR-2 NFR-3
fun joined(saved: List<String>, songs: List<FoundSong>): List<String> {
    val list = saved.toMutableList()
    for (song in songs) {
        val at = list.indexOf(song.replaces ?: continue)
        if (at < 0) continue
        if (song.path in list) list.removeAt(at) else list[at] = song.path
    }
    return (list + songs.map { it.path }).distinct()
}

// Spec 035, REQ-4 REQ-5 REQ-6 REQ-7 REQ-12
fun imported(
    copy: BlasterCopy,
    favorites: List<String>,
    playlists: List<Playlist>,
    favoritesName: String,
    finder: SongFinder,
    smart: List<SmartPlaylist> = emptyList(),
): Imported {
    val found = HashMap<String, FoundSong>()
    fun find(songs: List<CopySong>) = songs.map { song -> finder.find(song).also { found[song.path] = it } }

    val newFavorites = joined(favorites, find(copy.favorites)).takeIf { it != favorites }
    val named = LinkedHashMap<String, Pair<String, MutableList<FoundSong>>>()
    for (playlist in copy.playlists) {
        val written = playlist.name.trim()
        // Spec 042, REQ-16
        val name = namesFor(written).first { candidate ->
            !sameName(candidate, favoritesName) && smart.none { sameName(it.name, candidate) }
        }
        val key = named.keys.firstOrNull { sameName(it, name) } ?: name
        named.getOrPut(key) { name to mutableListOf() }.second += find(playlist.songs)
    }
    val newPlaylists = named.values.mapNotNull { (name, songs) ->
        val saved = playlists.firstOrNull { sameName(it.name, name) }
        val paths = joined(saved?.paths.orEmpty(), songs)
        if (saved != null && paths == saved.paths) null else JoinedPlaylist(saved?.id, saved?.name ?: name, paths)
    }
    val held = playlists.map { it.name } + newPlaylists.map { it.name } + favoritesName
    val newSmart = mutableListOf<CopySmart>()
    for (one in copy.smart) {
        for (name in namesFor(one.name.trim())) {
            val there = smart.map { CopySmart(it.name, it.spec) } + newSmart
            val same = there.firstOrNull { sameName(it.name, name) }
            if (same != null) {
                if (same.spec.sameAs(one.spec)) break
            } else if (held.none { sameName(it, name) }) {
                newSmart += CopySmart(name, one.spec)
                break
            }
        }
    }
    return Imported(
        smart = newSmart,
        favorites = newFavorites,
        playlists = newPlaylists,
        notFound = found.values.count { it.notFound },
        songs = found.size,
    )
}

private fun namesFor(written: String): Sequence<String> =
    sequenceOf(written) + generateSequence(2) { it + 1 }.map { "$written ($it)" }
