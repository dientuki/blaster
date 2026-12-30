package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val PAGE_HEADER_SIZE = 27
private const val CAPTURE_SIZE = 5
private const val SERIAL_OFFSET = 14
private const val FLAGS_OFFSET = 5
private const val CONTINUED_PACKET = 1
private const val END_OF_STREAM = 4
private const val FULL_SEGMENT = 255
private const val SEGMENT_COUNT_OFFSET = 26
private const val POSITION_OFFSET = 6
private const val PRE_SKIP_OFFSET = 10
private const val ID_HEADER_SIZE = 19
private const val HEAD_SIZE = 512
const val OPUS_TAIL_SIZE = 128 * 1024
private const val SAMPLES_PER_MILLISECOND = 48

// https://www.rfc-editor.org/rfc/rfc7845
// Spec 006, REQ-5 REQ-6
fun readOpusDurationMs(channel: FileChannel): Long? {
    val head = channel.bytesAt(0, HEAD_SIZE)
    val idHeader = OggPackets(ByteArrayInputStream(head)).next() ?: return null
    if (idHeader.size < ID_HEADER_SIZE || !idHeader.startsWith("OpusHead")) return null
    val preSkip = idHeader.littleEndian().getShort(PRE_SKIP_OFFSET).toInt() and 0xFFFF
    val serial = head.littleEndian().getInt(SERIAL_OFFSET)
    val end = lastPosition(channel.bytesAt(maxOf(0, channel.size() - OPUS_TAIL_SIZE), OPUS_TAIL_SIZE), serial) ?: return null
    return (end - preSkip).takeIf { it > 0 }?.let { it / SAMPLES_PER_MILLISECOND }
}

// Spec 004, NFR-5
fun endsMidPage(channel: FileChannel): Boolean {
    val tail = channel.bytesAt(maxOf(0, channel.size() - OPUS_TAIL_SIZE), OPUS_TAIL_SIZE)
    val last = (tail.size - CAPTURE_SIZE downTo 0).firstOrNull { tail.isPageAt(it) } ?: return true
    return pageAt(tail, last) == null
}

private fun lastPosition(tail: ByteArray, serial: Int): Long? =
    pagesFromEnd(tail).firstOrNull { it.serial == serial && it.position >= 0 }?.position

// https://www.rfc-editor.org/rfc/rfc6716#section-3.1
// Spec 020, REQ-1 REQ-2 REQ-3 NFR-4
fun readOpusFiller(tail: ByteArray): Int? {
    val last = pagesFromEnd(tail).firstOrNull() ?: return null
    if (last.flags and END_OF_STREAM == 0) return null
    val before = pagesFromEnd(tail).firstOrNull { it.end == last.start && it.serial == last.serial } ?: return null
    if (before.position < 0) return null
    val samples = last.packetsAfter(before)?.sumOf(::samplesOf) ?: return null
    val filler = before.position + samples - last.position
    return filler.takeIf { it >= 0 && it < samples }?.toInt()
}

private class Page(private val tail: ByteArray, val start: Int, private val data: Int, val end: Int) {
    private val header = tail.littleEndian()
    val flags = tail[start + FLAGS_OFFSET].toInt()
    val serial = header.getInt(start + SERIAL_OFFSET)
    val position = header.getLong(start + POSITION_OFFSET)
    private val lacing get() = tail.copyOfRange(start + PAGE_HEADER_SIZE, data).map { it.toInt() and 0xFF }

    fun packetsAfter(before: Page): List<ByteArray>? {
        var packet = if (flags and CONTINUED_PACKET == 0) ByteArray(0) else before.openPacket() ?: return null
        val packets = mutableListOf<ByteArray>()
        var offset = data
        for (length in lacing) {
            packet += tail.copyOfRange(offset, offset + length)
            offset += length
            if (length < FULL_SEGMENT) {
                packets += packet
                packet = ByteArray(0)
            }
        }
        return packets.takeIf { packet.isEmpty() }
    }

    private fun openPacket(): ByteArray? {
        val lengths = lacing
        if (lengths.lastOrNull() != FULL_SEGMENT) return null
        val closed = lengths.indexOfLast { it < FULL_SEGMENT }
        if (closed < 0 && flags and CONTINUED_PACKET != 0) return null
        return tail.copyOfRange(data + lengths.take(closed + 1).sum(), end)
    }
}

private fun pagesFromEnd(tail: ByteArray): Sequence<Page> =
    (tail.size - PAGE_HEADER_SIZE downTo 0).asSequence().mapNotNull { pageAt(tail, it) }

private fun pageAt(tail: ByteArray, start: Int): Page? {
    if (!tail.isPageAt(start) || start + PAGE_HEADER_SIZE > tail.size) return null
    val segments = tail[start + SEGMENT_COUNT_OFFSET].toInt() and 0xFF
    val data = start + PAGE_HEADER_SIZE + segments
    if (data > tail.size) return null
    val end = data + (data - segments until data).sumOf { tail[it].toInt() and 0xFF }
    return if (end > tail.size) null else Page(tail, start, data, end)
}

private fun samplesOf(packet: ByteArray): Int {
    val toc = packet.firstOrNull()?.toInt()?.and(0xFF) ?: return 0
    val config = toc shr 3
    val frameSize = when {
        config < 12 -> intArrayOf(480, 960, 1920, 2880)[config and 3]
        config < 16 -> intArrayOf(480, 960)[config and 1]
        else -> intArrayOf(120, 240, 480, 960)[config and 3]
    }
    val frames = when (toc and 3) {
        0 -> 1
        3 -> packet.getOrNull(1)?.toInt()?.and(63) ?: 0
        else -> 2
    }
    return frameSize * frames
}

private fun ByteArray.isPageAt(start: Int): Boolean =
    this[start] == 'O'.code.toByte() &&
        this[start + 1] == 'g'.code.toByte() &&
        this[start + 2] == 'g'.code.toByte() &&
        this[start + 3] == 'S'.code.toByte() &&
        this[start + 4] == 0.toByte()

private fun ByteArray.littleEndian(): ByteBuffer = ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
