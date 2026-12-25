package com.dientuki.blaster.tags

import java.io.InputStream
import java.util.Locale

private const val USER_TEXT = "TXXX"
private const val USER_URL = "WXXX"
private const val COMMENT = "COMM"
private const val PICTURE = "APIC"
private const val FILE_ID = "UFID"
private const val GENRE = "TCON"
private const val LANGUAGE_SIZE = 3
private const val MUSICBRAINZ_OWNER = "http://musicbrainz.org"

// Spec 012, REQ-10
private const val REPLAY_GAIN_ABOVE_R128_DB = 5.0

private val userDefined = setOf(USER_TEXT, USER_URL, COMMENT)

private val numberPairs = mapOf(
    "TRCK" to ("TRACKNUMBER" to "TRACKTOTAL"),
    "TPOS" to ("DISCNUMBER" to "DISCTOTAL"),
)

// Spec 012, REQ-11
private val frameNames = mapOf(
    "TIT1" to "GROUPING",
    "TIT2" to "TITLE",
    "TIT3" to "SUBTITLE",
    "TPE1" to "ARTIST",
    "TPE2" to "ALBUMARTIST",
    "TPE3" to "CONDUCTOR",
    "TPE4" to "REMIXER",
    "TALB" to "ALBUM",
    "TYER" to "DATE",
    "TDRC" to "DATE",
    GENRE to "GENRE",
    "TCMP" to "COMPILATION",
    "TCOM" to "COMPOSER",
    "TEXT" to "LYRICIST",
    "TPUB" to "LABEL",
    "TSRC" to "ISRC",
    "TBPM" to "BPM",
    "TCOP" to "COPYRIGHT",
    "TENC" to "ENCODEDBY",
    "TLAN" to "LANGUAGE",
    "TMED" to "MEDIA",
    "TSOT" to "TITLESORT",
    "TSOP" to "ARTISTSORT",
    "TSOA" to "ALBUMSORT",
    "TSO2" to "ALBUMARTISTSORT",
)

private val userTextNames = mapOf(
    "MusicBrainz Album Id" to "MUSICBRAINZ_ALBUMID",
    "MusicBrainz Release Group Id" to "MUSICBRAINZ_RELEASEGROUPID",
    "MusicBrainz Artist Id" to "MUSICBRAINZ_ARTISTID",
    "MusicBrainz Album Artist Id" to "MUSICBRAINZ_ALBUMARTISTID",
    "MusicBrainz Release Track Id" to "MUSICBRAINZ_RELEASETRACKID",
)

private val replayGain = Regex("""\s*([+-]?\d+(\.\d+)?)\s*(dB)?\s*""", RegexOption.IGNORE_CASE)

private class Entry(val frame: String, val name: String, val values: List<String>)

private class Mp3File(val frames: List<Id3Frame>, val headerBytes: Long)

// Spec 012, REQ-2 REQ-4 REQ-5 REQ-10 NFR-1 NFR-3
fun readMp3Tags(input: InputStream): SongTags? {
    val file = readMp3(input) ?: return null
    val values = fieldsOf(file.frames).associate { it.name.uppercase(Locale.ROOT) to it.values }
    return values.toSongTags(
        cover = frontCover(file.frames.filter { it.id == PICTURE }.mapNotNull(::pictureOf)),
        trackGainDb = values["REPLAYGAIN_TRACK_GAIN"]?.first()?.toR128GainDb(),
        albumGainDb = values["REPLAYGAIN_ALBUM_GAIN"]?.first()?.toR128GainDb(),
    )
}

// Spec 012, REQ-11
fun readMp3Comments(input: InputStream): FileComments? =
    readMp3(input)?.let { FileComments(fieldsOf(it.frames), it.headerBytes) }

// Spec 012, REQ-7 NFR-3
private fun readMp3(input: InputStream): Mp3File? {
    val tag = readId3(input) ?: return null
    val audio = findAudio(tag.audio) ?: return null
    return Mp3File(tag.frames, tag.size + audio)
}

// Spec 012, REQ-3
private fun fieldsOf(frames: List<Id3Frame>): List<TagField> =
    frames.flatMap(::entriesOf)
        .filter { it.values.isNotEmpty() }
        .groupBy { it.name.uppercase(Locale.ROOT) }
        .values
        .map { entries ->
            val winner = entries.firstOrNull { it.frame !in userDefined } ?: entries.first()
            TagField(winner.name, entries.filter { it.frame == winner.frame }.flatMap { it.values })
        }

private fun entriesOf(frame: Id3Frame): List<Entry> {
    val id = frame.id
    val encoding = frame.content.firstOrNull()?.toInt() ?: return emptyList()
    val strings = Id3Strings(frame.content, encoding, 1)
    fun entry(name: String, values: List<String>) = listOf(Entry(id, name, values))
    return when {
        id == USER_TEXT -> {
            val description = strings.next() ?: return emptyList()
            entry(userTextNames[description] ?: description.ifEmpty { id }, strings.all())
        }
        id == USER_URL -> {
            val description = strings.next() ?: return emptyList()
            entry(description.ifEmpty { id }, listOf(strings.latin1()).filter { it.isNotEmpty() })
        }
        id == COMMENT -> {
            strings.skip(LANGUAGE_SIZE)
            val description = strings.next() ?: return emptyList()
            entry(description.ifEmpty { "COMMENT" }, strings.all())
        }
        id == FILE_ID -> fileId(Id3Strings(frame.content, encoding, 0))
        id == GENRE -> entry(frameNames.getValue(id), strings.all().flatMap(::genresOf))
        id in numberPairs -> {
            val (number, total) = numberPairs.getValue(id)
            val value = strings.all().firstOrNull() ?: return emptyList()
            entry(number, listOf(value.substringBefore('/')).filter { it.isNotEmpty() }) +
                entry(total, listOf(value.substringAfter('/', "")).filter { it.isNotEmpty() })
        }
        id.startsWith('T') -> entry(frameNames[id] ?: id, strings.all())
        id.startsWith('W') -> entry(id, listOf(Id3Strings(frame.content, encoding, 0).latin1()))
        else -> emptyList()
    }
}

private fun fileId(strings: Id3Strings): List<Entry> {
    val owner = strings.latin1()
    return if (owner == MUSICBRAINZ_OWNER) {
        listOf(Entry(FILE_ID, "MUSICBRAINZ_TRACKID", listOf(String(strings.rest(), Charsets.US_ASCII))))
    } else {
        listOf(Entry(FILE_ID, FILE_ID, listOf(owner)))
    }
}

// Spec 012, REQ-5 NFR-4
private fun pictureOf(frame: Id3Frame): Picture? {
    val encoding = frame.content.firstOrNull()?.toInt() ?: return null
    val strings = Id3Strings(frame.content, encoding, 1)
    val mimeType = strings.latin1()
    if (mimeType == LINK_MIME_TYPE) return null
    val type = strings.byte() ?: return null
    strings.next() ?: return null
    val image = strings.rest().takeIf { it.isNotEmpty() } ?: return null
    return Picture(type, Cover(mimeType, image))
}

private fun String.toR128GainDb(): Double? =
    replayGain.matchEntire(this)?.let { it.groupValues[1].toDouble() - REPLAY_GAIN_ABOVE_R128_DB }
