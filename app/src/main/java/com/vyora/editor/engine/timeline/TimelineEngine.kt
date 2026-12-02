package com.vyora.editor.engine.timeline

import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.AppliedFilter
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.data.model.AudioClipConfig
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.ShapeConfig
import com.vyora.editor.data.model.TextStyleConfig
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TimelineTrack
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.TransformConfig
import com.vyora.editor.data.model.TransitionConfig
import com.vyora.editor.data.model.VelocityCurve
import com.vyora.editor.data.model.VyoraProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import kotlin.math.abs

data class TimelineState(
    val project: VyoraProject = VyoraProject(),
    val playheadMs: Long = 0L,
    val selectedClipIds: Set<String> = emptySet(),
    val timelineZoom: Float = 1f,
    val snapToMarkers: Boolean = true,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) {
    val primarySelectedClip: TimelineClip?
        get() {
            val id = selectedClipIds.firstOrNull() ?: return null
            return project.tracks.asSequence().flatMap { it.clips.asSequence() }.firstOrNull { it.id == id }
        }
}

class TimelineEngine {
    private val undoStack = ArrayDeque<VyoraProject>()
    private val redoStack = ArrayDeque<VyoraProject>()
    private val maxHistory = 50

    private val _state = MutableStateFlow(TimelineState())
    val state: StateFlow<TimelineState> = _state.asStateFlow()

    fun loadProject(project: VyoraProject) {
        undoStack.clear()
        redoStack.clear()
        _state.value = TimelineState(
            project = project,
            playheadMs = 0L,
            selectedClipIds = emptySet(),
            canUndo = false,
            canRedo = false
        )
    }

    private fun commitProject(mutator: (VyoraProject) -> VyoraProject) {
        val current = _state.value.project
        val updated = mutator(current).copy(updatedAtMs = System.currentTimeMillis())
        if (updated == current) return
        undoStack.addLast(current)
        while (undoStack.size > maxHistory) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        _state.value = _state.value.copy(
            project = updated,
            canUndo = undoStack.isNotEmpty(),
            canRedo = false
        )
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _state.value.project
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        _state.value = _state.value.copy(
            project = previous,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _state.value.project
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        _state.value = _state.value.copy(
            project = next,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    fun setPlayhead(timeMs: Long) {
        val maxTime = _state.value.project.totalDurationMs.coerceAtLeast(1000L)
        _state.value = _state.value.copy(playheadMs = timeMs.coerceIn(0L, maxTime))
    }

    fun setTimelineZoom(zoom: Float) {
        _state.value = _state.value.copy(timelineZoom = zoom.coerceIn(0.4f, 4f))
    }

    fun toggleSnapToMarkers() {
        _state.value = _state.value.copy(snapToMarkers = !_state.value.snapToMarkers)
    }

    fun selectClip(clipId: String?, multiSelect: Boolean = false) {
        val current = _state.value.selectedClipIds
        val updated = when {
            clipId == null -> emptySet()
            multiSelect -> if (clipId in current) current - clipId else current + clipId
            else -> setOf(clipId)
        }
        _state.value = _state.value.copy(selectedClipIds = updated)
    }

    fun setAspectRatio(ratio: AspectRatio) {
        commitProject { it.copy(aspectRatio = ratio) }
    }

    fun setProjectName(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        commitProject { it.copy(name = clean) }
    }

    fun addTrack(type: TrackType) {
        commitProject { proj ->
            val count = proj.tracks.count { it.type == type } + 1
            val track = TimelineTrack(type = type, name = "${type.displayName} $count")
            proj.copy(tracks = proj.tracks + track)
        }
    }

    fun toggleTrackVisibility(trackId: String) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { t ->
                    if (t.id == trackId) t.copy(isVisible = !t.isVisible) else t
                }
            )
        }
    }

    fun toggleTrackLock(trackId: String) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { t ->
                    if (t.id == trackId) t.copy(isLocked = !t.isLocked) else t
                }
            )
        }
    }

    fun toggleTrackMute(trackId: String) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { t ->
                    if (t.id == trackId) t.copy(isMuted = !t.isMuted) else t
                }
            )
        }
    }

    fun addClipToTrack(clip: TimelineClip) {
        commitProject { proj ->
            val targetTrackIndex = proj.tracks.indexOfFirst { it.type == clip.trackType && !it.isLocked }
            val updatedTracks = if (targetTrackIndex >= 0) {
                proj.tracks.mapIndexed { index, track ->
                    if (index == targetTrackIndex) {
                        val placementMs = if (clip.trackType == TrackType.MAIN_VIDEO) {
                            track.clips.maxOfOrNull { it.endTimeMs } ?: 0L
                        } else {
                            snapTimeIfEnabled(_state.value.playheadMs, proj.beatMarkersMs)
                        }
                        val placed = clip.copy(startTimeMs = placementMs)
                        track.copy(clips = (track.clips + placed).sortedBy { it.startTimeMs })
                    } else track
                }
            } else {
                proj.tracks + TimelineTrack(
                    type = clip.trackType,
                    name = clip.trackType.displayName,
                    clips = listOf(clip)
                )
            }
            proj.copy(tracks = updatedTracks)
        }
        _state.value = _state.value.copy(selectedClipIds = setOf(clip.id))
    }

    fun moveClip(clipId: String, newStartMs: Long) {
        commitProject { proj ->
            val snapped = snapTimeIfEnabled(newStartMs.coerceAtLeast(0L), proj.beatMarkersMs)
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else track.copy(
                        clips = track.clips.map { clip ->
                            if (clip.id == clipId) clip.copy(startTimeMs = snapped) else clip
                        }.sortedBy { it.startTimeMs }
                    )
                }
            )
        }
    }

    fun trimClip(clipId: String, newTrimStartMs: Long, newTrimEndMs: Long) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else track.copy(
                        clips = track.clips.map { clip ->
                            if (clip.id == clipId) {
                                val safeStart = newTrimStartMs.coerceIn(0L, (clip.sourceDurationMs - 200L).coerceAtLeast(0L))
                                val safeEnd = newTrimEndMs.coerceIn(safeStart + 200L, clip.sourceDurationMs.coerceAtLeast(safeStart + 200L))
                                val newDuration = ((safeEnd - safeStart) / clip.speed.coerceAtLeast(0.1f)).toLong().coerceAtLeast(200L)
                                clip.copy(
                                    trimStartMs = safeStart,
                                    trimEndMs = safeEnd,
                                    durationMs = newDuration
                                )
                            } else clip
                        }
                    )
                }
            )
        }
    }

    fun splitClipAtPlayhead(clipId: String) {
        val playhead = _state.value.playheadMs
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else {
                        val updatedClips = mutableListOf<TimelineClip>()
                        for (clip in track.clips) {
                            if (clip.id == clipId && playhead > clip.startTimeMs + 150L && playhead < clip.endTimeMs - 150L) {
                                val leftDuration = playhead - clip.startTimeMs
                                val rightDuration = clip.endTimeMs - playhead
                                val sourceOffset = (leftDuration * clip.speed).toLong()
                                val leftClip = clip.copy(
                                    durationMs = leftDuration,
                                    trimEndMs = (clip.trimStartMs + sourceOffset).coerceAtMost(clip.trimEndMs)
                                )
                                val rightClip = clip.copy(
                                    id = UUID.randomUUID().toString(),
                                    name = "${clip.name} (2)",
                                    startTimeMs = playhead,
                                    durationMs = rightDuration,
                                    trimStartMs = (clip.trimStartMs + sourceOffset).coerceAtMost(clip.trimEndMs - 100L)
                                )
                                updatedClips.add(leftClip)
                                updatedClips.add(rightClip)
                            } else {
                                updatedClips.add(clip)
                            }
                        }
                        track.copy(clips = updatedClips.sortedBy { it.startTimeMs })
                    }
                }
            )
        }
    }

    fun duplicateClip(clipId: String) {
        var newId: String? = null
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else {
                        val source = track.clips.firstOrNull { it.id == clipId }
                        if (source != null) {
                            val copy = source.copy(
                                id = UUID.randomUUID().toString(),
                                name = "${source.name} Copy",
                                startTimeMs = source.endTimeMs
                            )
                            newId = copy.id
                            track.copy(clips = (track.clips + copy).sortedBy { it.startTimeMs })
                        } else track
                    }
                }
            )
        }
        newId?.let { _state.value = _state.value.copy(selectedClipIds = setOf(it)) }
    }

    fun deleteSelectedClips() {
        val ids = _state.value.selectedClipIds
        if (ids.isEmpty()) return
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else track.copy(clips = track.clips.filterNot { it.id in ids })
                }
            )
        }
        _state.value = _state.value.copy(selectedClipIds = emptySet())
    }

    fun reorderClipInTrack(clipId: String, moveEarlier: Boolean) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else {
                        val sorted = track.clips.sortedBy { it.startTimeMs }.toMutableList()
                        val idx = sorted.indexOfFirst { it.id == clipId }
                        val targetIdx = if (moveEarlier) idx - 1 else idx + 1
                        if (idx >= 0 && targetIdx in sorted.indices) {
                            val item = sorted.removeAt(idx)
                            sorted.add(targetIdx, item)
                            var cursor = 0L
                            val repackaged = sorted.map { clip ->
                                val shifted = clip.copy(startTimeMs = cursor)
                                cursor += clip.durationMs
                                shifted
                            }
                            track.copy(clips = repackaged)
                        } else track
                    }
                }
            )
        }
    }

    fun groupSelectedClips() {
        val ids = _state.value.selectedClipIds
        if (ids.size < 2) return
        val newGroupId = UUID.randomUUID().toString()
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    track.copy(
                        clips = track.clips.map { clip ->
                            if (clip.id in ids) clip.copy(groupId = newGroupId) else clip
                        }
                    )
                }
            )
        }
    }

    fun updateClip(clipId: String, transform: (TimelineClip) -> TimelineClip) {
        commitProject { proj ->
            proj.copy(
                tracks = proj.tracks.map { track ->
                    if (track.isLocked) track
                    else track.copy(
                        clips = track.clips.map { clip ->
                            if (clip.id == clipId) transform(clip) else clip
                        }
                    )
                }
            )
        }
    }

    fun updateClipTransform(clipId: String, transformConfig: TransformConfig) =
        updateClip(clipId) { it.copy(transform = transformConfig) }

    fun updateClipSpeed(clipId: String, speed: Float) =
        updateClip(clipId) { clip ->
            val clamped = speed.coerceIn(0.25f, 4.0f)
            val newDur = ((clip.trimEndMs - clip.trimStartMs) / clamped).toLong().coerceAtLeast(250L)
            clip.copy(speed = clamped, durationMs = newDur)
        }

    fun updateClipVelocityCurve(clipId: String, curve: VelocityCurve) =
        updateClip(clipId) { it.copy(velocityCurve = curve) }

    fun updateClipEffects(clipId: String, effects: List<AppliedEffect>) =
        updateClip(clipId) { it.copy(effects = effects) }

    fun updateClipFilter(clipId: String, filter: AppliedFilter?) =
        updateClip(clipId) { it.copy(filter = filter) }

    fun updateClipKeyframes(clipId: String, keyframes: List<Keyframe>) =
        updateClip(clipId) { it.copy(keyframes = keyframes) }

    fun updateClipTransitionIn(clipId: String, transition: TransitionConfig) =
        updateClip(clipId) { it.copy(transitionIn = transition) }

    fun updateClipTransitionOut(clipId: String, transition: TransitionConfig) =
        updateClip(clipId) { it.copy(transitionOut = transition) }

    fun updateClipText(clipId: String, textConfig: TextStyleConfig) =
        updateClip(clipId) { it.copy(textConfig = textConfig, name = textConfig.text.take(20).ifBlank { "Text" }) }

    fun updateClipShape(clipId: String, shapeConfig: ShapeConfig) =
        updateClip(clipId) { it.copy(shapeConfig = shapeConfig) }

    fun updateClipAudio(clipId: String, audioConfig: AudioClipConfig) =
        updateClip(clipId) { it.copy(audioConfig = audioConfig) }

    fun setBeatMarkers(markersMs: List<Long>) {
        commitProject { it.copy(beatMarkersMs = markersMs.distinct().sorted()) }
    }

    fun toggleBeatMarkerAt(timeMs: Long) {
        commitProject { proj ->
            val existing = proj.beatMarkersMs.firstOrNull { abs(it - timeMs) < 120L }
            val updated = if (existing != null) {
                proj.beatMarkersMs - existing
            } else {
                (proj.beatMarkersMs + timeMs).sorted()
            }
            proj.copy(beatMarkersMs = updated)
        }
    }

    fun setThumbnailPath(path: String) {
        commitProject { it.copy(thumbnailPath = path) }
    }

    private fun snapTimeIfEnabled(timeMs: Long, markers: List<Long>): Long {
        if (!_state.value.snapToMarkers || markers.isEmpty()) return timeMs
        val nearest = markers.minByOrNull { abs(it - timeMs) } ?: return timeMs
        return if (abs(nearest - timeMs) <= 180L) nearest else timeMs
    }
}
