package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.CharacterCodingException
import java.util.Locale

private const val ID_HEADER_SIZE = 19
private const val COMMENTS_MAGIC = "OpusTags"
private const val GAIN_STEPS_PER_DB = 256.0

// https://www.rfc-editor.org/rfc/rfc7845
// Spec 003, REQ-1 NFR-3
fun readOpusTags(input: InputStream): SongTags? =
    readComments(input)?.fields?.associate { it.name.uppercase(Locale.ROOT) to it.values }?.toSongTags()

// Spec 002, REQ-52
fun readOpusComments(input: InputStream): OpusComments? = readComments(input)

private fun readComments(input: InputStream): OpusComments? {
    val packets = OggPackets(input)
    val idHeader = packets.next() ?: return null
    if (idHeader.size < ID_HEADER_SIZE || !idHeader.startsWith("OpusHead")) return null
    val commentHeader = packets.next() ?: return null
    if (!commentHeader.startsWith(COMMENTS_MAGIC)) return null
    val fields = parseComments(commentHeader) ?: return null
    return OpusComments(fields, idHeader.size.toLong() + commentHeader.size)
}

// https://www.xiph.org/vorbis/doc/v-comment.html
// Spec 003, REQ-2 REQ-4 REQ-7 NFR-4
private fun parseComments(packet: ByteArray): List<TagField>? {
    val buffer = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
    buffer.position(COMMENTS_MAGIC.length)
    buffer.field() ?: return null
    if (buffer.remaining() < Int.SIZE_BYTES) return null
    val count = buffer.int.toUInt().toLong()
    val names = mutableMapOf<String, String>()
    val comments = mutableMapOf<String, MutableList<String>>()
    var index = 0L
    while (index < count) {
        val field = buffer.field() ?: return null
        index++
        val separator = field.indexOf('='.code.toByte())
        if (separator < 0) continue
        val written = String(field, 0, separator, Charsets.US_ASCII)
        val name = written.uppercase(Locale.ROOT)
        val value = field.utf8From(separator + 1)
        if (value.isNullOrEmpty()) continue
        names.getOrPut(name) { written }
        comments.getOrPut(name) { mutableListOf() }.add(value)
    }
    return comments.map { (name, values) -> TagField(names.getValue(name), values) }
}

internal fun ByteBuffer.field(): ByteArray? {
    if (remaining() < Int.SIZE_BYTES) return null
    val length = int.toUInt().toLong()
    if (length > remaining()) return null
    return ByteArray(length.toInt()).also { get(it) }
}

private fun ByteArray.utf8From(start: Int): String? =
    try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(this, start, size - start)).toString()
    } catch (_: CharacterCodingException) {
        null
    }

// Spec 003, REQ-3 REQ-5 REQ-6
private fun Map<String, List<String>>.toSongTags(): SongTags {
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
        trackGainDb = first("R128_TRACK_GAIN")?.toGainDb(),
        albumGainDb = first("R128_ALBUM_GAIN")?.toGainDb(),
        cover = coverOf(all("METADATA_BLOCK_PICTURE")),
    )
}

private fun String.toNumber(): Int? = takeIf { text -> text.all { it in '0'..'9' } }?.toIntOrNull()

// Spec 003, REQ-9
private fun String.toGainDb(): Double? =
    toIntOrNull()
        ?.takeIf { it in Short.MIN_VALUE..Short.MAX_VALUE }
        ?.let { it / GAIN_STEPS_PER_DB }
