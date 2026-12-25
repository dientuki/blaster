package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException

private const val FREEFORM = "----"
private const val COVER = "covr"
private const val NUMBERED_GENRE = "gnre"
private const val DATA_HEADER_SIZE = 8
private const val FULL_BOX_SIZE = 4

private const val IMPLICIT = 0
private const val UTF_8 = 1
private const val UTF_16 = 2
private const val JPEG = 13
private const val PNG = 14
private const val INTEGER = 21

private val numberPairs = mapOf(
    "trkn" to ("TRACKNUMBER" to "TRACKTOTAL"),
    "disk" to ("DISCNUMBER" to "DISCTOTAL"),
)

private val numberAtoms = setOf("cpil", "tmpo")

// Spec 014, REQ-3 REQ-7 REQ-12
private val atomNames = mapOf(
    "©nam" to "TITLE",
    "©ART" to "ARTIST",
    "aART" to "ALBUMARTIST",
    "©alb" to "ALBUM",
    "©day" to "DATE",
    "©gen" to "GENRE",
    "cpil" to "COMPILATION",
    "©wrt" to "COMPOSER",
    "©grp" to "GROUPING",
    "©cmt" to "COMMENT",
    "©lyr" to "LYRICS",
    "©too" to "ENCODEDBY",
    "cprt" to "COPYRIGHT",
    "tmpo" to "BPM",
    "sonm" to "TITLESORT",
    "soar" to "ARTISTSORT",
    "soal" to "ALBUMSORT",
    "soaa" to "ALBUMARTISTSORT",
    "soco" to "COMPOSERSORT",
)

private val freeformNames = musicBrainzNames + ("MusicBrainz Track Id" to "MUSICBRAINZ_TRACKID")

private class Data(val type: Int, val payload: ByteArray)

private class M4aFile(val items: List<Mp4Box>, val headerBytes: Long)

// https://developer.apple.com/documentation/quicktime-file-format/metadata_atoms_and_types
// Spec 014, REQ-3 REQ-4 REQ-5 REQ-6 REQ-8 REQ-11 NFR-1 NFR-3
fun readM4aTags(input: InputStream): SongTags? {
    val file = readM4a(input) ?: return null
    val values = fieldsOf(file.items.flatMap(::entriesOf)).byName()
    return values.toSongTags(
        cover = coverOf(file.items),
        trackGainDb = values["REPLAYGAIN_TRACK_GAIN"]?.first()?.toR128GainDb(),
        albumGainDb = values["REPLAYGAIN_ALBUM_GAIN"]?.first()?.toR128GainDb(),
    )
}

// Spec 002, REQ-52
fun readM4aComments(input: InputStream): FileComments? =
    readM4a(input)?.let { FileComments(fieldsOf(it.items.flatMap(::entriesOf)), it.headerBytes) }

private fun readM4a(input: InputStream): M4aFile? {
    val moov = input.readMoov() ?: return null
    moov.content.sampleEntry() ?: return null
    val meta = moov.content.box("udta", "meta")
    val items = meta?.boxes(if (meta.startsWith("hdlr", 4)) 0 else FULL_BOX_SIZE)
        ?.firstOrNull { it.type == "ilst" }?.content?.boxes()
    return M4aFile(items.orEmpty(), moov.headerBytes)
}

private fun dataOf(item: Mp4Box): List<Data> =
    item.content.boxes().orEmpty()
        .filter { it.type == "data" && it.content.size >= DATA_HEADER_SIZE }
        .map { Data(ByteBuffer.wrap(it.content).int and 0xFFFFFF, it.content.copyOfRange(DATA_HEADER_SIZE, it.content.size)) }

private fun entriesOf(item: Mp4Box): List<TagEntry> {
    val atom = item.type
    if (atom == COVER) return emptyList()
    val data = dataOf(item)
    fun entry(name: String, values: List<String>) = listOf(TagEntry(atom, name, values, atom == FREEFORM))
    return when {
        atom == FREEFORM -> {
            val name = freeformName(item) ?: return emptyList()
            entry(freeformNames[name] ?: name, data.mapNotNull { textOf(it) })
        }
        atom == NUMBERED_GENRE -> {
            val payload = data.firstOrNull()?.payload ?: return emptyList()
            entry("GENRE", listOfNotNull(numberAt(payload, 0).firstOrNull()?.let { genreNumbered(it.toInt()) }))
        }
        atom in numberPairs -> {
            val (number, total) = numberPairs.getValue(atom)
            val payload = data.firstOrNull()?.payload ?: return emptyList()
            entry(number, numberAt(payload, 2)) + entry(total, numberAt(payload, 4))
        }
        else -> entry(
            atomNames[atom] ?: atom,
            data.mapNotNull { textOf(it) ?: if (atom in numberAtoms) integerOf(it) else null },
        )
    }
}

private fun freeformName(item: Mp4Box): String? {
    val name = item.content.boxes()?.firstOrNull { it.type == "name" }?.content ?: return null
    if (name.size <= FULL_BOX_SIZE) return null
    return String(name, FULL_BOX_SIZE, name.size - FULL_BOX_SIZE, Charsets.UTF_8)
}

// Spec 014, NFR-4
private fun textOf(data: Data): String? {
    val charset = when (data.type) {
        UTF_8 -> Charsets.UTF_8
        UTF_16 -> Charsets.UTF_16BE
        else -> return null
    }
    return try {
        charset.newDecoder().decode(ByteBuffer.wrap(data.payload)).toString().ifEmpty { null }
    } catch (_: CharacterCodingException) {
        null
    }
}

private fun integerOf(data: Data): String? {
    if (data.type != INTEGER && data.type != IMPLICIT) return null
    if (data.payload.isEmpty() || data.payload.size > Long.SIZE_BYTES) return null
    return data.payload.fold(0L) { value, byte -> value * 256 + (byte.toInt() and 0xFF) }.toString()
}

private fun numberAt(payload: ByteArray, at: Int): List<String> {
    if (payload.size < at + 2) return emptyList()
    val number = (payload[at].toInt() and 0xFF) * 256 + (payload[at + 1].toInt() and 0xFF)
    return if (number == 0) emptyList() else listOf(number.toString())
}

// Spec 014, REQ-6 NFR-4
private fun coverOf(items: List<Mp4Box>): Cover? =
    items.filter { it.type == COVER }.flatMap(::dataOf).firstNotNullOfOrNull { data ->
        val mimeType = mimeTypeOf(data)
        if (mimeType == null || data.payload.isEmpty()) null else Cover(mimeType, data.payload)
    }

private fun mimeTypeOf(data: Data): String? = when {
    data.type == JPEG -> "image/jpeg"
    data.type == PNG -> "image/png"
    data.type != IMPLICIT -> null
    data.payload.startsWith("PNG", 1) -> "image/png"
    data.payload.size > 1 && data.payload[0] == 0xFF.toByte() && data.payload[1] == 0xD8.toByte() -> "image/jpeg"
    else -> null
}
