package com.vyora.editor.engine.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodecList
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.vyora.editor.data.db.ExportHistoryDao
import com.vyora.editor.data.db.ExportHistoryEntity
import com.vyora.editor.data.model.ExportConfig
import com.vyora.editor.data.model.ExportHistoryRecord
import com.vyora.editor.data.model.FilterDefinition
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.VyoraProject
import com.vyora.editor.engine.animation.VelocityCurveEngine
import com.vyora.editor.engine.audio.VyoraAudioProcessor
import com.vyora.editor.engine.effects.EffectsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.UUID

sealed class ExportUiState {
    data object Idle : ExportUiState()
    data class Exporting(val progressPercent: Int, val stageLabel: String) : ExportUiState()
    data class Completed(val record: ExportHistoryRecord) : ExportUiState()
    data class Failed(val message: String) : ExportUiState()
}

@UnstableApi
class ExportEngine(
    private val context: Context,
    private val effectsEngine: EffectsEngine,
    private val exportHistoryDao: ExportHistoryDao
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(Dispatchers.IO)

    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    fun observeHistory(): Flow<List<ExportHistoryRecord>> =
        exportHistoryDao.observeExportHistory().map { list ->
            list.map {
                ExportHistoryRecord(
                    id = it.id,
                    projectId = it.projectId,
                    projectName = it.projectName,
                    outputPath = it.outputPath,
                    contentUri = it.contentUri,
                    resolutionLabel = it.resolutionLabel,
                    fps = it.fps,
                    bitrateMbps = it.bitrateMbps,
                    fileSizeBytes = it.fileSizeBytes,
                    exportedAtMs = it.exportedAtMs
                )
            }
        }

    fun is60FpsSupported(): Boolean {
        return runCatching {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            codecList.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { type ->
                    if (type.equals(MimeTypes.VIDEO_H264, ignoreCase = true)) {
                        val caps = info.getCapabilitiesForType(type).videoCapabilities
                        caps?.areSizeAndRateSupported(1920, 1080, 60.0) == true ||
                            caps?.areSizeAndRateSupported(1080, 1920, 60.0) == true
                    } else false
                }
            }
        }.getOrDefault(false)
    }

    fun startExport(
        project: VyoraProject,
        config: ExportConfig,
        customFilters: List<FilterDefinition> = emptyList()
    ) {
        val videoClips = project.tracks
            .filter { it.isVisible && (it.type == TrackType.MAIN_VIDEO || it.type == TrackType.IMAGE) }
            .flatMap { it.clips }
            .filter { !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startTimeMs }

        if (videoClips.isEmpty()) {
            _exportState.value = ExportUiState.Failed("Tambahkan minimal satu klip video atau gambar sebelum export.")
            return
        }

        val (targetW, targetH) = project.aspectRatio.resolutionFor(config.resolution.heightPx)
        val safeFps = if (config.fps == 60 && is60FpsSupported()) 60 else 30

        val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "VYORA").apply { mkdirs() }
        val safeName = project.name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "vyora_video" }
        val outputFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val editedVideoItems = videoClips.map { clip ->
            val clipping = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.trimStartMs)
                .setEndPositionMs(clip.trimEndMs)
                .build()
            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(clip.mediaUri))
                .setClippingConfiguration(clipping)
                .build()

            val videoEffects = effectsEngine.buildMedia3EffectsForClip(
                clip = clip,
                project = project,
                targetWidth = targetW,
                targetHeight = targetH,
                customFilters = customFilters
            ).toMutableList()
            videoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(safeFps.toFloat()))

            val audioProcessors = mutableListOf<AudioProcessor>()
            if (clip.audioConfig.volume != 1f || clip.audioConfig.isMuted || clip.audioConfig.fadeInMs > 0L || clip.audioConfig.fadeOutMs > 0L) {
                audioProcessors.add(
                    VyoraAudioProcessor(
                        volume = clip.audioConfig.volume,
                        isMuted = clip.audioConfig.isMuted,
                        fadeInMs = clip.audioConfig.fadeInMs,
                        fadeOutMs = clip.audioConfig.fadeOutMs,
                        totalDurationMs = clip.durationMs
                    )
                )
            }

            val avgVelocity = VelocityCurveEngine.averageSpeed(clip.velocityCurve)
            val effectiveSpeed = (clip.speed * avgVelocity).coerceIn(0.25f, 4.0f)

            val builder = EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(audioProcessors, videoEffects))
                .setRemoveAudio(clip.audioConfig.isMuted)
            if (clip.trackType == TrackType.IMAGE) {
                builder.setDurationUs(clip.durationMs * 1000L)
                builder.setFrameRate(safeFps)
            }
            builder.build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence(editedVideoItems))

        // Add external audio track if present
        val audioClips = project.tracks
            .filter { !it.isMuted && it.type == TrackType.AUDIO }
            .flatMap { it.clips }
            .filter { !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startTimeMs }

        if (audioClips.isNotEmpty()) {
            val editedAudioItems = audioClips.map { clip ->
                val clipping = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs)
                    .setEndPositionMs(clip.trimEndMs)
                    .build()
                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.parse(clip.mediaUri))
                    .setClippingConfiguration(clipping)
                    .build()
                val proc = VyoraAudioProcessor(
                    volume = clip.audioConfig.volume,
                    isMuted = clip.audioConfig.isMuted,
                    fadeInMs = clip.audioConfig.fadeInMs,
                    fadeOutMs = clip.audioConfig.fadeOutMs,
                    totalDurationMs = clip.durationMs
                )
                EditedMediaItem.Builder(mediaItem)
                    .setRemoveVideo(true)
                    .setEffects(Effects(listOf(proc), emptyList()))
                    .build()
            }
            sequences.add(EditedMediaItemSequence(editedAudioItems))
        }

        val composition = Composition.Builder(sequences).build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    ioScope.launch {
                        val galleryUri = saveToGallery(outputFile, "${safeName}.mp4")
                        val record = ExportHistoryRecord(
                            id = UUID.randomUUID().toString(),
                            projectId = project.id,
                            projectName = project.name,
                            outputPath = outputFile.absolutePath,
                            contentUri = galleryUri?.toString(),
                            resolutionLabel = "${targetW}x${targetH}",
                            fps = safeFps,
                            bitrateMbps = config.bitrateMbps,
                            fileSizeBytes = outputFile.length()
                        )
                        exportHistoryDao.insertRecord(
                            ExportHistoryEntity(
                                id = record.id,
                                projectId = record.projectId,
                                projectName = record.projectName,
                                outputPath = record.outputPath,
                                contentUri = record.contentUri,
                                resolutionLabel = record.resolutionLabel,
                                fps = record.fps,
                                bitrateMbps = record.bitrateMbps,
                                fileSizeBytes = record.fileSizeBytes,
                                exportedAtMs = record.exportedAtMs
                            )
                        )
                        _exportState.value = ExportUiState.Completed(record)
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    _exportState.value = ExportUiState.Failed(
                        exportException.localizedMessage ?: "Terjadi kesalahan saat rendering video."
                    )
                }
            })
            .build()

        activeTransformer = transformer
        _exportState.value = ExportUiState.Exporting(0, "Menyiapkan pipeline Media3 Transformer...")
        transformer.start(composition, outputFile.absolutePath)
        startProgressPolling(transformer)
    }

    fun cancelExport() {
        stopProgressPolling()
        activeTransformer?.cancel()
        activeTransformer = null
        _exportState.value = ExportUiState.Idle
    }

    fun resetState() {
        _exportState.value = ExportUiState.Idle
    }

    private fun startProgressPolling(transformer: Transformer) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _exportState.value = ExportUiState.Exporting(
                        progressPercent = holder.progress.coerceIn(0, 99),
                        stageLabel = "Rendering MP4 (${holder.progress}%)..."
                    )
                }
                mainHandler.postDelayed(this, 250L)
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun saveToGallery(sourceFile: File, displayName: String): Uri? {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VYORA")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }
}
