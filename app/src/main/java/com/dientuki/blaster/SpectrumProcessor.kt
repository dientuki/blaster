package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

// Spec 002, REQ-63
@OptIn(UnstableApi::class)
class SpectrumProcessor(private val feed: SpectrumFeed) : BaseAudioProcessor() {
    private val window = FloatArray(SPECTRUM_WINDOW)
    private var taken = 0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat = inputAudioFormat

    override fun onFlush(streamMetadata: StreamMetadata) {
        taken = 0
        feed.clear()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val channels = inputAudioFormat.channelCount
        val hop = maxOf(SPECTRUM_WINDOW, inputAudioFormat.sampleRate / SPECTRUM_FRAMES_PER_SECOND)
        var at = inputBuffer.position()
        while (at + channels * Short.SIZE_BYTES <= inputBuffer.limit()) {
            var sum = 0f
            repeat(channels) {
                sum += inputBuffer.getShort(at) / 32_768f
                at += Short.SIZE_BYTES
            }
            if (taken < SPECTRUM_WINDOW) window[taken] = sum / channels
            taken++
            if (taken >= hop) {
                feed.add(spectrumOf(window, inputAudioFormat.sampleRate))
                taken = 0
            }
        }
        replaceOutputBuffer(inputBuffer.remaining()).put(inputBuffer).flip()
    }
}
