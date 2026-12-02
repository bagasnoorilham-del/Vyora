package com.vyora.editor.engine.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.ShapeType
import com.vyora.editor.data.model.TextAlignMode
import com.vyora.editor.data.model.TextAnimationType
import com.vyora.editor.data.model.TimelineClip
import com.vyora.editor.data.model.VyoraFontStyle
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@UnstableApi
class VyoraCompositeBitmapOverlay(
    private val width: Int,
    private val height: Int,
    private val textClips: List<TimelineClip>,
    private val shapeClips: List<TimelineClip>,
    private val activeOverlayEffects: List<AppliedEffect>
) : BitmapOverlay() {

    private var cachedBitmap: Bitmap? = null

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = presentationTimeUs / 1000L
        val bmp = cachedBitmap?.takeIf { !it.isRecycled && it.width == width && it.height == height }
            ?: Bitmap.createBitmap(width.coerceAtLeast(64), height.coerceAtLeast(64), Bitmap.Config.ARGB_8888).also {
                cachedBitmap = it
            }
        bmp.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bmp)

        // 1. Light & Detail overlay effects (Vignette, Light Leak, Lens Flare, Film Grain, Noise)
        drawOverlayEffects(canvas, timeMs)

        // 2. Shape clips active at timestamp
        for (clip in shapeClips) {
            if (timeMs in clip.startTimeMs..clip.endTimeMs) {
                drawShapeClip(canvas, clip)
            }
        }

        // 3. Text clips active at timestamp
        for (clip in textClips) {
            if (timeMs in clip.startTimeMs..clip.endTimeMs) {
                drawTextClip(canvas, clip, timeMs - clip.startTimeMs)
            }
        }

        return bmp
    }

    private fun drawOverlayEffects(canvas: Canvas, timeMs: Long) {
        for (fx in activeOverlayEffects) {
            if (!fx.isEnabled || fx.intensity <= 0f) continue
            val k = fx.intensity.coerceIn(0f, 1f)
            when (fx.type) {
                EffectType.VIGNETTE -> {
                    val strength = (fx.parameters["strength"] ?: 0.45f) * k
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val radius = (min(width, height) * 0.72f).coerceAtLeast(1f)
                    paint.shader = RadialGradient(
                        width / 2f,
                        height / 2f,
                        radius,
                        intArrayOf(Color.TRANSPARENT, Color.argb((strength * 210).toInt().coerceIn(0, 230), 0, 0, 0)),
                        floatArrayOf(0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                }
                EffectType.LIGHT_LEAK -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val alpha = (k * 120).toInt().coerceIn(0, 160)
                    paint.shader = RadialGradient(
                        width * 0.85f,
                        height * 0.18f,
                        width * 0.65f,
                        intArrayOf(Color.argb(alpha, 245, 166, 115), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                }
                EffectType.LENS_FLARE -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val alpha = (k * 135).toInt().coerceIn(0, 180)
                    paint.shader = RadialGradient(
                        width * 0.25f,
                        height * 0.22f,
                        width * 0.4f,
                        intArrayOf(Color.argb(alpha, 235, 225, 255), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                }
                EffectType.FILM_GRAIN, EffectType.NOISE -> {
                    val paint = Paint()
                    val rng = Random(timeMs / 33L)
                    val count = (450 * k).toInt().coerceIn(40, 700)
                    paint.color = Color.argb((k * 55).toInt().coerceIn(10, 80), 240, 240, 240)
                    for (i in 0 until count) {
                        val px = rng.nextFloat() * width
                        val py = rng.nextFloat() * height
                        canvas.drawRect(px, py, px + 2f, py + 2f, paint)
                    }
                }
                else -> Unit
            }
        }
    }

    private fun drawShapeClip(canvas: Canvas, clip: TimelineClip) {
        val cfg = clip.shapeConfig ?: return
        val cx = width * (0.5f + clip.transform.positionX * 0.5f)
        val cy = height * (0.5f - clip.transform.positionY * 0.5f)
        val boxW = width * 0.36f * clip.transform.scaleX
        val boxH = height * 0.14f * clip.transform.scaleY

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cfg.fillColorHex.toInt()
            alpha = (clip.transform.opacity * 255).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cfg.strokeColorHex.toInt()
            strokeWidth = cfg.strokeWidth
            style = Paint.Style.STROKE
        }

        canvas.save()
        canvas.rotate(clip.transform.rotationDegrees, cx, cy)
        val rect = RectF(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f)
        when (cfg.shapeType) {
            ShapeType.RECTANGLE -> {
                canvas.drawRect(rect, fillPaint)
                if (cfg.strokeWidth > 0f) canvas.drawRect(rect, strokePaint)
            }
            ShapeType.ROUNDED_CARD -> {
                canvas.drawRoundRect(rect, cfg.cornerRadius, cfg.cornerRadius, fillPaint)
                if (cfg.strokeWidth > 0f) canvas.drawRoundRect(rect, cfg.cornerRadius, cfg.cornerRadius, strokePaint)
            }
            ShapeType.CIRCLE -> {
                val r = min(boxW, boxH) / 2f
                canvas.drawCircle(cx, cy, r, fillPaint)
                if (cfg.strokeWidth > 0f) canvas.drawCircle(cx, cy, r, strokePaint)
            }
            ShapeType.LINE -> {
                canvas.drawLine(rect.left, cy, rect.right, cy, strokePaint.apply { strokeWidth = cfg.strokeWidth.coerceAtLeast(4f) })
            }
        }
        canvas.restore()
    }

    private fun drawTextClip(canvas: Canvas, clip: TimelineClip, localTimeMs: Long) {
        val cfg = clip.textConfig ?: return
        val animDur = cfg.animationDurationMs.coerceAtLeast(1L)
        val progress = (localTimeMs.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)

        var alphaScale = clip.transform.opacity
        var scaleFactor = 1f
        var offsetY = 0f
        var displayText = cfg.text

        when (cfg.animation) {
            TextAnimationType.NONE -> Unit
            TextAnimationType.FADE -> alphaScale *= progress
            TextAnimationType.SLIDE -> {
                alphaScale *= progress
                offsetY = (1f - progress) * height * 0.08f
            }
            TextAnimationType.ZOOM -> scaleFactor = 0.5f + 0.5f * progress
            TextAnimationType.POP -> scaleFactor = if (progress < 0.7f) progress / 0.7f * 1.15f else 1.15f - ((progress - 0.7f) / 0.3f) * 0.15f
            TextAnimationType.BOUNCE -> offsetY = -abs(sin(progress * Math.PI * 2.0)).toFloat() * (1f - progress) * 40f
            TextAnimationType.TYPEWRITER -> {
                val chars = (cfg.text.length * progress).toInt().coerceIn(0, cfg.text.length)
                displayText = cfg.text.substring(0, chars)
            }
        }

        val typeface = when (cfg.fontStyle) {
            VyoraFontStyle.SANS_CLEAN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            VyoraFontStyle.SERIF_EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            VyoraFontStyle.MONO_TECH -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            VyoraFontStyle.CONDENSED_BOLD -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            VyoraFontStyle.DISPLAY_MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
            VyoraFontStyle.LIGHT_MINIMAL -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cfg.textColorHex.toInt()
            alpha = (alphaScale * 255).toInt().coerceIn(0, 255)
            textSize = cfg.fontSizeSp * (width / 360f) * scaleFactor * clip.transform.scaleX
            letterSpacing = cfg.letterSpacing
            this.typeface = typeface
            textAlign = when (cfg.alignment) {
                TextAlignMode.LEFT -> Paint.Align.LEFT
                TextAlignMode.CENTER -> Paint.Align.CENTER
                TextAlignMode.RIGHT -> Paint.Align.RIGHT
            }
            if (cfg.shadowRadius > 0f) {
                setShadowLayer(cfg.shadowRadius, 0f, 2f, Color.argb(180, 0, 0, 0))
            }
        }

        val cx = width * (0.5f + clip.transform.positionX * 0.5f)
        val cy = height * (if (cfg.isSubtitle) 0.85f else 0.5f - clip.transform.positionY * 0.5f) + offsetY

        canvas.save()
        canvas.rotate(clip.transform.rotationDegrees, cx, cy)

        if (Color.alpha(cfg.backgroundColorHex.toInt()) > 0 && displayText.isNotEmpty()) {
            val textW = textPaint.measureText(displayText)
            val pad = 24f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cfg.backgroundColorHex.toInt() }
            val rect = RectF(cx - textW / 2f - pad, cy - textPaint.textSize - pad / 2f, cx + textW / 2f + pad, cy + pad)
            canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
        }

        if (cfg.strokeWidth > 0f) {
            val strokePaint = Paint(textPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = cfg.strokeWidth * 2f
                color = cfg.strokeColorHex.toInt()
                clearShadowLayer()
            }
            canvas.drawText(displayText, cx, cy, strokePaint)
        }

        canvas.drawText(displayText, cx, cy, textPaint)
        canvas.restore()
    }
}
