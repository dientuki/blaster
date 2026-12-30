package com.dientuki.blaster

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

// Spec 004, REQ-8 NFR-3
@OptIn(UnstableApi::class)
class LoudnessProcessor(
    private val isPending: (Song) -> Boolean,
    private val heard: (Song, LoudnessMeter) -> Unit,
    private val songOf: (StreamMetadata) -> Song? = { startingItem(it)?.localConfiguration?.tag as? Song },
    private val onFailure: (Exception) -> Unit = { Log.w(PLAYBACK_LOG, "Loudness: not measuring this song", it) },
) : BaseAudioProcessor() {
    private var song: Song? = null
    private var meter: LoudnessMeter? = null

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat = inputAudioFormat

    override fun onFlush(streamMetadata: StreamMetadata) {
        song = null
        meter = null
        if (streamMetadata.positionOffsetUs != 0L || inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return
        attempt {
            val starting = songOf(streamMetadata)?.takeIf(isPending) ?: return@attempt
            song = starting
            meter = LoudnessMeter(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val sound = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
        replaceOutputBuffer(inputBuffer.remaining()).put(inputBuffer).flip()
        attempt { meter?.add(sound) }
    }

    override fun onQueueEndOfStream() {
        val ended = song
        val measured = meter
        song = null
        meter = null
        if (ended != null && measured != null) attempt { heard(ended, measured) }
    }

    override fun onReset() {
        song = null
        meter = null
    }

    private fun attempt(measure: () -> Unit) {
        try {
            measure()
        } catch (failure: Exception) {
            song = null
            meter = null
            onFailure(failure)
        }
    }
}
