package com.vyora.editor.engine.animation

import com.vyora.editor.data.model.VelocityCurve
import com.vyora.editor.data.model.VelocityPoint

object VelocityCurveEngine {

    val presets: List<VelocityCurve> = listOf(
        VelocityCurve(
            presetName = "Normal",
            points = listOf(VelocityPoint(0f, 1f), VelocityPoint(1f, 1f))
        ),
        VelocityCurve(
            presetName = "Slow Motion",
            points = listOf(VelocityPoint(0f, 0.5f), VelocityPoint(1f, 0.5f))
        ),
        VelocityCurve(
            presetName = "Fast Motion",
            points = listOf(VelocityPoint(0f, 2.0f), VelocityPoint(1f, 2.0f))
        ),
        VelocityCurve(
            presetName = "JJ Beat Drop",
            points = listOf(
                VelocityPoint(0f, 2.2f),
                VelocityPoint(0.28f, 2.6f),
                VelocityPoint(0.45f, 0.45f),
                VelocityPoint(0.85f, 0.65f),
                VelocityPoint(1f, 1.4f)
            ),
            smoothing = 0.7f
        ),
        VelocityCurve(
            presetName = "Smooth Ramp In",
            points = listOf(
                VelocityPoint(0f, 0.4f),
                VelocityPoint(0.35f, 1.0f),
                VelocityPoint(0.75f, 2.2f),
                VelocityPoint(1f, 1.0f)
            ),
            smoothing = 0.8f
        ),
        VelocityCurve(
            presetName = "Velocity Flash",
            points = listOf(
                VelocityPoint(0f, 3.0f),
                VelocityPoint(0.2f, 0.4f),
                VelocityPoint(0.6f, 0.5f),
                VelocityPoint(0.85f, 2.5f),
                VelocityPoint(1f, 1.0f)
            ),
            smoothing = 0.6f
        )
    )

    fun speedAt(curve: VelocityCurve, normalizedTime: Float): Float {
        val pts = curve.points.sortedBy { it.normalizedTime }
        if (pts.isEmpty()) return 1f
        val t = normalizedTime.coerceIn(0f, 1f)
        if (t <= pts.first().normalizedTime) return pts.first().speedMultiplier
        if (t >= pts.last().normalizedTime) return pts.last().speedMultiplier

        for (i in 0 until pts.lastIndex) {
            val a = pts[i]
            val b = pts[i + 1]
            if (t in a.normalizedTime..b.normalizedTime) {
                val span = (b.normalizedTime - a.normalizedTime).coerceAtLeast(0.0001f)
                val localT = ((t - a.normalizedTime) / span).coerceIn(0f, 1f)
                val smoothT = localT * localT * (3f - 2f * localT)
                val mix = localT + (smoothT - localT) * curve.smoothing.coerceIn(0f, 1f)
                return (a.speedMultiplier + (b.speedMultiplier - a.speedMultiplier) * mix)
                    .coerceIn(0.1f, 4.0f)
            }
        }
        return 1f
    }

    fun averageSpeed(curve: VelocityCurve, samples: Int = 24): Float {
        if (curve.points.size < 2) return 1f
        var sum = 0f
        for (i in 0 until samples) {
            val t = i.toFloat() / (samples - 1).coerceAtLeast(1)
            sum += speedAt(curve, t)
        }
        return (sum / samples).coerceIn(0.2f, 4.0f)
    }
}
