package com.vyora.editor.engine.effects

import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.TextureOverlay
import com.google.common.collect.ImmutableList
import com.vyora.editor.data.model.FilterDefinition
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.VyoraProject

@UnstableApi
class EffectsEngine {

    fun buildMedia3EffectsForClip(
        clip: TimelineClip,
        project: VyoraProject,
        targetWidth: Int,
        targetHeight: Int,
        customFilters: List<FilterDefinition> = emptyList()
    ): List<Effect> {
        val result = mutableListOf<Effect>()

        // 1. Normalize frame size to project aspect ratio & export resolution
        result.add(
            Presentation.createForWidthAndHeight(
                targetWidth,
                targetHeight,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
        )

        // 2. Transform + Keyframes + Motion Effects + Motion Transitions
        result.add(
            VyoraMotionMatrixEffect(
                baseTransform = clip.transform,
                keyframes = clip.keyframes,
                effects = clip.effects,
                transitionIn = clip.transitionIn,
                clipDurationMs = clip.durationMs
            )
        )

        // 3. Color Effects + Filter Studio + Luminance Transitions
        val resolvedFilter = clip.filter?.let { FilterStudioCatalog.findById(it.filterId, customFilters) }
        result.add(
            VyoraRgbMatrixEffect(
                effects = clip.effects,
                filter = resolvedFilter,
                filterIntensity = clip.filter?.intensity ?: 0f,
                transitionIn = clip.transitionIn,
                transitionOut = clip.transitionOut,
                clipDurationMs = clip.durationMs
            )
        )

        // 4. Composite Overlay (Text layers, Shape layers, Vignette, Light Leak, Lens Flare, Grain)
        val textClips = project.tracks
            .filter { it.isVisible && it.type == TrackType.TEXT }
            .flatMap { it.clips }
        val shapeClips = project.tracks
            .filter { it.isVisible && it.type == TrackType.SHAPE }
            .flatMap { it.clips }
        val hasOverlayWork = textClips.isNotEmpty() || shapeClips.isNotEmpty() || clip.effects.any { it.isEnabled }
        if (hasOverlayWork) {
            val overlay = VyoraCompositeBitmapOverlay(
                width = targetWidth,
                height = targetHeight,
                textClips = textClips,
                shapeClips = shapeClips,
                activeOverlayEffects = clip.effects
            )
            result.add(OverlayEffect(ImmutableList.copyOf<TextureOverlay>(listOf(overlay))))
        }

        return result
    }
}
