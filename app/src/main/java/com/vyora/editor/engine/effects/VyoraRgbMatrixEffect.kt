package com.vyora.editor.engine.effects

import android.opengl.Matrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbMatrix
import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.FilterDefinition
import com.vyora.editor.data.model.TransitionConfig
import com.vyora.editor.data.model.TransitionType
import kotlin.math.cos
import kotlin.math.sin

@UnstableApi
class VyoraRgbMatrixEffect(
    private val effects: List<AppliedEffect>,
    private val filter: FilterDefinition?,
    private val filterIntensity: Float,
    private val transitionIn: TransitionConfig,
    private val transitionOut: TransitionConfig,
    private val clipDurationMs: Long
) : RgbMatrix {

    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)

        var rScale = 1f
        var gScale = 1f
        var bScale = 1f
        var brightness = 0f
        var contrast = 1f
        var saturation = 1f

        if (filter != null && filterIntensity > 0f) {
            val k = filterIntensity.coerceIn(0f, 1f)
            rScale *= 1f + (filter.redScale - 1f) * k
            gScale *= 1f + (filter.greenScale - 1f) * k
            bScale *= 1f + (filter.blueScale - 1f) * k
            brightness += filter.brightness * k
            contrast *= 1f + filter.contrast * k
            saturation *= (1f + filter.saturation * k).coerceAtLeast(0f)
        }

        for (fx in effects) {
            if (!fx.isEnabled || fx.intensity <= 0f) continue
            val k = fx.intensity.coerceIn(0f, 1f)
            when (fx.type) {
                EffectType.BRIGHTNESS -> brightness += (fx.parameters["value"] ?: 0.15f) * k
                EffectType.CONTRAST -> contrast *= 1f + (fx.parameters["value"] ?: 0.2f) * k
                EffectType.EXPOSURE -> {
                    val ev = (fx.parameters["ev"] ?: 0.25f) * k
                    val gain = 1f + ev * 0.8f
                    rScale *= gain; gScale *= gain; bScale *= gain
                }
                EffectType.SATURATION -> saturation *= (1f + (fx.parameters["amount"] ?: 0.2f) * k).coerceAtLeast(0f)
                EffectType.TEMPERATURE -> {
                    val shift = (fx.parameters["kelvinShift"] ?: 0.15f) * k
                    rScale *= 1f + shift * 0.45f
                    bScale *= 1f - shift * 0.45f
                }
                EffectType.TINT -> {
                    val shift = (fx.parameters["magentaShift"] ?: 0.1f) * k
                    gScale *= 1f - shift * 0.35f
                    bScale *= 1f + shift * 0.2f
                }
                EffectType.HUE -> {
                    val rad = Math.toRadians(((fx.parameters["degrees"] ?: 15f) * k).toDouble())
                    rScale *= (1f + 0.15f * sin(rad).toFloat())
                    bScale *= (1f + 0.15f * cos(rad).toFloat() - 0.15f)
                }
                EffectType.COLOR_BALANCE -> {
                    rScale *= 1f + (fx.parameters["red"] ?: 0.05f) * k
                    gScale *= 1f + (fx.parameters["green"] ?: 0f) * k
                    bScale *= 1f + (fx.parameters["blue"] ?: 0.08f) * k
                }
                EffectType.CURVES -> {
                    val mid = (fx.parameters["midtones"] ?: 0.05f) * k
                    val hi = (fx.parameters["highlights"] ?: 0.1f) * k
                    brightness += mid * 0.5f
                    contrast *= 1f + hi * 0.4f
                }
                EffectType.GLOW, EffectType.BLOOM -> {
                    brightness += 0.08f * k
                    contrast *= 1f + 0.06f * k
                }
                else -> Unit
            }
        }

        // Transitions affecting luminance/exposure
        val timeMs = presentationTimeUs / 1000L
        if (transitionIn.type != TransitionType.NONE && transitionIn.durationMs > 0L && timeMs < transitionIn.durationMs) {
            val progress = (timeMs.toFloat() / transitionIn.durationMs.toFloat()).coerceIn(0f, 1f)
            when (transitionIn.type) {
                TransitionType.FADE -> {
                    rScale *= progress; gScale *= progress; bScale *= progress
                }
                TransitionType.FLASH -> {
                    brightness += (1f - progress) * 0.85f * transitionIn.intensity
                }
                else -> Unit
            }
        }
        val outStart = (clipDurationMs - transitionOut.durationMs).coerceAtLeast(0L)
        if (transitionOut.type != TransitionType.NONE && transitionOut.durationMs > 0L && timeMs > outStart) {
            val progress = ((clipDurationMs - timeMs).toFloat() / transitionOut.durationMs.toFloat()).coerceIn(0f, 1f)
            when (transitionOut.type) {
                TransitionType.FADE -> {
                    rScale *= progress; gScale *= progress; bScale *= progress
                }
                TransitionType.FLASH -> {
                    brightness += (1f - progress) * 0.85f * transitionOut.intensity
                }
                else -> Unit
            }
        }

        // Apply saturation via standard Rec.709 luminance weights
        val invSat = 1f - saturation
        val lr = 0.2126f * invSat
        val lg = 0.7152f * invSat
        val lb = 0.0722f * invSat

        val offset = brightness + 0.5f * (1f - contrast)

        // Column-major 4x4 matrix
        m[0] = (lr + saturation) * rScale * contrast
        m[1] = lr * gScale * contrast
        m[2] = lr * bScale * contrast
        m[3] = 0f

        m[4] = lg * rScale * contrast
        m[5] = (lg + saturation) * gScale * contrast
        m[6] = lg * bScale * contrast
        m[7] = 0f

        m[8] = lb * rScale * contrast
        m[9] = lb * gScale * contrast
        m[10] = (lb + saturation) * bScale * contrast
        m[11] = 0f

        m[12] = offset
        m[13] = offset
        m[14] = offset
        m[15] = 1f

        return m
    }
}
