package com.moosich.player.playback.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.MdtaMetadataEntry
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import androidx.media3.common.Tracks
import com.moosich.player.repository.GainMode
import java.nio.ByteBuffer
import kotlin.math.*

internal object ReplayGain {
    private val pattern = Regex("""([+-]?\d+(?:\.\d+)?)\s*(?:dB)?""", RegexOption.IGNORE_CASE)
    fun factor(text: String?): Float {
        val db = text?.trim()?.let { pattern.matchEntire(it)?.groupValues?.get(1)?.toDoubleOrNull() }
        return if (db != null && db in -60.0..24.0) 10.0.pow(db / 20).toFloat() else 1f
    }

    fun scale(sample: Short, gain: Float): Short =
        (sample * gain).roundToInt().coerceIn(-32768, 32767).toShort()
}

@UnstableApi
internal class ReplayGainProcessor(private val runtime: AudioRuntime) : BaseAudioProcessor() {
    @Volatile private var factor = 1f
    private val analyzer = SpectrumAnalyzer()

    fun updateGain(tracks: Tracks, mode: GainMode) {
        factor = 1f
        if (mode == GainMode.Off) return
        val target = if (mode == GainMode.Track) "REPLAYGAIN_TRACK_GAIN" else "REPLAYGAIN_ALBUM_GAIN"
        for (group in tracks.groups) {
            for (i in 0 until group.length) {
                if (!group.isTrackSelected(i)) continue
                val tags = group.getTrackFormat(i).metadata ?: continue
                for (j in 0 until tags.length()) {
                    val (key, value) = when (val entry = tags[j]) {
                        is TextInformationFrame -> entry.description to entry.values.firstOrNull()
                        is VorbisComment -> entry.key to entry.value
                        is MdtaMetadataEntry -> entry.key to entry.value.decodeToString()
                        else -> continue
                    }
                    if (target.equals(key, true)) {
                        factor = ReplayGain.factor(value)
                        return
                    }
                }
            }
        }
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) inputAudioFormat else AudioProcessor.AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        // Media3 drains the pipeline with the shared EMPTY_BUFFER, also the initial output.
        if (!inputBuffer.hasRemaining()) return
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val gain = factor
        if (gain == 1f) output.put(inputBuffer) else {
            while (inputBuffer.remaining() >= 2) output.putShort(ReplayGain.scale(inputBuffer.short, gain))
            if (inputBuffer.hasRemaining()) output.put(inputBuffer.get())
        }
        output.flip()
        if (runtime.analyzers.get() > 0) {
            analyzer.consume(output, inputAudioFormat.channelCount, inputAudioFormat.sampleRate)?.let {
                if (runtime.spectrum.subscriptionCount.value > 0) runtime.spectrum.value = it
                if (runtime.waveform.subscriptionCount.value > 0) runtime.waveform.value = analyzer.waveform()
            }
        }
    }
}

/** Goertzel power estimates at logarithmically spaced frequencies. No recording or microphone. */
internal class SpectrumAnalyzer {
    private val samples = FloatArray(1024)
    private var count = 0
    private var waitFrames = 0
    private var lastRate = 0
    private val coefficients = DoubleArray(24)
    private val window = DoubleArray(samples.size) { 0.5 - 0.5 * cos(2 * PI * it / samples.lastIndex) }

    // Signed PCM, sampled at uniform time intervals. Keep the zero crossing at mid-height.
    fun waveform(): List<Float> = List(256) { samples[it * 4] }

    fun consume(pcm: ByteBuffer, channels: Int, sampleRate: Int): List<Float>? {
        if (lastRate != sampleRate) {
            lastRate = sampleRate
            count = 0
            waitFrames = 0
            for (i in coefficients.indices) {
                val hz = 60 * (min(16000.0, sampleRate * 0.45) / 60).pow(i.toDouble() / coefficients.lastIndex)
                coefficients[i] = 2 * cos(2 * PI * hz / sampleRate)
            }
        }
        val step = channels * 2
        val frames = pcm.remaining() / step
        val skip = min(waitFrames, frames)
        waitFrames -= skip
        for (i in skip until frames) {
            samples[count++] = pcm.getShort(pcm.position() + i * step) / 32768f
            if (count == samples.size) {
                count = 0
                waitFrames = (sampleRate / 24 - samples.size - (frames - i - 1)).coerceAtLeast(0)
                return coefficients.map { coefficient ->
                    var p = 0.0
                    var q = 0.0
                    for (j in samples.indices) {
                        val next = samples[j] * window[j] + coefficient * p - q
                        q = p
                        p = next
                    }
                    val power = max(0.0, p * p + q * q - coefficient * p * q)
                    (log10(1 + power) / 4.8).coerceIn(0.0, 1.0).toFloat()
                }
            }
        }
        return null
    }
}
