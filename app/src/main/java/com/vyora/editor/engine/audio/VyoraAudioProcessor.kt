package com.vyora.editor.engine.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer

@UnstableApi
class VyoraAudioProcessor(
    private val volume: Float = 1f,
    private val isMuted: Boolean = false,
    private val fadeInMs: Long = 0L,
    private val fadeOutMs: Long = 0L,
    private val totalDurationMs: Long = 0L
) : BaseAudioProcessor() {

    private var bytesProcessed: Long = 0L
    private var bytesPerMs: Double = 176.4

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        bytesPerMs = (inputAudioFormat.sampleRate * inputAudioFormat.channelCount * 2) / 1000.0
        bytesProcessed = 0L
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val baseGain = if (isMuted) 0f else volume.coerceIn(0f, 2f)

        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short.toInt()
            val currentMs = if (bytesPerMs > 0) (bytesProcessed / bytesPerMs).toLong() else 0L
            var gain = baseGain

            if (fadeInMs > 0L && currentMs < fadeInMs) {
                gain *= (currentMs.toFloat() / fadeInMs.toFloat()).coerceIn(0f, 1f)
            }
            if (fadeOutMs > 0L && totalDurationMs > 0L && currentMs > totalDurationMs - fadeOutMs) {
                val rem = (totalDurationMs - currentMs).coerceAtLeast(0L)
                gain *= (rem.toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f)
            }

            val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outputBuffer.putShort(scaled.toShort())
            bytesProcessed += 2L
        }
        outputBuffer.flip()
    }

    override fun onReset() {
        bytesProcessed = 0L
    }
}
