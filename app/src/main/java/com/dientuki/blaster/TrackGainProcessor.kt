package com.dientuki.blaster

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Timeline
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

// Spec 010, REQ-1 REQ-4
@OptIn(UnstableApi::class)
class TrackGainProcessor(
    private val albumInOrder: () -> String?,
    private val measured: () -> MeasuredGains,
) : BaseAudioProcessor() {
    private var volume = 1f
    private var levelled: Any? = null

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }

    // Spec 010, NFR-3
    // Spec 020, REQ-7 NFR-6
    override fun onFlush(streamMetadata: StreamMetadata) {
        val period = streamMetadata.periodUid
        if (period != null && period == levelled) return
        levelled = period
        val item = startingItem(streamMetadata)
        // Spec 004, REQ-10
        val gain = (item?.localConfiguration?.tag as? Song)?.let { gainOf(it, albumInOrder(), measured()) }
        volume = volumeFor(gain?.db)
        if (item != null) {
            val applied = gain?.db?.let {
                "${if (gain.measured) "measured " else ""}${if (gain.fromAlbum) "album" else "track"} $it dB"
            } ?: "none"
            Log.i(PLAYBACK_LOG, "${item.mediaMetadata.title}: gain $applied, volume $volume")
        }
    }

    override fun onReset() {
        volume = 1f
        levelled = null
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val output = replaceOutputBuffer(inputBuffer.remaining())
        while (inputBuffer.hasRemaining()) {
            output.putShort((inputBuffer.short * volume).roundToInt().toShort())
        }
        output.flip()
    }

}

// Spec 004, REQ-8
// Spec 010, REQ-1
@OptIn(UnstableApi::class)
fun startingItem(stream: StreamMetadata): MediaItem? {
    val period = stream.periodUid ?: return null
    val window = stream.timeline.getPeriodByUid(period, Timeline.Period()).windowIndex
    return stream.timeline.getWindow(window, Timeline.Window()).mediaItem
}
