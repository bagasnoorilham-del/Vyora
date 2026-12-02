package com.vyora.editor.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.VyoraApplication
import com.vyora.editor.data.db.CustomFilterEntity
import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.AppliedFilter
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.data.model.AudioClipConfig
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.ExportConfig
import com.vyora.editor.data.model.FilterCategory
import com.vyora.editor.data.model.FilterDefinition
import com.vyora.editor.data.model.JJPresetType
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.PresetCategory
import com.vyora.editor.data.model.ShapeConfig
import com.vyora.editor.data.model.TextStyleConfig
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.VyoraPreset
import com.vyora.editor.data.model.VyoraProject
import com.vyora.editor.engine.animation.VelocityCurveEngine
import com.vyora.editor.engine.media.MediaPlaybackEngine
import com.vyora.editor.engine.timeline.TimelineEngine
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@OptIn(FlowPreview::class)
@UnstableApi
class VyoraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VyoraApplication
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val timelineEngine = TimelineEngine()
    val playbackEngine = MediaPlaybackEngine(application)

    val timelineState = timelineEngine.state
    val isPlaying = playbackEngine.isPlaying
    val exportState = app.exportEngine.exportState
    val entitlementState = app.entitlementManager.state

    val projects = app.projectManager.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val drafts = app.projectManager.observeDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presets = app.presetManager.observePresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportHistory = app.exportEngine.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customFilters: StateFlow<List<FilterDefinition>> = app.database.customFilterDao()
        .observeCustomFilters()
        .map { list ->
            list.mapNotNull { runCatching { json.decodeFromString<FilterDefinition>(it.filterJson) }.getOrNull() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _recoveryProject = MutableStateFlow<VyoraProject?>(null)
    val recoveryProject: StateFlow<VyoraProject?> = _recoveryProject.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _copiedKeyframe = MutableStateFlow<Keyframe?>(null)
    val copiedKeyframe: StateFlow<Keyframe?> = _copiedKeyframe.asStateFlow()

    private val _isAnalyzingAudio = MutableStateFlow(false)
    val isAnalyzingAudio: StateFlow<Boolean> = _isAnalyzingAudio.asStateFlow()

    val supports60Fps: Boolean = app.exportEngine.is60FpsSupported()

    init {
        viewModelScope.launch {
            app.presetManager.ensureBuiltInPresetsSeeded()
            _recoveryProject.value = app.projectManager.checkRecoverySnapshot()
        }

        // Sync ExoPlayer and autosave on project changes
        viewModelScope.launch {
            timelineState
                .map { it.project }
                .distinctUntilChanged()
                .debounce(650L)
                .collect { project ->
                    playbackEngine.syncProject(project)
                    if (project.tracks.any { it.clips.isNotEmpty() }) {
                        app.projectManager.saveProject(project, isRecoverySnapshot = false)
                        app.projectManager.saveProject(project, isRecoverySnapshot = true)
                    }
                }
        }

        // Update playhead while playing
        viewModelScope.launch {
            while (isActive) {
                if (playbackEngine.isPlaying.value) {
                    timelineEngine.setPlayhead(playbackEngine.currentPositionMs())
                }
                delay(60L)
            }
        }
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun clearMessage() {
        _statusBanner.value = null
    }

    fun createAndOpenProject(name: String, ratio: AspectRatio, onReady: () -> Unit) {
        viewModelScope.launch {
            val proj = app.projectManager.createNewProject(name, ratio)
            timelineEngine.loadProject(proj)
            playbackEngine.syncProject(proj)
            onReady()
        }
    }

    fun openProject(projectId: String, onReady: () -> Unit) {
        viewModelScope.launch {
            val proj = app.projectManager.loadProject(projectId) ?: return@launch
            timelineEngine.loadProject(proj)
            playbackEngine.syncProject(proj)
            onReady()
        }
    }

    fun recoverSnapshot(onReady: () -> Unit) {
        viewModelScope.launch {
            val snap = _recoveryProject.value ?: return@launch
            timelineEngine.loadProject(snap)
            app.projectManager.saveProject(snap, isRecoverySnapshot = false)
            app.projectManager.clearRecoverySnapshots()
            _recoveryProject.value = null
            onReady()
        }
    }

    fun dismissRecovery() {
        viewModelScope.launch {
            app.projectManager.clearRecoverySnapshots()
            _recoveryProject.value = null
        }
    }

    fun renameProject(projectId: String, newName: String) {
        viewModelScope.launch { app.projectManager.renameProject(projectId, newName) }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch { app.projectManager.duplicateProject(projectId) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { app.projectManager.deleteProject(projectId) }
    }

    fun saveCurrentProjectNow() {
        viewModelScope.launch {
            val proj = timelineState.value.project
            app.projectManager.saveProject(proj.copy(isDraft = false), isRecoverySnapshot = false)
            app.projectManager.clearRecoverySnapshots()
            showMessage("Project tersimpan.")
        }
    }

    fun importMedia(uri: Uri, trackType: TrackType) {
        viewModelScope.launch {
            val clip = app.mediaImportManager.importMediaAsClip(uri, trackType)
            timelineEngine.addClipToTrack(clip)
            val proj = timelineState.value.project
            if (proj.thumbnailPath == null && (trackType == TrackType.MAIN_VIDEO || trackType == TrackType.IMAGE)) {
                val thumb = app.projectManager.generateThumbnail(proj.id, uri.toString())
                if (thumb != null) timelineEngine.setThumbnailPath(thumb)
            }
            if (trackType == TrackType.AUDIO) {
                analyzeAudioClip(clip.id, uri)
            }
            showMessage("${clip.name} ditambahkan ke ${trackType.displayName}.")
        }
    }

    fun addTextLayer(initialText: String = "VYORA", isSubtitle: Boolean = false) {
        val clip = TimelineClip(
            trackType = TrackType.TEXT,
            name = initialText.take(18),
            durationMs = 3000L,
            trimEndMs = 3000L,
            sourceDurationMs = 3000L,
            textConfig = TextStyleConfig(text = initialText, isSubtitle = isSubtitle)
        )
        timelineEngine.addClipToTrack(clip)
    }

    fun addShapeLayer() {
        val clip = TimelineClip(
            trackType = TrackType.SHAPE,
            name = "Shape Layer",
            durationMs = 3000L,
            trimEndMs = 3000L,
            sourceDurationMs = 3000L,
            shapeConfig = ShapeConfig()
        )
        timelineEngine.addClipToTrack(clip)
    }

    fun analyzeAudioClip(clipId: String, uri: Uri) {
        viewModelScope.launch {
            _isAnalyzingAudio.value = true
            val result = app.audioAnalysisEngine.analyzeAudio(uri)
            timelineEngine.updateClip(clipId) { clip ->
                clip.copy(
                    audioConfig = clip.audioConfig.copy(
                        waveformSamples = result.waveformSamples,
                        beatMarkersMs = result.beatMarkersMs
                    )
                )
            }
            if (result.beatMarkersMs.isNotEmpty()) {
                timelineEngine.setBeatMarkers(result.beatMarkersMs)
                showMessage("Terdeteksi ${result.beatMarkersMs.size} beat (~${result.estimatedBpm} BPM).")
            }
            _isAnalyzingAudio.value = false
        }
    }

    fun toggleEffectOnSelectedClip(effectType: EffectType) {
        val clip = timelineState.value.primarySelectedClip ?: return
        val existing = clip.effects.firstOrNull { it.type == effectType }
        val updated = if (existing != null) {
            clip.effects.map { if (it.id == existing.id) it.copy(isEnabled = !it.isEnabled) else it }
        } else {
            clip.effects + AppliedEffect(type = effectType)
        }
        timelineEngine.updateClipEffects(clip.id, updated)
    }

    fun applyPresetToSelectedClip(preset: VyoraPreset) {
        val clip = timelineState.value.primarySelectedClip
        if (clip == null) {
            showMessage("Pilih klip terlebih dahulu di timeline untuk menerapkan preset.")
            return
        }
        if (preset.isPro && !entitlementState.value.isPro) {
            showMessage("Preset '${preset.name}' memerlukan VYORA Pro.")
            return
        }
        timelineEngine.updateClip(clip.id) { current ->
            var next = current
            if (preset.effects.isNotEmpty()) next = next.copy(effects = preset.effects)
            if (preset.filter != null) next = next.copy(filter = preset.filter)
            if (preset.velocityCurve != null) {
                val avg = VelocityCurveEngine.averageSpeed(preset.velocityCurve)
                next = next.copy(velocityCurve = preset.velocityCurve, speed = avg)
            }
            if (preset.transition != null) next = next.copy(transitionIn = preset.transition)
            if (preset.textStyle != null && current.trackType == TrackType.TEXT) {
                next = next.copy(textConfig = preset.textStyle)
            }
            next
        }
        viewModelScope.launch { app.presetManager.markPresetUsed(preset.id) }
        showMessage("Preset '${preset.name}' diterapkan.")
    }

    fun saveSelectedClipAsPreset(name: String, category: PresetCategory) {
        val clip = timelineState.value.primarySelectedClip ?: return
        viewModelScope.launch {
            val preset = VyoraPreset(
                name = name.trim().ifBlank { "Custom Preset" },
                description = "Custom preset dari ${clip.name}",
                category = category,
                isCustom = true,
                effects = clip.effects,
                filter = clip.filter,
                velocityCurve = clip.velocityCurve,
                transition = clip.transitionIn,
                textStyle = clip.textConfig
            )
            app.presetManager.saveCustomPreset(preset)
            showMessage("Custom preset '${preset.name}' disimpan.")
        }
    }

    fun togglePresetFavorite(presetId: String) {
        viewModelScope.launch { app.presetManager.toggleFavorite(presetId) }
    }

    fun exportPreset(preset: VyoraPreset, uri: Uri) {
        viewModelScope.launch {
            val ok = app.presetManager.exportPresetToUri(preset, uri)
            showMessage(if (ok) "Preset berhasil diekspor (.vyorapreset)." else "Gagal mengekspor preset.")
        }
    }

    fun importPreset(uri: Uri) {
        viewModelScope.launch {
            val imported = app.presetManager.importPresetFromUri(uri)
            showMessage(if (imported != null) "Preset '${imported.name}' diimpor." else "Format file preset tidak valid.")
        }
    }

    fun saveCustomFilter(name: String, category: FilterCategory, red: Float, green: Float, blue: Float, contrast: Float, brightness: Float, saturation: Float) {
        viewModelScope.launch {
            val def = FilterDefinition(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().ifBlank { "Custom Filter" },
                category = category,
                isPro = false,
                swatchColorHex = 0xFFA99ACB,
                redScale = red,
                greenScale = green,
                blueScale = blue,
                contrast = contrast,
                brightness = brightness,
                saturation = saturation,
                isCustom = true
            )
            app.database.customFilterDao().upsertFilter(
                CustomFilterEntity(
                    id = def.id,
                    name = def.name,
                    category = def.category.name,
                    filterJson = json.encodeToString(def),
                    createdAtMs = System.currentTimeMillis()
                )
            )
            showMessage("Custom filter '${def.name}' disimpan.")
        }
    }

    fun copyKeyframe(kf: Keyframe) {
        _copiedKeyframe.value = kf
        showMessage("Keyframe disalin.")
    }

    fun pasteKeyframeAtPlayhead(clipId: String) {
        val src = _copiedKeyframe.value ?: return
        val clip = timelineState.value.primarySelectedClip ?: return
        val localTime = (timelineState.value.playheadMs - clip.startTimeMs).coerceAtLeast(0L)
        val pasted = src.copy(id = UUID.randomUUID().toString(), timeMs = localTime)
        timelineEngine.updateClipKeyframes(clipId, (clip.keyframes + pasted).sortedBy { it.timeMs })
        showMessage("Keyframe ditempel pada ${localTime}ms.")
    }

    suspend fun analyzeAudioForJJ(uri: Uri) = app.audioAnalysisEngine.analyzeAudio(uri)

    suspend fun importMediaForJJ(uri: Uri, trackType: TrackType) = app.mediaImportManager.importMediaAsClip(uri, trackType)

    fun createJJProjectAndOpen(
        projectName: String,
        sourceClips: List<TimelineClip>,
        audioUri: String?,
        audioDurationMs: Long,
        waveformSamples: List<Float>,
        beatMarkersMs: List<Long>,
        preset: JJPresetType,
        beatIntensity: Float,
        velocityStrength: Float,
        onReady: () -> Unit
    ) {
        viewModelScope.launch {
            val proj = app.jjStudioEngine.buildBeatSyncedProject(
                projectName = projectName,
                sourceClips = sourceClips,
                audioUri = audioUri,
                audioDurationMs = audioDurationMs,
                waveformSamples = waveformSamples,
                beatMarkersMs = beatMarkersMs,
                preset = preset,
                beatIntensity = beatIntensity,
                velocityStrength = velocityStrength
            )
            app.projectManager.saveProject(proj)
            timelineEngine.loadProject(proj)
            playbackEngine.syncProject(proj)
            onReady()
        }
    }

    fun startExport(config: ExportConfig) {
        playbackEngine.pause()
        app.exportEngine.startExport(
            project = timelineState.value.project,
            config = config,
            customFilters = customFilters.value
        )
    }

    fun cancelExport() = app.exportEngine.cancelExport()
    fun resetExportState() = app.exportEngine.resetState()
    fun refreshBilling() = app.entitlementManager.refreshEntitlements()
    fun getEntitlementManager() = app.entitlementManager

    override fun onCleared() {
        super.onCleared()
        playbackEngine.release()
    }
}
