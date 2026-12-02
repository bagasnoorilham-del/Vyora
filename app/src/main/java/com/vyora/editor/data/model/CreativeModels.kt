package com.vyora.editor.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class EffectCategory(val displayName: String) {
    COLOR("Color"),
    BLUR("Blur"),
    LIGHT("Light"),
    DISTORTION("Distortion"),
    DETAIL("Detail"),
    MOTION("Motion")
}

@Serializable
enum class EffectSupportLevel {
    REALTIME_AND_EXPORT,
    PREVIEW_AND_EXPORT_APPROX,
    PREVIEW_ONLY_GLSL_STAGED
}

@Serializable
enum class EffectType(
    val displayName: String,
    val category: EffectCategory,
    val isPro: Boolean,
    val supportLevel: EffectSupportLevel,
    val defaultParams: Map<String, Float> = emptyMap()
) {
    // COLOR
    BRIGHTNESS("Brightness", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("value" to 0.15f)),
    CONTRAST("Contrast", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("value" to 0.2f)),
    EXPOSURE("Exposure", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("ev" to 0.25f)),
    SATURATION("Saturation", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("amount" to 0.2f)),
    TEMPERATURE("Temperature", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("kelvinShift" to 0.15f)),
    TINT("Tint", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("magentaShift" to 0.1f)),
    HUE("Hue", EffectCategory.COLOR, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("degrees" to 15f)),
    COLOR_BALANCE("Color Balance", EffectCategory.COLOR, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("red" to 0.05f, "green" to 0.0f, "blue" to 0.08f)),
    CURVES("Curves", EffectCategory.COLOR, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("shadows" to -0.05f, "midtones" to 0.05f, "highlights" to 0.1f)),

    // BLUR
    GAUSSIAN_BLUR("Gaussian Blur", EffectCategory.BLUR, false, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("radius" to 12f)),
    MOTION_BLUR("Motion Blur", EffectCategory.BLUR, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("shutter" to 0.6f, "angle" to 0f)),
    DIRECTIONAL_BLUR("Directional Blur", EffectCategory.BLUR, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("strength" to 0.4f, "angle" to 45f)),
    RADIAL_BLUR("Radial Blur", EffectCategory.BLUR, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("strength" to 0.35f)),
    ZOOM_BLUR("Zoom Blur", EffectCategory.BLUR, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("strength" to 0.45f)),

    // LIGHT
    GLOW("Glow", EffectCategory.LIGHT, false, EffectSupportLevel.PREVIEW_AND_EXPORT_APPROX, mapOf("threshold" to 0.6f, "radius" to 0.4f)),
    BLOOM("Bloom", EffectCategory.LIGHT, true, EffectSupportLevel.PREVIEW_AND_EXPORT_APPROX, mapOf("softness" to 0.5f)),
    VIGNETTE("Vignette", EffectCategory.LIGHT, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("strength" to 0.45f, "feather" to 0.6f)),
    LIGHT_LEAK("Light Leak", EffectCategory.LIGHT, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("warmth" to 0.6f)),
    LENS_FLARE("Lens Flare", EffectCategory.LIGHT, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("angle" to 30f, "brightness" to 0.5f)),

    // DISTORTION
    RGB_SPLIT("RGB Split", EffectCategory.DISTORTION, false, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("offset" to 0.35f)),
    CHROMATIC_ABERRATION("Chromatic Aberration", EffectCategory.DISTORTION, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("shift" to 0.3f)),
    WAVE_WARP("Wave Warp", EffectCategory.DISTORTION, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("frequency" to 4f, "amplitude" to 0.25f)),
    RIPPLE("Ripple", EffectCategory.DISTORTION, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("speed" to 1.2f, "radius" to 0.3f)),
    GLITCH("Glitch", EffectCategory.DISTORTION, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("blockSize" to 0.4f, "jitter" to 0.5f)),
    DISPLACEMENT("Displacement", EffectCategory.DISTORTION, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("scale" to 0.3f)),

    // DETAIL
    SHARPEN("Sharpen", EffectCategory.DETAIL, false, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("amount" to 0.35f)),
    FILM_GRAIN("Film Grain", EffectCategory.DETAIL, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("grain" to 0.25f)),
    NOISE("Noise", EffectCategory.DETAIL, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("amount" to 0.2f)),
    PIXELATE("Pixelate", EffectCategory.DETAIL, false, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("cellSize" to 12f)),
    EDGE_EFFECTS("Edge Effects", EffectCategory.DETAIL, true, EffectSupportLevel.PREVIEW_ONLY_GLSL_STAGED, mapOf("threshold" to 0.5f)),

    // MOTION
    SHAKE("Shake", EffectCategory.MOTION, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("frequency" to 12f, "amplitude" to 0.04f)),
    ZOOM("Zoom", EffectCategory.MOTION, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("scalePeak" to 1.18f)),
    ROTATION("Rotation", EffectCategory.MOTION, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("degrees" to 8f)),
    BOUNCE("Bounce", EffectCategory.MOTION, false, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("height" to 0.06f, "frequency" to 4f)),
    PULSE("Pulse", EffectCategory.MOTION, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("scaleDelta" to 0.1f, "bpm" to 128f)),
    SWING("Swing", EffectCategory.MOTION, true, EffectSupportLevel.REALTIME_AND_EXPORT, mapOf("angle" to 6f, "frequency" to 2f))
}

@Serializable
data class AppliedEffect(
    val id: String = UUID.randomUUID().toString(),
    val type: EffectType,
    val intensity: Float = 0.7f,
    val isEnabled: Boolean = true,
    val parameters: Map<String, Float> = type.defaultParams
)

@Serializable
enum class FilterCategory(val displayName: String) {
    CINEMATIC("Cinematic"),
    FILM("Film"),
    VINTAGE("Vintage"),
    MOODY("Moody"),
    WARM("Warm"),
    COLD("Cold"),
    DARK("Dark"),
    SOFT("Soft"),
    RETRO("Retro"),
    MONOCHROME("Monochrome"),
    AESTHETIC("Aesthetic")
}

@Serializable
data class FilterDefinition(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val isPro: Boolean = false,
    val swatchColorHex: Long,
    val redScale: Float = 1f,
    val greenScale: Float = 1f,
    val blueScale: Float = 1f,
    val contrast: Float = 0f,
    val brightness: Float = 0f,
    val saturation: Float = 0f,
    val isCustom: Boolean = false
)

@Serializable
data class AppliedFilter(
    val filterId: String,
    val name: String,
    val intensity: Float = 0.8f
)

@Serializable
enum class PresetCategory(val displayName: String) {
    JJ_COLLECTION("JJ Collection"),
    VELOCITY_COLLECTION("Velocity Collection"),
    SMOOTH_MOTION("Smooth Motion"),
    CINEMATIC("Cinematic"),
    AESTHETIC("Aesthetic"),
    SHAKE("Shake"),
    ZOOM("Zoom"),
    FLASH("Flash"),
    TYPOGRAPHY("Typography"),
    SOCIAL_MEDIA("Social Media")
}

@Serializable
data class VyoraPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val category: PresetCategory,
    val isPro: Boolean = false,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val lastUsedAtMs: Long = 0L,
    val effects: List<AppliedEffect> = emptyList(),
    val filter: AppliedFilter? = null,
    val velocityCurve: VelocityCurve? = null,
    val transition: TransitionConfig? = null,
    val textStyle: TextStyleConfig? = null,
    val formatVersion: Int = 1
)

@Serializable
enum class JJPresetType(val displayName: String, val description: String, val isPro: Boolean = false) {
    JJ_SMOOTH("JJ Smooth", "Soft zoom & gentle velocity dip on beat", false),
    JJ_VELOCITY("JJ Velocity", "Sharp ramp-up with slow-motion drop", false),
    JJ_FLASH("JJ Flash", "High-exposure flash pulse synced to beat", false),
    JJ_SHAKE("JJ Shake", "Micro camera impact shake on every beat", false),
    JJ_CINEMATIC("JJ Cinematic", "Deep moody grade with subtle push-in", true),
    JJ_SLOW("JJ Slow", "Dreamy 0.5x slow velocity with fade", false),
    JJ_ZOOM("JJ Zoom", "Punchy 1.25x beat zoom with snap back", true)
}

@Serializable
enum class ExportResolution(val label: String, val heightPx: Int, val isPro: Boolean = false) {
    HD_720P("720p HD", 720, false),
    FHD_1080P("1080p Full HD", 1080, false)
}

@Serializable
data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 30,
    val bitrateMbps: Int = 12,
    val includeWatermark: Boolean = false
)

@Serializable
data class ExportHistoryRecord(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val projectName: String,
    val outputPath: String,
    val contentUri: String?,
    val resolutionLabel: String,
    val fps: Int,
    val bitrateMbps: Int,
    val fileSizeBytes: Long,
    val exportedAtMs: Long = System.currentTimeMillis()
)
