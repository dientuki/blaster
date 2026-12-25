package com.dientuki.blaster.tags

import java.nio.ByteBuffer
import java.util.Base64

private const val FRONT_COVER = 3
internal const val LINK_MIME_TYPE = "-->"
private const val DIMENSION_FIELDS = 4

// Spec 003, REQ-8 NFR-4
internal fun coverOf(blocks: List<String>): Cover? = frontCover(blocks.mapNotNull(::readEncodedPicture))

internal fun frontCover(pictures: List<Picture>): Cover? =
    (pictures.firstOrNull { it.type == FRONT_COVER } ?: pictures.firstOrNull())?.cover

internal class Picture(val type: Int, val cover: Cover)

private fun readEncodedPicture(block: String): Picture? =
    try {
        readPicture(Base64.getDecoder().decode(block))
    } catch (_: IllegalArgumentException) {
        null
    }

// https://www.rfc-editor.org/rfc/rfc9639#section-8.8
internal fun readPicture(bytes: ByteArray): Picture? {
    val buffer = ByteBuffer.wrap(bytes)
    if (buffer.remaining() < Int.SIZE_BYTES) return null
    val type = buffer.int
    val mimeType = buffer.field()?.toString(Charsets.US_ASCII) ?: return null
    if (mimeType == LINK_MIME_TYPE) return null
    buffer.field() ?: return null
    if (buffer.remaining() < DIMENSION_FIELDS * Int.SIZE_BYTES) return null
    buffer.position(buffer.position() + DIMENSION_FIELDS * Int.SIZE_BYTES)
    val image = buffer.field()?.takeIf { it.isNotEmpty() } ?: return null
    return Picture(type, Cover(mimeType, image))
}
