package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val PAGE_HEADER_SIZE = 27
private const val SERIAL_OFFSET = 14
private const val SEGMENT_COUNT_OFFSET = 26
private const val POSITION_OFFSET = 6
private const val PRE_SKIP_OFFSET = 10
private const val ID_HEADER_SIZE = 19
private const val HEAD_SIZE = 512
private const val TAIL_SIZE = 128 * 1024
private const val SAMPLES_PER_MILLISECOND = 48

// https://www.rfc-editor.org/rfc/rfc7845
// Spec 006, REQ-5 REQ-6
fun readOpusDurationMs(channel: FileChannel): Long? {
    val head = channel.bytesAt(0, HEAD_SIZE)
    val idHeader = OggPackets(ByteArrayInputStream(head)).next() ?: return null
    if (idHeader.size < ID_HEADER_SIZE || !idHeader.startsWith("OpusHead")) return null
    val preSkip = idHeader.littleEndian().getShort(PRE_SKIP_OFFSET).toInt() and 0xFFFF
    val serial = head.littleEndian().getInt(SERIAL_OFFSET)
    val end = lastPosition(channel.bytesAt(maxOf(0, channel.size() - TAIL_SIZE), TAIL_SIZE), serial) ?: return null
    return (end - preSkip).takeIf { it > 0 }?.let { it / SAMPLES_PER_MILLISECOND }
}

private fun lastPosition(tail: ByteArray, serial: Int): Long? {
    val buffer = tail.littleEndian()
    for (start in tail.size - PAGE_HEADER_SIZE downTo 0) {
        if (!tail.isPageAt(start) || buffer.getInt(start + SERIAL_OFFSET) != serial) continue
        val segments = tail[start + SEGMENT_COUNT_OFFSET].toInt() and 0xFF
        val data = start + PAGE_HEADER_SIZE + segments
        if (data > tail.size) continue
        val length = (data - segments until data).sumOf { tail[it].toInt() and 0xFF }
        if (data + length > tail.size) continue
        val position = buffer.getLong(start + POSITION_OFFSET)
        if (position >= 0) return position
    }
    return null
}

private fun ByteArray.isPageAt(start: Int): Boolean =
    this[start] == 'O'.code.toByte() &&
        this[start + 1] == 'g'.code.toByte() &&
        this[start + 2] == 'g'.code.toByte() &&
        this[start + 3] == 'S'.code.toByte() &&
        this[start + 4] == 0.toByte()

private fun ByteArray.littleEndian(): ByteBuffer = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)

private fun FileChannel.bytesAt(position: Long, size: Int): ByteArray {
    val buffer = ByteBuffer.allocate(size)
    while (buffer.hasRemaining()) {
        if (read(buffer, position + buffer.position()) < 0) break
    }
    return buffer.array().copyOf(buffer.position())
}
