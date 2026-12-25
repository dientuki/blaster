package com.dientuki.blaster.tags

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

private const val CHUNK_SIZE = 64 * 1024

internal fun ByteArray.startsWith(magic: String, at: Int = 0): Boolean =
    size - at >= magic.length && magic.indices.all { this[at + it] == magic[it].code.toByte() }

// Spec 012, NFR-3
internal fun InputStream.readUpTo(size: Int): ByteArray {
    val bytes = ByteArrayOutputStream()
    val chunk = ByteArray(minOf(size, CHUNK_SIZE))
    while (bytes.size() < size) {
        val read = read(chunk, 0, minOf(chunk.size, size - bytes.size()))
        if (read < 0) break
        bytes.write(chunk, 0, read)
    }
    return bytes.toByteArray()
}

internal fun InputStream.readExactly(size: Int): ByteArray? = readUpTo(size).takeIf { it.size == size }

internal fun FileChannel.bytesAt(position: Long, size: Int): ByteArray {
    val buffer = ByteBuffer.allocate(size)
    while (buffer.hasRemaining()) {
        if (read(buffer, position + buffer.position()) < 0) break
    }
    return buffer.array().copyOf(buffer.position())
}
