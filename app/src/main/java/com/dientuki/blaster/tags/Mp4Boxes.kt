package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

private const val HEADER_SIZE = 8
private const val LARGE_SIZE = 8
private const val SIZE_IS_LARGE = 1L
private const val SIZE_TO_END = 0L

internal class Mp4Box(val type: String, val content: ByteArray)

internal class Mp4Header(val type: String, val headerSize: Int, val contentSize: Long)

internal class Moov(val content: ByteArray, val headerBytes: Long)

internal class ChannelStream(private val channel: FileChannel) : InputStream() {
    private var position = 0L

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) < 0) -1 else single[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int =
        channel.read(ByteBuffer.wrap(b, off, len), position).also { if (it > 0) position += it }

    override fun skip(n: Long): Long {
        val skipped = n.coerceIn(0, maxOf(0, channel.size() - position))
        position += skipped
        return skipped
    }
}

// https://developer.apple.com/documentation/quicktime-file-format/atoms
// Spec 014, NFR-2 NFR-3
internal fun InputStream.nextBox(): Mp4Header? {
    val header = readExactly(HEADER_SIZE) ?: return null
    val size = ByteBuffer.wrap(header).int.toUInt().toLong()
    val type = String(header, 4, 4, Charsets.ISO_8859_1)
    return when (size) {
        SIZE_TO_END -> Mp4Header(type, HEADER_SIZE, Long.MAX_VALUE)
        SIZE_IS_LARGE -> {
            val large = ByteBuffer.wrap(readExactly(LARGE_SIZE) ?: return null).long
            val content = large - HEADER_SIZE - LARGE_SIZE
            if (content < 0) null else Mp4Header(type, HEADER_SIZE + LARGE_SIZE, content)
        }
        else -> if (size < HEADER_SIZE) null else Mp4Header(type, HEADER_SIZE, size - HEADER_SIZE)
    }
}

internal fun InputStream.boxContent(header: Mp4Header): ByteArray? = when {
    header.contentSize == Long.MAX_VALUE -> readUpTo(Int.MAX_VALUE)
    header.contentSize > Int.MAX_VALUE -> null
    else -> readExactly(header.contentSize.toInt())
}

internal fun InputStream.skipBox(header: Mp4Header): Boolean {
    var left = header.contentSize
    while (left > 0) {
        val skipped = skip(left)
        if (skipped > 0) {
            left -= skipped
        } else {
            if (read() < 0) return false
            left--
        }
    }
    return true
}

internal fun InputStream.readMoov(): Moov? {
    var passed = 0L
    while (true) {
        val header = nextBox() ?: return null
        if (header.type == "moov") {
            val content = boxContent(header) ?: return null
            return Moov(content, passed + header.headerSize + content.size)
        }
        if (header.type != "mdat") passed += header.headerSize + header.contentSize.coerceAtMost(Int.MAX_VALUE.toLong())
        if (!skipBox(header)) return null
    }
}

internal fun ByteArray.boxes(from: Int = 0): List<Mp4Box>? {
    val boxes = mutableListOf<Mp4Box>()
    var start = from
    while (size - start >= HEADER_SIZE) {
        val buffer = ByteBuffer.wrap(this, start, size - start)
        var length = buffer.int.toUInt().toLong()
        val type = String(this, start + 4, 4, Charsets.ISO_8859_1)
        var headerSize = HEADER_SIZE
        if (length == SIZE_IS_LARGE) {
            if (size - start < HEADER_SIZE + LARGE_SIZE) return null
            length = buffer.getLong(start + HEADER_SIZE)
            headerSize += LARGE_SIZE
        } else if (length == SIZE_TO_END) {
            length = (size - start).toLong()
        }
        if (length < headerSize || length > size - start) return null
        val end = start + length.toInt()
        boxes += Mp4Box(type, copyOfRange(start + headerSize, end))
        start = end
    }
    return boxes
}

internal fun ByteArray.box(vararg path: String): ByteArray? =
    path.fold(this as ByteArray?) { content, type -> content?.boxes()?.firstOrNull { it.type == type }?.content }

internal fun ByteArray.uint(at: Int): Long? =
    if (at < 0 || size - at < Int.SIZE_BYTES) null else ByteBuffer.wrap(this).getInt(at).toUInt().toLong()

internal fun ByteArray.long(at: Int): Long? =
    if (at < 0 || size - at < Long.SIZE_BYTES) null else ByteBuffer.wrap(this).getLong(at)
