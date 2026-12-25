package com.dientuki.blaster.tags

import java.io.InputStream
import java.nio.channels.FileChannel

private const val SOUND = "soun"
private const val SAMPLE_ENTRIES_OFFSET = 8
private const val AUDIO_ENTRY_SIZE = 28
private const val QT_VERSION_1_EXTRA = 16
private const val QT_VERSION_2_EXTRA = 36
private const val ES_DESCRIPTOR = 0x03
private const val DECODER_CONFIG = 0x04
private const val STREAM_DEPENDENCE = 0x80
private const val URL_FLAG = 0x40
private const val OCR_FLAG = 0x20

private const val DATA_OFFSET = 0x1L
private const val FIRST_SAMPLE_FLAGS = 0x4L
private const val SAMPLE_DURATION = 0x100L
private const val SAMPLE_SIZE = 0x200L
private const val SAMPLE_FLAGS = 0x400L
private const val SAMPLE_OFFSET = 0x800L
private const val BASE_DATA_OFFSET = 0x1L
private const val DESCRIPTION_INDEX = 0x2L
private const val DEFAULT_DURATION = 0x8L

private val playableEntries = setOf("Opus", "fLaC", ".mp3")

// https://mp4ra.org/registered-types/object-types
private val playableObjectTypes = setOf(0x40, 0x66, 0x67, 0x68, 0x69, 0x6B)

internal fun ByteArray.soundTrack(): ByteArray? =
    boxes()?.filter { it.type == "trak" }?.map { it.content }?.firstOrNull { track ->
        val handler = track.box("mdia", "hdlr")
        handler != null && handler.size >= 12 && String(handler, 8, 4, Charsets.ISO_8859_1) == SOUND
    }

internal fun ByteArray.sampleEntry(): Mp4Box? =
    soundTrack()?.box("mdia", "minf", "stbl", "stsd")?.boxes(SAMPLE_ENTRIES_OFFSET)?.firstOrNull()

// Spec 014, REQ-1 REQ-2 NFR-2
fun skipsM4a(channel: FileChannel): Boolean = hasOtherAudio(ChannelStream(channel))

internal fun hasOtherAudio(input: InputStream): Boolean {
    val entry = input.readMoov()?.content?.sampleEntry() ?: return false
    return !entry.isPlayable()
}

private fun Mp4Box.isPlayable(): Boolean =
    type in playableEntries || type == "mp4a" && objectType(content) in playableObjectTypes

private fun objectType(entry: ByteArray): Int? {
    if (entry.size < AUDIO_ENTRY_SIZE) return null
    val extra = when (entry[9].toInt()) {
        1 -> QT_VERSION_1_EXTRA
        2 -> QT_VERSION_2_EXTRA
        else -> 0
    }
    val children = entry.boxes(AUDIO_ENTRY_SIZE + extra) ?: return null
    val esds = children.firstOrNull { it.type == "esds" }?.content
        ?: children.firstOrNull { it.type == "wave" }?.content?.box("esds")
        ?: return null
    return Descriptors(esds, Int.SIZE_BYTES).objectType()
}

// https://developer.apple.com/documentation/quicktime-file-format/mpeg-4_elementary_stream_descriptor_atom
private class Descriptors(private val bytes: ByteArray, private var at: Int) {
    fun objectType(): Int? {
        if (!enter(ES_DESCRIPTOR)) return null
        at += 2
        val flags = byte() ?: return null
        if (flags and STREAM_DEPENDENCE != 0) at += 2
        if (flags and URL_FLAG != 0) at += 1 + (byte() ?: return null)
        if (flags and OCR_FLAG != 0) at += 2
        return if (enter(DECODER_CONFIG)) byte() else null
    }

    private fun byte(): Int? = bytes.getOrNull(at++)?.toInt()?.and(0xFF)

    private fun enter(tag: Int): Boolean {
        if (byte() != tag) return false
        do {
            val length = byte() ?: return false
        } while (length and 0x80 != 0)
        return true
    }
}

private class Track(val id: Long, val timescale: Long, val listed: Long)

private class Fragments(val trackId: Long, val defaultDuration: Long) {
    var total = 0L

    fun add(moof: ByteArray) {
        moof.boxes()?.filter { it.type == "traf" }?.forEach { traf ->
            val header = traf.content.box("tfhd") ?: return@forEach
            if (header.uint(4) != trackId) return@forEach
            val fallback = defaultOf(header)
            traf.content.boxes()?.filter { it.type == "trun" }?.forEach { total += runDuration(it.content, fallback) }
        }
    }

    private fun defaultOf(header: ByteArray): Long {
        val flags = (header.uint(0) ?: return defaultDuration) and 0xFFFFFF
        if (flags and DEFAULT_DURATION == 0L) return defaultDuration
        var at = 8
        if (flags and BASE_DATA_OFFSET != 0L) at += 8
        if (flags and DESCRIPTION_INDEX != 0L) at += 4
        return header.uint(at) ?: defaultDuration
    }

    private fun runDuration(run: ByteArray, fallback: Long): Long {
        val flags = (run.uint(0) ?: return 0) and 0xFFFFFF
        val count = run.uint(4) ?: return 0
        if (flags and SAMPLE_DURATION == 0L) return count * fallback
        var at = 8
        if (flags and DATA_OFFSET != 0L) at += 4
        if (flags and FIRST_SAMPLE_FLAGS != 0L) at += 4
        val step = 4 * listOf(SAMPLE_DURATION, SAMPLE_SIZE, SAMPLE_FLAGS, SAMPLE_OFFSET).count { flags and it != 0L }
        var sum = 0L
        var index = 0L
        while (index < count) {
            sum += run.uint(at) ?: break
            at += step
            index++
        }
        return sum
    }
}

// Spec 014, REQ-9 NFR-2
fun readM4aDurationMs(channel: FileChannel): Long? = m4aDurationMs { ChannelStream(channel) }

internal fun m4aDurationMs(open: () -> InputStream): Long? {
    val moov = open().readMoov()?.content ?: return null
    val movie = moov.box("mvhd") ?: return null
    val movieScale = movie.timescale() ?: return null
    val extends = moov.box("mvex")
    val milliseconds = if (extends == null) {
        movie.duration()?.let { it * 1000 / movieScale }
    } else {
        val stated = extends.box("mehd")?.let { if (it.firstOrNull()?.toInt() == 1) it.long(4) else it.uint(4) }
        if (stated != null && stated > 0) stated * 1000 / movieScale else fragmentedDurationMs(open(), moov, extends)
    }
    return milliseconds?.takeIf { it > 0 }
}

private fun fragmentedDurationMs(stream: InputStream, moov: ByteArray, extends: ByteArray): Long? {
    val track = track(moov.soundTrack() ?: return null) ?: return null
    val defaults = extends.boxes()?.firstOrNull { it.type == "trex" && it.content.uint(4) == track.id }
    val fragments = Fragments(track.id, defaults?.content?.uint(12) ?: 0)
    while (true) {
        val header = stream.nextBox() ?: break
        if (header.type == "moof") {
            fragments.add(stream.boxContent(header) ?: break)
        } else if (!stream.skipBox(header)) {
            break
        }
    }
    return (track.listed + fragments.total) * 1000 / track.timescale
}

private fun track(content: ByteArray): Track? {
    val header = content.box("tkhd") ?: return null
    val id = header.uint(if (header.firstOrNull()?.toInt() == 1) 20 else 12) ?: return null
    val timescale = content.box("mdia", "mdhd")?.timescale() ?: return null
    val times = content.box("mdia", "minf", "stbl", "stts")
    var listed = 0L
    var at = 8
    repeat(times?.uint(4)?.coerceAtMost(times.size / 8L)?.toInt() ?: 0) {
        listed += (times?.uint(at) ?: 0) * (times?.uint(at + 4) ?: 0)
        at += 8
    }
    return Track(id, timescale, listed)
}

private fun ByteArray.timescale(): Long? =
    uint(if (firstOrNull()?.toInt() == 1) 20 else 12)?.takeIf { it > 0 }

private fun ByteArray.duration(): Long? =
    if (firstOrNull()?.toInt() == 1) long(24) else uint(16)?.takeIf { it != 0xFFFFFFFFL }
