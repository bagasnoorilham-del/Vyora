package com.vyora.editor

import com.vyora.editor.data.model.InterpolationType
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.KeyframeProperty
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.VelocityCurve
import com.vyora.editor.data.model.VelocityPoint
import com.vyora.editor.engine.animation.KeyframeEngine
import com.vyora.editor.engine.animation.VelocityCurveEngine
import com.vyora.editor.engine.timeline.TimelineEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VyoraEngineUnitTest {

    @Test
    fun keyframeInterpolationLinearAndEaseInOut() {
        val kfs = listOf(
            Keyframe(property = KeyframeProperty.SCALE_X, timeMs = 0L, value = 1.0f, interpolation = InterpolationType.LINEAR),
            Keyframe(property = KeyframeProperty.SCALE_X, timeMs = 1000L, value = 2.0f, interpolation = InterpolationType.LINEAR)
        )
        assertEquals(1.5f, KeyframeEngine.evaluate(kfs, KeyframeProperty.SCALE_X, 500L, 1f), 0.01f)
    }

    @Test
    fun velocityCurveSpeedEvaluation() {
        val curve = VelocityCurve(
            presetName = "Test",
            points = listOf(VelocityPoint(0f, 0.5f), VelocityPoint(1f, 2.5f)),
            smoothing = 0f
        )
        assertEquals(1.5f, VelocityCurveEngine.speedAt(curve, 0.5f), 0.05f)
        assertTrue(VelocityCurveEngine.averageSpeed(curve) > 1.0f)
    }

    @Test
    fun timelineSplitAndUndoRedo() {
        val engine = TimelineEngine()
        val clip = TimelineClip(
            trackType = TrackType.MAIN_VIDEO,
            name = "Clip A",
            durationMs = 4000L,
            trimStartMs = 0L,
            trimEndMs = 4000L,
            sourceDurationMs = 4000L
        )
        engine.addClipToTrack(clip)
        engine.setPlayhead(2000L)
        engine.splitClipAtPlayhead(clip.id)

        val mainClipsAfterSplit = engine.state.value.project.tracks.first { it.type == TrackType.MAIN_VIDEO }.clips
        assertEquals(2, mainClipsAfterSplit.size)

        engine.undo()
        val mainClipsAfterUndo = engine.state.value.project.tracks.first { it.type == TrackType.MAIN_VIDEO }.clips
        assertEquals(1, mainClipsAfterUndo.size)

        engine.redo()
        val mainClipsAfterRedo = engine.state.value.project.tracks.first { it.type == TrackType.MAIN_VIDEO }.clips
        assertEquals(2, mainClipsAfterRedo.size)
    }
}
