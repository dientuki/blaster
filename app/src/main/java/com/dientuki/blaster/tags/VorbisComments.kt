package com.dientuki.blaster.tags

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.CharacterCodingException
import java.util.Locale

// https://www.xiph.org/vorbis/doc/v-comment.html
// Spec 003, REQ-2 REQ-4 REQ-7 NFR-4
internal fun parseComments(packet: ByteArray, start: Int): List<TagField>? {
    val buffer = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN)
    buffer.position(start)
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
