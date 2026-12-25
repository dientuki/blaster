package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.Locale

private const val MAGIC = "fLaC"
private const val BLOCK_HEADER_SIZE = 4
private const val STREAM_INFO = 0
private const val VORBIS_COMMENT = 4
private const val PICTURE = 6
private const val LAST_BLOCK = 0x80
private const val STREAM_INFO_SIZE = 34
private const val SAMPLING_OFFSET = 10
private const val RATE_SHIFT = 44
private const val SAMPLES_MASK = 0xFFFFFFFFFL

private class BlockHeader(val type: Int, val length: Int, val isLast: Boolean)

private class FlacFile(val fields: List<TagField>, val pictures: List<ByteArray>, val headerBytes: Long)

// https://www.rfc-editor.org/rfc/rfc9639
// Spec 013, REQ-2 REQ-3 REQ-5 REQ-9 NFR-1 NFR-4
fun readFlacTags(input: InputStream): SongTags? {
    val file = readFlac(input) ?: return null
    val values = file.fields.associate { it.name.uppercase(Locale.ROOT) to it.values }
    return values.toSongTags(
        cover = frontCover(file.pictures.mapNotNull(::readPicture)),
        trackGainDb = values["REPLAYGAIN_TRACK_GAIN"]?.first()?.toR128GainDb(),
        albumGainDb = values["REPLAYGAIN_ALBUM_GAIN"]?.first()?.toR128GainDb(),
    )
}

// Spec 002, REQ-52
fun readFlacComments(input: InputStream): FileComments? =
    readFlac(input)?.let { FileComments(it.fields, it.headerBytes) }

// Spec 013, REQ-4 REQ-6 NFR-2
fun readFlacDurationMs(channel: FileChannel): Long? {
    val start = id3Size(channel.bytesAt(0, ID3_HEADER_SIZE))
    val head = channel.bytesAt(start, MAGIC.length + BLOCK_HEADER_SIZE + STREAM_INFO_SIZE)
    if (head.size < MAGIC.length + BLOCK_HEADER_SIZE + STREAM_INFO_SIZE || !head.startsWith(MAGIC)) return null
    val block = blockHeader(head.copyOfRange(MAGIC.length, MAGIC.length + BLOCK_HEADER_SIZE))
    if (block.type != STREAM_INFO || block.length != STREAM_INFO_SIZE) return null
    val sampling = ByteBuffer.wrap(head).getLong(MAGIC.length + BLOCK_HEADER_SIZE + SAMPLING_OFFSET)
    val rate = sampling ushr RATE_SHIFT
    val samples = sampling and SAMPLES_MASK
    return if (rate == 0L || samples == 0L) null else samples * 1000 / rate
}

// Spec 013, REQ-6 NFR-2 NFR-3
private fun readFlac(input: InputStream): FlacFile? {
    var start = input.readExactly(MAGIC.length) ?: return null
    var size = 0L
    if (start.startsWith("ID3")) {
        val header = start + (input.readExactly(ID3_HEADER_SIZE - start.size) ?: return null)
        size = id3Size(header)
        input.readExactly((size - ID3_HEADER_SIZE).toInt()) ?: return null
        start = input.readExactly(MAGIC.length) ?: return null
    }
    if (!start.startsWith(MAGIC)) return null
    size += MAGIC.length
    var fields: List<TagField>? = null
    val pictures = mutableListOf<ByteArray>()
    var isFirst = true
    do {
        val block = blockHeader(input.readExactly(BLOCK_HEADER_SIZE) ?: return null)
        if (isFirst && (block.type != STREAM_INFO || block.length != STREAM_INFO_SIZE)) return null
        isFirst = false
        val content = input.readExactly(block.length) ?: return null
        size += BLOCK_HEADER_SIZE + block.length
        when (block.type) {
            VORBIS_COMMENT -> fields = parseComments(content, 0) ?: return null
            PICTURE -> pictures += content
        }
    } while (!block.isLast)
    return FlacFile(fields.orEmpty(), pictures, size)
}

private fun blockHeader(bytes: ByteArray): BlockHeader {
    val word = ByteBuffer.wrap(bytes).int
    val flags = word ushr 24
    return BlockHeader(flags and LAST_BLOCK.inv(), word and 0xFFFFFF, flags and LAST_BLOCK != 0)
}
