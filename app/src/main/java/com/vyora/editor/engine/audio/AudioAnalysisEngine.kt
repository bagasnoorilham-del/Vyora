package com.vyora.editor.engine.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

data class AudioAnalysisResult(
    val durationMs: Long,
    val waveformSamples: List<Float>,
    val beatMarkersMs: List<Long>,
    val estimatedBpm: Int
)

class AudioAnalysisEngine(private val context: Context) {

    suspend fun analyzeAudio(uri: Uri, targetWaveformBars: Int = 96): AudioAnalysisResult =
        withContext(Dispatchers.IO) {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                var audioTrackIndex = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val f = extractor.getTrackFormat(i)
                    val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        format = f
                        break
                    }
                }
                if (audioTrackIndex < 0 || format == null) {
                    return@withContext AudioAnalysisResult(0L, emptyList(), emptyList(), 120)
                }

                extractor.selectTrack(audioTrackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext AudioAnalysisResult(0L, emptyList(), emptyList(), 120)
                val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
                val durationMs = (durationUs / 1000L).coerceAtLeast(1000L)

                val codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val energyFrames = mutableListOf<Pair<Long, Float>>() // (timestampMs, rms)
                val info = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                val maxAnalyzeUs = 120_000_000L // Cap analysis at 120s for mid-range RAM/CPU efficiency

                while (!sawOutputEos) {
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                val pts = extractor.sampleTime
                                if (sampleSize < 0 || pts > maxAnalyzeUs) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    sawInputEos = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val count = info.size / 2
                            var sumSq = 0.0
                            val step = (count / 64).coerceAtLeast(1)
                            var sampled = 0
                            var i = 0
                            while (i < count) {
                                val s = shortBuf.get(i).toDouble() / 32768.0
                                sumSq += s * s
                                sampled++
                                i += step
                            }
                            val rms = if (sampled > 0) sqrt(sumSq / sampled).toFloat() else 0f
                            energyFrames.add(Pair(info.presentationTimeUs / 1000L, rms))
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }

                codec.stop()
                codec.release()

                val waveform = downsampleWaveform(energyFrames.map { it.second }, targetWaveformBars)
                val beats = detectBeatOnsets(energyFrames)
                val bpm = estimateBpm(beats)

                AudioAnalysisResult(
                    durationMs = durationMs,
                    waveformSamples = waveform,
                    beatMarkersMs = beats,
                    estimatedBpm = bpm
                )
            } catch (_: Exception) {
                AudioAnalysisResult(0L, emptyList(), emptyList(), 120)
            } finally {
                runCatching { extractor.release() }
            }
        }

    private fun downsampleWaveform(raw: List<Float>, targetCount: Int): List<Float> {
        if (raw.isEmpty()) return List(targetCount) { 0.15f }
        val maxVal = raw.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
        val chunkSize = (raw.size.toFloat() / targetCount).coerceAtLeast(1f)
        return List(targetCount) { idx ->
            val start = (idx * chunkSize).toInt().coerceIn(0, raw.lastIndex)
            val end = ((idx + 1) * chunkSize).toInt().coerceIn(start + 1, raw.size)
            var peak = 0f
            for (i in start until end) {
                if (raw[i] > peak) peak = raw[i]
            }
            (peak / maxVal).coerceIn(0.05f, 1f)
        }
    }

    private fun detectBeatOnsets(frames: List<Pair<Long, Float>>): List<Long> {
        if (frames.size < 8) return emptyList()
        val beats = mutableListOf<Long>()
        val window = 12
        var lastBeatMs = -500L
        val minBeatIntervalMs = 280L // up to ~214 BPM

        for (i in window until frames.size) {
            var localAvg = 0f
            for (j in (i - window) until i) {
                localAvg += frames[j].second
            }
            localAvg /= window
            val (ts, energy) = frames[i]
            val prevEnergy = frames[i - 1].second
            val flux = energy - prevEnergy
            if (energy > localAvg * 1.38f && flux > 0.02f && (ts - lastBeatMs) >= minBeatIntervalMs) {
                beats.add(ts)
                lastBeatMs = ts
            }
        }
        return beats
    }

    private fun estimateBpm(beats: List<Long>): Int {
        if (beats.size < 3) return 120
        val intervals = mutableListOf<Long>()
        for (i in 1 until beats.size) {
            val dt = beats[i] - beats[i - 1]
            if (dt in 250L..1200L) intervals.add(dt)
        }
        if (intervals.isEmpty()) return 120
        val avgMs = intervals.average()
        val bpm = (60_000.0 / avgMs).toInt()
        return bpm.coerceIn(60, 190)
    }
}
