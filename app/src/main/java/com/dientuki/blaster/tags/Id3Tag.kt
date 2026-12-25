package com.dientuki.blaster.tags

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

internal const val ID3_HEADER_SIZE = 10

private const val FRAME_HEADER_SIZE = 10
private const val UNSYNCHRONISATION_FLAG = 0x80
private const val EXTENDED_HEADER_FLAG = 0x40
private const val FOOTER_FLAG = 0x10
private const val VERSION_3 = 3
private const val VERSION_4 = 4

private const val V3_COMPRESSED_OR_ENCRYPTED = 0xC0
private const val V3_GROUPED = 0x20
private const val V4_GROUPED = 0x40
private const val V4_COMPRESSED_OR_ENCRYPTED = 0x0C
private const val V4_UNSYNCHRONISED = 0x02
private const val V4_LENGTH_INDICATOR = 0x01

private const val LATIN_1 = 0
private const val UTF_16 = 1
private const val UTF_16_BIG_ENDIAN = 2
private const val UTF_8 = 3

internal class Id3Frame(val id: String, val content: ByteArray)

internal class Id3Tag(val frames: List<Id3Frame>, val size: Long, val audio: ByteArray)

// https://id3.org/id3v2.4.0-structure
internal fun id3Size(header: ByteArray): Long {
    if (header.size < ID3_HEADER_SIZE || !header.startsWith("ID3")) return 0
    val footer = if (header[3].toInt() == VERSION_4 && header[5].toInt() and FOOTER_FLAG != 0) ID3_HEADER_SIZE else 0
    return ID3_HEADER_SIZE.toLong() + header.syncsafeAt(6) + footer
}

// https://id3.org/id3v2.3.0
// Spec 012, REQ-2 REQ-7 NFR-2 NFR-3
internal fun readId3(input: InputStream): Id3Tag? {
    val header = input.readUpTo(ID3_HEADER_SIZE)
    val size = id3Size(header)
    if (size == 0L) return Id3Tag(emptyList(), 0, header + input.readUpTo(AUDIO_WINDOW - header.size))
    val body = input.readExactly((size - ID3_HEADER_SIZE).toInt()) ?: return null
    val version = header[3].toInt()
    val frames = if (version == VERSION_3 || version == VERSION_4) {
        framesOf(body.copyOf(header.syncsafeAt(6)), version, header[5].toInt()) ?: return null
    } else {
        emptyList()
    }
    return Id3Tag(frames, size, input.readUpTo(AUDIO_WINDOW))
}

private fun framesOf(body: ByteArray, version: Int, tagFlags: Int): List<Id3Frame>? {
    val unsynchronised = tagFlags and UNSYNCHRONISATION_FLAG != 0
    val data = if (version == VERSION_3 && unsynchronised) body.resynchronised() else body
    var start = 0
    if (tagFlags and EXTENDED_HEADER_FLAG != 0) {
        if (data.size < Int.SIZE_BYTES) return null
        val extended = if (version == VERSION_3) Int.SIZE_BYTES + data.intAt(0).toLong() else data.syncsafeAt(0).toLong()
        if (extended < 0 || extended > data.size) return null
        start = extended.toInt()
    }
    val frames = mutableListOf<Id3Frame>()
    while (data.hasFrameIdAt(start)) {
        val size = if (version == VERSION_3) data.intAt(start + 4) else data.v4SizeAt(start)
        if (size < 0 || size > data.size - start - FRAME_HEADER_SIZE) return null
        val end = start + FRAME_HEADER_SIZE + size
        val content = data.copyOfRange(start + FRAME_HEADER_SIZE, end)
        val flags = data[start + 9].toInt()
        val plain = if (version == VERSION_3) content.v3Content(flags) else content.v4Content(flags, unsynchronised)
        if (plain != null) frames += Id3Frame(String(data, start, 4, Charsets.US_ASCII), plain)
        start = end
    }
    return frames
}

private fun ByteArray.hasFrameIdAt(start: Int): Boolean =
    start + FRAME_HEADER_SIZE <= size &&
        (start until start + 4).all { this[it].toInt().toChar().let { id -> id in 'A'..'Z' || id in '0'..'9' } }

private fun ByteArray.intAt(start: Int): Int = ByteBuffer.wrap(this, start, Int.SIZE_BYTES).int

internal fun ByteArray.syncsafeAt(start: Int): Int =
    (start until start + 4).fold(0) { total, index -> total shl 7 or (this[index].toInt() and 0x7F) }

// Spec 012, NFR-3
private fun ByteArray.v4SizeAt(start: Int): Int {
    val syncsafe = syncsafeAt(start + 4)
    val plain = intAt(start + 4)
    val isSyncsafe = (start + 4 until start + 8).all { this[it] >= 0 }
    val content = start.toLong() + FRAME_HEADER_SIZE
    return when {
        isSyncsafe && leadsOn(content + syncsafe) -> syncsafe
        plain >= 0 && leadsOn(content + plain) -> plain
        else -> syncsafe
    }
}

private fun ByteArray.leadsOn(end: Long): Boolean {
    if (end < 0 || end > size) return false
    val next = end.toInt()
    return hasFrameIdAt(next) || (next until minOf(size, next + FRAME_HEADER_SIZE)).all { this[it] == 0.toByte() }
}

private fun ByteArray.v3Content(flags: Int): ByteArray? = when {
    flags and V3_COMPRESSED_OR_ENCRYPTED != 0 -> null
    flags and V3_GROUPED != 0 -> from(1)
    else -> this
}

private fun ByteArray.v4Content(flags: Int, allUnsynchronised: Boolean): ByteArray? {
    if (flags and V4_COMPRESSED_OR_ENCRYPTED != 0) return null
    val grouping = if (flags and V4_GROUPED != 0) 1 else 0
    val indicator = if (flags and V4_LENGTH_INDICATOR != 0) Int.SIZE_BYTES else 0
    val data = from(grouping + indicator)
    return if (allUnsynchronised || flags and V4_UNSYNCHRONISED != 0) data.resynchronised() else data
}

internal fun ByteArray.from(start: Int): ByteArray = copyOfRange(minOf(start, size), size)

private fun ByteArray.resynchronised(): ByteArray {
    val bytes = ByteArrayOutputStream(size)
    forEachIndexed { index, byte ->
        if (byte != 0.toByte() || index == 0 || this[index - 1] != 0xFF.toByte()) bytes.write(byte.toInt())
    }
    return bytes.toByteArray()
}

// Spec 012, REQ-2 REQ-3 NFR-4
internal class Id3Strings(private val content: ByteArray, private val encoding: Int, private var position: Int) {
    private var order: Charset = Charsets.UTF_16LE

    val hasNext: Boolean get() = position < content.size

    fun next(): String? {
        val width = if (encoding == UTF_16 || encoding == UTF_16_BIG_ENDIAN) 2 else 1
        var start = minOf(position, content.size)
        var end = start
        while (end + width <= content.size && (end until end + width).any { content[it] != 0.toByte() }) end += width
        if (end + width > content.size) end = content.size
        position = end + width
        if (encoding == UTF_16 && end - start >= 2) {
            val mark = content[start].toInt() and 0xFF to (content[start + 1].toInt() and 0xFF)
            if (mark == 0xFF to 0xFE || mark == 0xFE to 0xFF) {
                order = if (mark.first == 0xFF) Charsets.UTF_16LE else Charsets.UTF_16BE
                start += 2
            }
        }
        val charset = when (encoding) {
            LATIN_1 -> Charsets.ISO_8859_1
            UTF_16 -> order
            UTF_16_BIG_ENDIAN -> Charsets.UTF_16BE
            UTF_8 -> Charsets.UTF_8
            else -> return null
        }
        return try {
            charset.newDecoder().decode(ByteBuffer.wrap(content, start, end - start)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    fun byte(): Int? = content.getOrNull(position)?.also { position++ }?.let { it.toInt() and 0xFF }

    fun skip(bytes: Int) {
        position += bytes
    }

    fun latin1(): String {
        val start = minOf(position, content.size)
        var end = start
        while (end < content.size && content[end] != 0.toByte()) end++
        position = end + 1
        return String(content, start, end - start, Charsets.ISO_8859_1)
    }

    fun rest(): ByteArray = content.from(position)

    fun all(): List<String> = buildList {
        while (hasNext) next()?.takeIf { it.isNotEmpty() }?.let(::add)
    }
}
