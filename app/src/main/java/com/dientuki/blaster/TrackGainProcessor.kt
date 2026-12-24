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
class TrackGainProcessor : BaseAudioProcessor() {
    private var volume = 1f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }

    // Spec 010, NFR-3
    override fun onFlush(streamMetadata: StreamMetadata) {
        val item = startingItem(streamMetadata)
        val gain = (item?.localConfiguration?.tag as? Song)?.trackGainDb
        volume = volumeFor(gain)
        if (item != null) {
            Log.i(PLAYBACK_LOG, "${item.mediaMetadata.title}: gain ${gain?.let { "$it dB" } ?: "none"}, volume $volume")
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val output = replaceOutputBuffer(inputBuffer.remaining())
        while (inputBuffer.hasRemaining()) {
            output.putShort((inputBuffer.short * volume).roundToInt().toShort())
        }
        output.flip()
    }

    private fun startingItem(stream: StreamMetadata): MediaItem? {
        val period = stream.periodUid ?: return null
        val window = stream.timeline.getPeriodByUid(period, Timeline.Period()).windowIndex
        return stream.timeline.getWindow(window, Timeline.Window()).mediaItem
    }
}
