package com.dientuki.blaster

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ForwardingExtractor
import androidx.media3.extractor.ForwardingExtractorOutput
import androidx.media3.extractor.ForwardingTrackOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.ogg.OggExtractor
import com.dientuki.blaster.tags.OPUS_TAIL_SIZE
import com.dientuki.blaster.tags.readOpusFiller

// Spec 020, REQ-1
@OptIn(UnstableApi::class)
fun endingOpusWhereItSays(original: ExtractorsFactory): ExtractorsFactory = object : ExtractorsFactory {
    override fun createExtractors() = wrapped(original.createExtractors(), "")

    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>) =
        wrapped(original.createExtractors(uri, responseHeaders), uri.lastPathSegment.orEmpty())

    private fun wrapped(extractors: Array<Extractor>, name: String): Array<Extractor> =
        extractors.map { if (it is OggExtractor) OpusEndExtractor(it, name) else it }.toTypedArray()
}

private enum class Stage { ToTheEnd, ReadingTheEnd, Forwarding }

// Spec 020, REQ-1 REQ-3 NFR-4 NFR-6
@OptIn(UnstableApi::class)
private class OpusEndExtractor(original: Extractor, private val name: String) : ForwardingExtractor(original) {
    private var stage = Stage.ToTheEnd
    private var filler: Int? = null

    override fun init(output: ExtractorOutput) {
        super.init(
            object : ForwardingExtractorOutput(output) {
                override fun track(id: Int, type: Int): TrackOutput = ending(super.track(id, type))
            },
        )
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (stage == Stage.ToTheEnd) {
            val length = input.length
            if (length == C.LENGTH_UNSET.toLong()) {
                stage = Stage.Forwarding
            } else {
                stage = Stage.ReadingTheEnd
                val end = maxOf(0, length - OPUS_TAIL_SIZE)
                if (end != input.position) {
                    seekPosition.position = end
                    return Extractor.RESULT_SEEK
                }
            }
        }
        if (stage == Stage.ReadingTheEnd) {
            val tail = ByteArray((input.length - input.position).toInt())
            input.readFully(tail, 0, tail.size)
            filler = readOpusFiller(tail)
            stage = Stage.Forwarding
            seekPosition.position = 0
            return Extractor.RESULT_SEEK
        }
        return super.read(input, seekPosition)
    }

    private fun ending(track: TrackOutput): TrackOutput = object : ForwardingTrackOutput(track) {
        override fun format(format: Format) {
            if (format.sampleMimeType != MimeTypes.AUDIO_OPUS) return super.format(format)
            val declared = filler?.let { "$it samples of filler" } ?: "end not declared or not credible"
            Log.i(PLAYBACK_LOG, "$name: $declared")
            super.format(format.buildUpon().setEncoderPadding(filler ?: 0).build())
        }
    }
}
