package com.dientuki.blaster.tags

// Spec 003, REQ-1 REQ-7
data class SongTags(
    val title: String?,
    val artists: List<String>,
    val albumArtists: List<String>,
    val album: String?,
    val track: Int?,
    val disc: Int?,
    val year: Int?,
    val genres: List<String>,
    val compilation: Boolean,
    val trackGainDb: Double?,
    val albumGainDb: Double?,
    val cover: Cover?,
)

data class FileComments(val fields: List<TagField>, val headerBytes: Long)

data class TagField(val name: String, val values: List<String>)

class Cover(val mimeType: String, val bytes: ByteArray)

// Spec 003, REQ-3 REQ-5 REQ-6
internal fun Map<String, List<String>>.toSongTags(cover: Cover?, trackGainDb: Double?, albumGainDb: Double?): SongTags {
    fun all(name: String) = this[name].orEmpty()
    fun first(name: String) = this[name]?.first()
    return SongTags(
        title = first("TITLE"),
        artists = all("ARTISTS").ifEmpty { all("ARTIST") },
        albumArtists = all("ALBUMARTIST"),
        album = first("ALBUM"),
        track = first("TRACKNUMBER")?.substringBefore('/')?.toNumber(),
        disc = first("DISCNUMBER")?.substringBefore('/')?.toNumber(),
        year = first("DATE")?.take(4)?.takeIf { it.length == 4 }?.toNumber(),
        genres = all("GENRE"),
        compilation = first("COMPILATION") == "1",
        trackGainDb = trackGainDb,
        albumGainDb = albumGainDb,
        cover = cover,
    )
}

private fun String.toNumber(): Int? = takeIf { text -> text.all { it in '0'..'9' } }?.toIntOrNull()
