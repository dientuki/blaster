package com.dientuki.blaster

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

// Spec 002, REQ-63
// Spec 028, REQ-1 NFR-1 NFR-3
@OptIn(UnstableApi::class)
class SpectrumProcessor(
    private val feed: SpectrumFeed,
    private val watch: SpectrumWatch,
    private val analyse: (FloatArray, Int) -> FloatArray = ::spectrumOf,
    private val onFailure: (Exception) -> Unit = { Log.w(PLAYBACK_LOG, "Spectrum: off until the next song or seek", it) },
) : BaseAudioProcessor() {
    private val window = FloatArray(SPECTRUM_WINDOW)
    private var taken = 0
    private var failed = false
    private var song: Any? = null
    private var offsetUs = 0L
    private var before = 0L

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat = inputAudioFormat

    override fun onFlush(streamMetadata: StreamMetadata) {
        taken = 0
        failed = false
        song = streamMetadata.periodUid
        offsetUs = streamMetadata.positionOffsetUs
        before = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val sound = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
        replaceOutputBuffer(inputBuffer.remaining()).put(inputBuffer).flip()
        if (failed) return
        if (!watch.watched) {
            before += taken + sound.remaining() / inputAudioFormat.bytesPerFrame
            taken = 0
            return
        }
        try {
            read(sound)
        } catch (failure: Exception) {
            failed = true
            onFailure(failure)
        }
    }

    private fun positionOf(frames: Long) = offsetUs + frames * 1_000_000 / inputAudioFormat.sampleRate

    private fun read(sound: ByteBuffer) {
        val channels = inputAudioFormat.channelCount
        val hop = maxOf(SPECTRUM_WINDOW, inputAudioFormat.sampleRate / SPECTRUM_FRAMES_PER_SECOND)
        var at = sound.position()
        while (at + channels * Short.SIZE_BYTES <= sound.limit()) {
            var sum = 0f
            repeat(channels) {
                sum += sound.getShort(at) / 32_768f
                at += Short.SIZE_BYTES
            }
            if (taken < SPECTRUM_WINDOW) window[taken] = sum / channels
            taken++
            if (taken >= hop) {
                val bands = analyse(window, inputAudioFormat.sampleRate)
                feed.add(song, positionOf(before), positionOf(before + taken), bands)
                before += taken
                taken = 0
            }
        }
    }
}
