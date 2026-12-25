package com.dientuki.blaster.tags

import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val HEADER_SIZE = 27
private const val SERIAL_OFFSET = 14
private const val SEGMENT_COUNT_OFFSET = 26
private const val FULL_SEGMENT = 255

// https://www.rfc-editor.org/rfc/rfc3533
internal class OggPackets(private val input: InputStream) {
    private var serial: List<Byte>? = null
    private var lacing = ByteArray(0)
    private var data = ByteArray(0)
    private var segment = 0
    private var offset = 0

    // Spec 003, NFR-2 NFR-3
    fun next(): ByteArray? {
        val packet = ByteArrayOutputStream()
        while (true) {
            while (segment == lacing.size) {
                if (!readPage()) return null
            }
            val length = lacing[segment++].toInt() and 0xFF
            packet.write(data, offset, length)
            offset += length
            if (length < FULL_SEGMENT) return packet.toByteArray()
        }
    }

    private fun readPage(): Boolean {
        val header = input.readExactly(HEADER_SIZE) ?: return false
        if (!header.startsWith("OggS") || header[4] != 0.toByte()) return false
        val pageSerial = header.copyOfRange(SERIAL_OFFSET, SERIAL_OFFSET + 4).toList()
        if (serial != null && serial != pageSerial) return false
        serial = pageSerial
        lacing = input.readExactly(header[SEGMENT_COUNT_OFFSET].toInt() and 0xFF) ?: return false
        data = input.readExactly(lacing.sumOf { it.toInt() and 0xFF }) ?: return false
        segment = 0
        offset = 0
        return true
    }
}
