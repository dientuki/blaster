package com.dientuki.blaster.tags

import java.nio.ByteBuffer
import java.nio.channels.FileChannel

private const val SEARCH_SIZE = 64 * 1024
private const val LONGEST_FRAME = 1448
internal const val AUDIO_WINDOW = SEARCH_SIZE + 2 * LONGEST_FRAME

private const val HEADER_SIZE = 4
private const val MPEG_1 = 3
private const val MPEG_2 = 2
private const val RESERVED_VERSION = 1
private const val LAYER_III = 1
private const val MONO = 3
private const val XING_FRAMES_FLAG = 1
private const val VBRI_OFFSET = 36
private const val VBRI_FRAMES_OFFSET = 14

private val mpeg1Kbps = intArrayOf(0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320)
private val mpeg2Kbps = intArrayOf(0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160)
private val mpeg1Rates = intArrayOf(44100, 48000, 32000)

private class Frame(val version: Int, val kbps: Int, val sampleRate: Int, val mono: Boolean, val length: Int) {
    val samples = if (version == MPEG_1) 1152 else 576
    val sideInfoSize = if (version == MPEG_1) (if (mono) 17 else 32) else (if (mono) 9 else 17)
}

// http://www.mp3-tech.org/programmer/frame_header.html
private fun ByteArray.frameAt(start: Int): Frame? {
    if (start + HEADER_SIZE > size) return null
    val header = ByteBuffer.wrap(this, start, HEADER_SIZE).int
    if (header ushr 21 != 0x7FF) return null
    val version = header shr 19 and 3
    if (version == RESERVED_VERSION || header shr 17 and 3 != LAYER_III) return null
    val bitrateIndex = header shr 12 and 15
    val rateIndex = header shr 10 and 3
    if (bitrateIndex == 0 || bitrateIndex == 15 || rateIndex == 3) return null
    val kbps = (if (version == MPEG_1) mpeg1Kbps else mpeg2Kbps)[bitrateIndex]
    val sampleRate = mpeg1Rates[rateIndex] / when (version) {
        MPEG_1 -> 1
        MPEG_2 -> 2
        else -> 4
    }
    val padding = header shr 9 and 1
    val length = (if (version == MPEG_1) 144 else 72) * kbps * 1000 / sampleRate + padding
    return Frame(version, kbps, sampleRate, header shr 6 and 3 == MONO, length)
}

// Spec 012, NFR-3
internal fun findAudio(bytes: ByteArray): Int? =
    (0 until minOf(bytes.size, SEARCH_SIZE)).firstOrNull { start ->
        val first = bytes.frameAt(start) ?: return@firstOrNull false
        val second = bytes.frameAt(start + first.length) ?: return@firstOrNull false
        first.version == second.version && first.sampleRate == second.sampleRate
    }

// Spec 004, NFR-5
fun readMp3StatedDurationMs(channel: FileChannel): Long? {
    val bytes = channel.bytesAt(id3Size(channel.bytesAt(0, ID3_HEADER_SIZE)), AUDIO_WINDOW)
    val start = findAudio(bytes) ?: return null
    val frame = bytes.frameAt(start) ?: return null
    val frames = bytes.statedFrames(start, frame) ?: return null
    return frames * frame.samples * 1000 / frame.sampleRate
}

// Spec 012, REQ-8 NFR-2
fun readMp3DurationMs(channel: FileChannel): Long? {
    val tagSize = id3Size(channel.bytesAt(0, ID3_HEADER_SIZE))
    val bytes = channel.bytesAt(tagSize, AUDIO_WINDOW)
    val start = findAudio(bytes) ?: return null
    val frame = bytes.frameAt(start) ?: return null
    val frames = bytes.statedFrames(start, frame)
    return if (frames != null) {
        frames * frame.samples * 1000 / frame.sampleRate
    } else {
        (channel.size() - tagSize - start) * 8 / frame.kbps
    }
}

private fun ByteArray.statedFrames(start: Int, frame: Frame): Long? {
    val xing = start + HEADER_SIZE + frame.sideInfoSize
    val count = when {
        (startsWith("Xing", xing) || startsWith("Info", xing)) && intAt(xing + 4)?.and(XING_FRAMES_FLAG) != 0 ->
            intAt(xing + 8)
        startsWith("VBRI", start + VBRI_OFFSET) -> intAt(start + VBRI_OFFSET + VBRI_FRAMES_OFFSET)
        else -> null
    }
    return count?.toUInt()?.toLong()?.takeIf { it > 0 }
}

private fun ByteArray.intAt(start: Int): Int? =
    if (start + Int.SIZE_BYTES > size) null else ByteBuffer.wrap(this, start, Int.SIZE_BYTES).int
