package com.vyora.editor.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatio(val label: String, val widthRatio: Int, val heightRatio: Int) {
    PORTRAIT_9_16("9:16", 9, 16),
    LANDSCAPE_16_9("16:9", 16, 9),
    SQUARE_1_1("1:1", 1, 1),
    SOCIAL_4_5("4:5", 4, 5);

    fun resolutionFor(heightBase: Int): Pair<Int, Int> {
        return when (this) {
            PORTRAIT_9_16 -> Pair(heightBase, (heightBase * 16) / 9)
            LANDSCAPE_16_9 -> Pair((heightBase * 16) / 9, heightBase)
            SQUARE_1_1 -> Pair(heightBase, heightBase)
            SOCIAL_4_5 -> Pair(heightBase, (heightBase * 5) / 4)
        }.let { (w, h) ->
            // Ensure even dimensions for H.264 encoder compatibility
            Pair(w - (w % 2), h - (h % 2))
        }
    }
}

@Serializable
enum class TrackType(val displayName: String) {
    MAIN_VIDEO("Main Video"),
    OVERLAY("Overlay"),
    IMAGE("Image"),
    TEXT("Text"),
    AUDIO("Audio"),
    SHAPE("Shape")
}

@Serializable
enum class KeyframeProperty(val displayName: String) {
    POSITION_X("Position X"),
    POSITION_Y("Position Y"),
    SCALE_X("Scale X"),
    SCALE_Y("Scale Y"),
    ROTATION("Rotation"),
    OPACITY("Opacity"),
    BLUR_INTENSITY("Blur"),
    EFFECT_INTENSITY("Effect"),
    TEXT_SIZE("Text Size")
}

@Serializable
enum class InterpolationType(val displayName: String) {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In Out")
}

@Serializable
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val property: KeyframeProperty,
    val timeMs: Long,
    val value: Float,
    val interpolation: InterpolationType = InterpolationType.EASE_IN_OUT
)

@Serializable
data class VelocityPoint(
    val normalizedTime: Float, // 0.0f .. 1.0f
    val speedMultiplier: Float // 0.1f .. 4.0f
)

@Serializable
data class VelocityCurve(
    val presetName: String = "Normal",
    val points: List<VelocityPoint> = listOf(
        VelocityPoint(0f, 1f),
        VelocityPoint(1f, 1f)
    ),
    val smoothing: Float = 0.5f
)

@Serializable
data class TransformConfig(
    val positionX: Float = 0f,
    val positionY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1f
)

@Serializable
enum class TextAnimationType(val displayName: String) {
    NONE("None"),
    FADE("Fade"),
    SLIDE("Slide"),
    ZOOM("Zoom"),
    TYPEWRITER("Typewriter"),
    POP("Pop"),
    BOUNCE("Bounce")
}

@Serializable
enum class TextAlignMode(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
enum class VyoraFontStyle(val displayName: String) {
    SANS_CLEAN("Sans Clean"),
    SERIF_EDITORIAL("Serif Editorial"),
    MONO_TECH("Mono Tech"),
    CONDENSED_BOLD("Condensed Bold"),
    DISPLAY_MODERN("Display Modern"),
    LIGHT_MINIMAL("Light Minimal")
}

@Serializable
data class TextStyleConfig(
    val text: String = "VYORA",
    val fontStyle: VyoraFontStyle = VyoraFontStyle.SANS_CLEAN,
    val fontSizeSp: Float = 36f,
    val letterSpacing: Float = 0.04f,
    val alignment: TextAlignMode = TextAlignMode.CENTER,
    val textColorHex: Long = 0xFFF4F4F4,
    val strokeColorHex: Long = 0xFF111111,
    val strokeWidth: Float = 0f,
    val shadowRadius: Float = 4f,
    val backgroundColorHex: Long = 0x00000000,
    val animation: TextAnimationType = TextAnimationType.FADE,
    val animationDurationMs: Long = 500L,
    val isSubtitle: Boolean = false
)

@Serializable
enum class ShapeType(val displayName: String) {
    RECTANGLE("Rectangle"),
    CIRCLE("Circle"),
    ROUNDED_CARD("Rounded Card"),
    LINE("Divider Line")
}

@Serializable
data class ShapeConfig(
    val shapeType: ShapeType = ShapeType.ROUNDED_CARD,
    val fillColorHex: Long = 0xFFA99ACB,
    val strokeColorHex: Long = 0xFFF4F4F4,
    val strokeWidth: Float = 2f,
    val cornerRadius: Float = 16f
)

@Serializable
data class AudioClipConfig(
    val volume: Float = 1f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val isMuted: Boolean = false,
    val syncOffsetMs: Long = 0L,
    val waveformSamples: List<Float> = emptyList(),
    val beatMarkersMs: List<Long> = emptyList()
)

@Serializable
enum class TransitionType(val displayName: String, val isPro: Boolean = false) {
    NONE("None", false),
    FADE("Fade", false),
    ZOOM("Zoom", false),
    BLUR("Blur", false),
    FLASH("Flash", false),
    SLIDE("Slide", false),
    SPIN("Spin", true),
    WIPE("Wipe", false),
    GLITCH("Glitch", true),
    SMOOTH_ZOOM("Smooth Zoom", true),
    CUSTOM("Custom Transition", true)
}

@Serializable
data class TransitionConfig(
    val type: TransitionType = TransitionType.NONE,
    val durationMs: Long = 400L,
    val intensity: Float = 0.75f
)

@Serializable
data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val trackType: TrackType,
    val name: String,
    val mediaUri: String? = null,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 3000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 3000L,
    val sourceDurationMs: Long = 3000L,
    val speed: Float = 1f,
    val velocityCurve: VelocityCurve = VelocityCurve(),
    val transform: TransformConfig = TransformConfig(),
    val effects: List<AppliedEffect> = emptyList(),
    val filter: AppliedFilter? = null,
    val keyframes: List<Keyframe> = emptyList(),
    val transitionIn: TransitionConfig = TransitionConfig(),
    val transitionOut: TransitionConfig = TransitionConfig(),
    val textConfig: TextStyleConfig? = null,
    val shapeConfig: ShapeConfig? = null,
    val audioConfig: AudioClipConfig = AudioClipConfig(),
    val groupId: String? = null
) {
    val endTimeMs: Long get() = startTimeMs + durationMs
}

@Serializable
data class TimelineTrack(
    val id: String = UUID.randomUUID().toString(),
    val type: TrackType,
    val name: String = type.displayName,
    val clips: List<TimelineClip> = emptyList(),
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val isMuted: Boolean = false
)

@Serializable
data class VyoraProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Project",
    val aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val resolutionHeight: Int = 1080,
    val fps: Int = 30,
    val tracks: List<TimelineTrack> = defaultTracks(),
    val beatMarkersMs: List<Long> = emptyList(),
    val thumbnailPath: String? = null,
    val isDraft: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = tracks.flatMap { it.clips }.maxOfOrNull { it.endTimeMs } ?: 0L

    val resolutionLabel: String
        get() {
            val (w, h) = aspectRatio.resolutionFor(resolutionHeight)
            return "${w}x${h}"
        }

    companion object {
        fun defaultTracks(): List<TimelineTrack> = listOf(
            TimelineTrack(type = TrackType.MAIN_VIDEO, name = "Main Video"),
            TimelineTrack(type = TrackType.OVERLAY, name = "Overlay"),
            TimelineTrack(type = TrackType.TEXT, name = "Text"),
            TimelineTrack(type = TrackType.AUDIO, name = "Audio")
        )
    }
}
