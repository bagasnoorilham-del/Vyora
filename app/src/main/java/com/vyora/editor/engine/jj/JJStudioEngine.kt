package com.vyora.editor.engine.jj

import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.AppliedFilter
import com.vyora.editor.data.model.AspectRatio
import com.vyora.editor.data.model.AudioClipConfig
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.JJPresetType
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TimelineTrack
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.TransitionConfig
import com.vyora.editor.data.model.TransitionType
import com.vyora.editor.data.model.VelocityCurve
import com.vyora.editor.data.model.VelocityPoint
import com.vyora.editor.data.model.VyoraProject
import java.util.UUID

class JJStudioEngine {

    fun buildBeatSyncedProject(
        projectName: String,
        sourceClips: List<TimelineClip>,
        audioUri: String?,
        audioDurationMs: Long,
        waveformSamples: List<Float>,
        beatMarkersMs: List<Long>,
        preset: JJPresetType,
        beatIntensity: Float,
        velocityStrength: Float
    ): VyoraProject {
        val safeBeats = if (beatMarkersMs.size >= 2) {
            beatMarkersMs.sorted()
        } else {
            // Fallback evenly spaced 500ms beats (120 BPM) if no audio beats were detected
            val total = audioDurationMs.coerceAtLeast((sourceClips.size * 1500L).coerceAtLeast(4000L))
            (0L..total step 500L).toList()
        }

        val arrangedClips = mutableListOf<TimelineClip>()
        val intensity = beatIntensity.coerceIn(0.1f, 1.0f)
        val velScale = velocityStrength.coerceIn(0.2f, 1.5f)

        val clipCount = sourceClips.size.coerceAtLeast(1)
        val intervals = (0 until (safeBeats.size - 1).coerceAtLeast(clipCount)).map { idx ->
            val start = safeBeats.getOrElse(idx) { idx * 500L }
            val end = safeBeats.getOrElse(idx + 1) { start + 500L }
            Pair(start, (end - start).coerceAtLeast(280L))
        }

        intervals.forEachIndexed { idx, (startMs, durMs) ->
            val template = sourceClips[idx % clipCount]
            val (effects, filter, transition, curve) = buildPresetConfig(preset, intensity, velScale)
            arrangedClips.add(
                template.copy(
                    id = UUID.randomUUID().toString(),
                    trackType = TrackType.MAIN_VIDEO,
                    startTimeMs = startMs,
                    durationMs = durMs,
                    trimStartMs = 0L,
                    trimEndMs = durMs.coerceAtMost(template.sourceDurationMs.coerceAtLeast(durMs)),
                    effects = effects,
                    filter = filter,
                    transitionIn = transition,
                    velocityCurve = curve
                )
            )
        }

        val audioClips = if (!audioUri.isNullOrBlank()) {
            val totalDur = arrangedClips.maxOfOrNull { it.endTimeMs } ?: audioDurationMs
            listOf(
                TimelineClip(
                    trackType = TrackType.AUDIO,
                    name = "JJ Audio Track",
                    mediaUri = audioUri,
                    startTimeMs = 0L,
                    durationMs = totalDur,
                    trimStartMs = 0L,
                    trimEndMs = totalDur,
                    sourceDurationMs = audioDurationMs.coerceAtLeast(totalDur),
                    audioConfig = AudioClipConfig(
                        volume = 1f,
                        waveformSamples = waveformSamples,
                        beatMarkersMs = safeBeats
                    )
                )
            )
        } else emptyList()

        return VyoraProject(
            name = projectName.ifBlank { "JJ Studio Edit" },
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            beatMarkersMs = safeBeats,
            tracks = listOf(
                TimelineTrack(type = TrackType.MAIN_VIDEO, name = "Main Video", clips = arrangedClips),
                TimelineTrack(type = TrackType.OVERLAY, name = "Overlay"),
                TimelineTrack(type = TrackType.TEXT, name = "Text"),
                TimelineTrack(type = TrackType.AUDIO, name = "Audio", clips = audioClips)
            )
        )
    }

    private fun buildPresetConfig(
        preset: JJPresetType,
        intensity: Float,
        velScale: Float
    ): PresetBundle {
        return when (preset) {
            JJPresetType.JJ_SMOOTH -> PresetBundle(
                effects = listOf(AppliedEffect(type = EffectType.ZOOM, intensity = 0.55f * intensity)),
                filter = AppliedFilter("aes_lilac", "Vyora Lilac", 0.45f),
                transition = TransitionConfig(TransitionType.SMOOTH_ZOOM, 280L, intensity),
                curve = VelocityCurve("JJ Smooth", listOf(VelocityPoint(0f, 1.4f * velScale), VelocityPoint(0.5f, 0.7f), VelocityPoint(1f, 1.1f)), 0.85f)
            )
            JJPresetType.JJ_VELOCITY -> PresetBundle(
                effects = listOf(
                    AppliedEffect(type = EffectType.ZOOM, intensity = 0.65f * intensity),
                    AppliedEffect(type = EffectType.CONTRAST, intensity = 0.35f * intensity)
                ),
                filter = null,
                transition = TransitionConfig(TransitionType.ZOOM, 220L, intensity),
                curve = VelocityCurve("JJ Velocity", listOf(VelocityPoint(0f, 2.4f * velScale), VelocityPoint(0.35f, 0.45f), VelocityPoint(1f, 1.6f)), 0.7f)
            )
            JJPresetType.JJ_FLASH -> PresetBundle(
                effects = listOf(AppliedEffect(type = EffectType.EXPOSURE, intensity = 0.4f * intensity)),
                filter = null,
                transition = TransitionConfig(TransitionType.FLASH, 240L, intensity),
                curve = VelocityCurve("JJ Flash", listOf(VelocityPoint(0f, 1.8f * velScale), VelocityPoint(0.4f, 0.8f), VelocityPoint(1f, 1.0f)))
            )
            JJPresetType.JJ_SHAKE -> PresetBundle(
                effects = listOf(
                    AppliedEffect(type = EffectType.SHAKE, intensity = 0.85f * intensity),
                    AppliedEffect(type = EffectType.PULSE, intensity = 0.5f * intensity)
                ),
                filter = null,
                transition = TransitionConfig(TransitionType.ZOOM, 200L, intensity),
                curve = VelocityCurve("JJ Shake", listOf(VelocityPoint(0f, 1.6f * velScale), VelocityPoint(1f, 1.0f)))
            )
            JJPresetType.JJ_CINEMATIC -> PresetBundle(
                effects = listOf(
                    AppliedEffect(type = EffectType.VIGNETTE, intensity = 0.6f * intensity),
                    AppliedEffect(type = EffectType.ZOOM, intensity = 0.35f * intensity)
                ),
                filter = AppliedFilter("cin_obsidian", "Obsidian Cine", 0.8f),
                transition = TransitionConfig(TransitionType.FADE, 320L, intensity),
                curve = VelocityCurve("JJ Cine", listOf(VelocityPoint(0f, 0.9f), VelocityPoint(1f, 0.8f)))
            )
            JJPresetType.JJ_SLOW -> PresetBundle(
                effects = listOf(AppliedEffect(type = EffectType.SWING, intensity = 0.35f * intensity)),
                filter = AppliedFilter("soft_pastel", "Soft Silk", 0.5f),
                transition = TransitionConfig(TransitionType.FADE, 360L, intensity),
                curve = VelocityCurve("JJ Slow", listOf(VelocityPoint(0f, 0.5f), VelocityPoint(1f, 0.55f)))
            )
            JJPresetType.JJ_ZOOM -> PresetBundle(
                effects = listOf(
                    AppliedEffect(type = EffectType.ZOOM, intensity = 0.95f * intensity),
                    AppliedEffect(type = EffectType.PULSE, intensity = 0.65f * intensity)
                ),
                filter = null,
                transition = TransitionConfig(TransitionType.SMOOTH_ZOOM, 240L, intensity),
                curve = VelocityCurve("JJ Zoom", listOf(VelocityPoint(0f, 2.0f * velScale), VelocityPoint(0.4f, 0.6f), VelocityPoint(1f, 1.2f)))
            )
        }
    }

    private data class PresetBundle(
        val effects: List<AppliedEffect>,
        val filter: AppliedFilter?,
        val transition: TransitionConfig,
        val curve: VelocityCurve
    )
}
