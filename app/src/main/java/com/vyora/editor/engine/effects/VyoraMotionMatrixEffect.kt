package com.vyora.editor.engine.effects

import android.graphics.Matrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.KeyframeProperty
import com.vyora.editor.data.model.TransformConfig
import com.vyora.editor.data.model.TransitionConfig
import com.vyora.editor.data.model.TransitionType
import com.vyora.editor.engine.animation.KeyframeEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@UnstableApi
class VyoraMotionMatrixEffect(
    private val baseTransform: TransformConfig,
    private val keyframes: List<Keyframe>,
    private val effects: List<AppliedEffect>,
    private val transitionIn: TransitionConfig,
    private val clipDurationMs: Long
) : MatrixTransformation {

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val timeMs = presentationTimeUs / 1000L
        val timeSec = presentationTimeUs / 1_000_000.0

        var tx = KeyframeEngine.evaluate(keyframes, KeyframeProperty.POSITION_X, timeMs, baseTransform.positionX)
        var ty = KeyframeEngine.evaluate(keyframes, KeyframeProperty.POSITION_Y, timeMs, baseTransform.positionY)
        var sx = KeyframeEngine.evaluate(keyframes, KeyframeProperty.SCALE_X, timeMs, baseTransform.scaleX)
        var sy = KeyframeEngine.evaluate(keyframes, KeyframeProperty.SCALE_Y, timeMs, baseTransform.scaleY)
        var rot = KeyframeEngine.evaluate(keyframes, KeyframeProperty.ROTATION, timeMs, baseTransform.rotationDegrees)

        for (fx in effects) {
            if (!fx.isEnabled || fx.intensity <= 0f) continue
            val k = fx.intensity.coerceIn(0f, 1f)
            when (fx.type) {
                EffectType.SHAKE -> {
                    val freq = (fx.parameters["frequency"] ?: 12f).toDouble()
                    val amp = (fx.parameters["amplitude"] ?: 0.04f) * k
                    tx += (sin(timeSec * freq * 2.0 * PI) * amp).toFloat()
                    ty += (sin(timeSec * freq * 1.7 * PI + 1.1) * amp).toFloat()
                }
                EffectType.ZOOM -> {
                    val peak = fx.parameters["scalePeak"] ?: 1.18f
                    val norm = if (clipDurationMs > 0L) (timeMs.toFloat() / clipDurationMs).coerceIn(0f, 1f) else 0f
                    val z = 1f + (peak - 1f) * k * sin(norm * PI).toFloat()
                    sx *= z; sy *= z
                }
                EffectType.ROTATION -> {
                    val deg = (fx.parameters["degrees"] ?: 8f) * k
                    rot += (sin(timeSec * 2.0 * PI) * deg).toFloat()
                }
                EffectType.BOUNCE -> {
                    val freq = (fx.parameters["frequency"] ?: 4f).toDouble()
                    val height = (fx.parameters["height"] ?: 0.06f) * k
                    ty += (abs(sin(timeSec * freq * PI)) * height).toFloat()
                }
                EffectType.PULSE -> {
                    val bpm = (fx.parameters["bpm"] ?: 128f).toDouble()
                    val delta = (fx.parameters["scaleDelta"] ?: 0.1f) * k
                    val beatsPerSec = bpm / 60.0
                    val pulse = 1f + delta * abs(sin(timeSec * beatsPerSec * PI)).toFloat()
                    sx *= pulse; sy *= pulse
                }
                EffectType.SWING -> {
                    val freq = (fx.parameters["frequency"] ?: 2f).toDouble()
                    val angle = (fx.parameters["angle"] ?: 6f) * k
                    rot += (sin(timeSec * freq * 2.0 * PI) * angle).toFloat()
                }
                else -> Unit
            }
        }

        // Motion-based transition in
        if (transitionIn.type != TransitionType.NONE && transitionIn.durationMs > 0L && timeMs < transitionIn.durationMs) {
            val p = (timeMs.toFloat() / transitionIn.durationMs.toFloat()).coerceIn(0f, 1f)
            val ease = 1f - (1f - p) * (1f - p)
            when (transitionIn.type) {
                TransitionType.ZOOM, TransitionType.SMOOTH_ZOOM -> {
                    val z = 1f + (1f - ease) * 0.45f * transitionIn.intensity
                    sx *= z; sy *= z
                }
                TransitionType.SLIDE -> {
                    tx += (1f - ease) * 1.4f
                }
                TransitionType.SPIN -> {
                    rot += (1f - ease) * 180f * transitionIn.intensity
                }
                else -> Unit
            }
        }

        val matrix = Matrix()
        matrix.postScale(sx, sy)
        matrix.postRotate(rot)
        matrix.postTranslate(tx, ty)
        return matrix
    }
}
