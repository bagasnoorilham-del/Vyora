package com.vyora.editor.engine.animation

import com.vyora.editor.data.model.InterpolationType
import com.vyora.editor.data.model.Keyframe
import com.vyora.editor.data.model.KeyframeProperty
import kotlin.math.pow

object KeyframeEngine {

    fun evaluate(
        keyframes: List<Keyframe>,
        property: KeyframeProperty,
        timeMs: Long,
        defaultValue: Float
    ): Float {
        val relevant = keyframes
            .filter { it.property == property }
            .sortedBy { it.timeMs }
        if (relevant.isEmpty()) return defaultValue
        if (timeMs <= relevant.first().timeMs) return relevant.first().value
        if (timeMs >= relevant.last().timeMs) return relevant.last().value

        for (i in 0 until relevant.lastIndex) {
            val a = relevant[i]
            val b = relevant[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
                val rawT = (timeMs - a.timeMs).toFloat() / span.toFloat()
                val easedT = applyInterpolation(rawT.coerceIn(0f, 1f), b.interpolation)
                return a.value + (b.value - a.value) * easedT
            }
        }
        return defaultValue
    }

    fun applyInterpolation(t: Float, type: InterpolationType): Float {
        return when (type) {
            InterpolationType.LINEAR -> t
            InterpolationType.EASE_IN -> t * t * t
            InterpolationType.EASE_OUT -> 1f - (1f - t).pow(3)
            InterpolationType.EASE_IN_OUT -> {
                if (t < 0.5f) 4f * t * t * t
                else 1f - (-2f * t + 2f).pow(3) / 2f
            }
        }
    }
}
