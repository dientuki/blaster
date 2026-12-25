package com.dientuki.blaster.tags

import java.io.InputStream
import java.util.Locale

private const val ID_HEADER_SIZE = 19
private const val COMMENTS_MAGIC = "OpusTags"
private const val GAIN_STEPS_PER_DB = 256.0

// https://www.rfc-editor.org/rfc/rfc7845
// Spec 003, REQ-1 NFR-3
fun readOpusTags(input: InputStream): SongTags? {
    val fields = readComments(input)?.fields ?: return null
    val values = fields.associate { it.name.uppercase(Locale.ROOT) to it.values }
    return values.toSongTags(
        cover = coverOf(values["METADATA_BLOCK_PICTURE"].orEmpty()),
        trackGainDb = values["R128_TRACK_GAIN"]?.first()?.toGainDb(),
        albumGainDb = values["R128_ALBUM_GAIN"]?.first()?.toGainDb(),
    )
}

// Spec 002, REQ-52
fun readOpusComments(input: InputStream): FileComments? = readComments(input)

private fun readComments(input: InputStream): FileComments? {
    val packets = OggPackets(input)
    val idHeader = packets.next() ?: return null
    if (idHeader.size < ID_HEADER_SIZE || !idHeader.startsWith("OpusHead")) return null
    val commentHeader = packets.next() ?: return null
    if (!commentHeader.startsWith(COMMENTS_MAGIC)) return null
    val fields = parseComments(commentHeader, COMMENTS_MAGIC.length) ?: return null
    return FileComments(fields, idHeader.size.toLong() + commentHeader.size)
}

// Spec 003, REQ-9
private fun String.toGainDb(): Double? =
    toIntOrNull()
        ?.takeIf { it in Short.MIN_VALUE..Short.MAX_VALUE }
        ?.let { it / GAIN_STEPS_PER_DB }
