package com.vyora.editor.engine.preset

import android.content.Context
import android.net.Uri
import com.vyora.editor.data.db.PresetDao
import com.vyora.editor.data.db.PresetEntity
import com.vyora.editor.data.model.AppliedEffect
import com.vyora.editor.data.model.AppliedFilter
import com.vyora.editor.data.model.EffectType
import com.vyora.editor.data.model.PresetCategory
import com.vyora.editor.data.model.TextAnimationType
import com.vyora.editor.data.model.TextStyleConfig
import com.vyora.editor.data.model.TransitionConfig
import com.vyora.editor.data.model.TransitionType
import com.vyora.editor.data.model.VelocityCurve
import com.vyora.editor.data.model.VelocityPoint
import com.vyora.editor.data.model.VyoraFontStyle
import com.vyora.editor.data.model.VyoraPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class PresetManager(
    private val context: Context,
    private val presetDao: PresetDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun observePresets(): Flow<List<VyoraPreset>> =
        presetDao.observeAllPresets().map { list ->
            list.mapNotNull { entity ->
                runCatching { json.decodeFromString<VyoraPreset>(entity.presetJson) }.getOrNull()
            }
        }

    suspend fun ensureBuiltInPresetsSeeded() = withContext(Dispatchers.IO) {
        if (presetDao.countPresets() > 0) return@withContext
        val builtins = createBuiltInPresets()
        presetDao.upsertPresets(builtins.map { it.toEntity() })
    }

    suspend fun saveCustomPreset(preset: VyoraPreset) = withContext(Dispatchers.IO) {
        val custom = preset.copy(
            id = if (preset.id.isBlank()) UUID.randomUUID().toString() else preset.id,
            isCustom = true,
            lastUsedAtMs = System.currentTimeMillis()
        )
        presetDao.upsertPreset(custom.toEntity())
    }

    suspend fun toggleFavorite(presetId: String) = withContext(Dispatchers.IO) {
        val entity = presetDao.getPresetById(presetId) ?: return@withContext
        val decoded = runCatching { json.decodeFromString<VyoraPreset>(entity.presetJson) }.getOrNull() ?: return@withContext
        val updated = decoded.copy(isFavorite = !decoded.isFavorite)
        presetDao.upsertPreset(updated.toEntity())
    }

    suspend fun markPresetUsed(presetId: String) = withContext(Dispatchers.IO) {
        val entity = presetDao.getPresetById(presetId) ?: return@withContext
        val decoded = runCatching { json.decodeFromString<VyoraPreset>(entity.presetJson) }.getOrNull() ?: return@withContext
        val updated = decoded.copy(lastUsedAtMs = System.currentTimeMillis())
        presetDao.upsertPreset(updated.toEntity())
    }

    suspend fun deleteCustomPreset(presetId: String) = withContext(Dispatchers.IO) {
        presetDao.deletePreset(presetId)
    }

    suspend fun exportPresetToUri(preset: VyoraPreset, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(json.encodeToString(preset).toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
        }

    suspend fun importPresetFromUri(sourceUri: Uri): VyoraPreset? =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                    ?: return@withContext null
                val imported = json.decodeFromString<VyoraPreset>(raw).copy(
                    id = UUID.randomUUID().toString(),
                    isCustom = true,
                    lastUsedAtMs = System.currentTimeMillis()
                )
                presetDao.upsertPreset(imported.toEntity())
                imported
            }.getOrNull()
        }

    private fun VyoraPreset.toEntity(): PresetEntity = PresetEntity(
        id = id,
        name = name,
        category = category.name,
        isFavorite = isFavorite,
        isCustom = isCustom,
        lastUsedAtMs = lastUsedAtMs,
        presetJson = json.encodeToString(this)
    )

    private fun createBuiltInPresets(): List<VyoraPreset> = listOf(
        VyoraPreset(
            id = "preset_jj_pulse",
            name = "JJ Beat Pulse",
            description = "Beat-synced micro zoom with flash hit and punchy contrast",
            category = PresetCategory.JJ_COLLECTION,
            isPro = false,
            effects = listOf(
                AppliedEffect(type = EffectType.ZOOM, intensity = 0.7f),
                AppliedEffect(type = EffectType.CONTRAST, intensity = 0.45f)
            ),
            transition = TransitionConfig(TransitionType.FLASH, 260L, 0.7f),
            velocityCurve = VelocityCurve(
                "JJ Beat Drop",
                listOf(VelocityPoint(0f, 2.0f), VelocityPoint(0.35f, 0.5f), VelocityPoint(1f, 1.3f))
            )
        ),
        VyoraPreset(
            id = "preset_jj_shake_pro",
            name = "JJ Impact Shake",
            description = "High-energy rhythmic shake with smooth zoom transition",
            category = PresetCategory.JJ_COLLECTION,
            isPro = true,
            effects = listOf(
                AppliedEffect(type = EffectType.SHAKE, intensity = 0.85f),
                AppliedEffect(type = EffectType.PULSE, intensity = 0.6f)
            ),
            transition = TransitionConfig(TransitionType.SMOOTH_ZOOM, 320L, 0.85f)
        ),
        VyoraPreset(
            id = "preset_vel_smooth",
            name = "Velocity Silk Ramp",
            description = "Fluid fast-to-slow curve built for Reels & TikTok edits",
            category = PresetCategory.VELOCITY_COLLECTION,
            isPro = false,
            velocityCurve = VelocityCurve(
                "Silk Ramp",
                listOf(VelocityPoint(0f, 2.4f), VelocityPoint(0.4f, 0.45f), VelocityPoint(0.85f, 0.6f), VelocityPoint(1f, 1.8f)),
                smoothing = 0.85f
            )
        ),
        VyoraPreset(
            id = "preset_smooth_float",
            name = "Smooth Drift",
            description = "Gentle pendulum swing with clean zoom breathing",
            category = PresetCategory.SMOOTH_MOTION,
            isPro = false,
            effects = listOf(
                AppliedEffect(type = EffectType.SWING, intensity = 0.4f),
                AppliedEffect(type = EffectType.ZOOM, intensity = 0.3f)
            )
        ),
        VyoraPreset(
            id = "preset_cine_noir",
            name = "Cinematic Obsidian",
            description = "Subtle dark contrast, obsidian tone, and soft vignette",
            category = PresetCategory.CINEMATIC,
            isPro = false,
            effects = listOf(
                AppliedEffect(type = EffectType.VIGNETTE, intensity = 0.65f),
                AppliedEffect(type = EffectType.FILM_GRAIN, intensity = 0.25f)
            ),
            filter = AppliedFilter("cin_obsidian", "Obsidian Cine", 0.85f)
        ),
        VyoraPreset(
            id = "preset_aes_lilac",
            name = "Aesthetic Lavender Mist",
            description = "Minimalist soft tone with Vyora Lilac filter and warm leak",
            category = PresetCategory.AESTHETIC,
            isPro = false,
            effects = listOf(AppliedEffect(type = EffectType.LIGHT_LEAK, intensity = 0.4f)),
            filter = AppliedFilter("aes_lilac", "Vyora Lilac", 0.8f)
        ),
        VyoraPreset(
            id = "preset_shake_micro",
            name = "Micro Handheld Shake",
            description = "Controlled organic camera movement without distortion",
            category = PresetCategory.SHAKE,
            isPro = false,
            effects = listOf(AppliedEffect(type = EffectType.SHAKE, intensity = 0.45f))
        ),
        VyoraPreset(
            id = "preset_zoom_punch",
            name = "Punch Zoom In",
            description = "Clean rhythmic zoom-in curve for beat cuts",
            category = PresetCategory.ZOOM,
            isPro = false,
            effects = listOf(AppliedEffect(type = EffectType.ZOOM, intensity = 0.85f)),
            transition = TransitionConfig(TransitionType.ZOOM, 300L, 0.8f)
        ),
        VyoraPreset(
            id = "preset_flash_strobe",
            name = "Clean Exposure Flash",
            description = "Crisp white flash entry with brief exposure lift",
            category = PresetCategory.FLASH,
            isPro = false,
            effects = listOf(AppliedEffect(type = EffectType.EXPOSURE, intensity = 0.35f)),
            transition = TransitionConfig(TransitionType.FLASH, 240L, 0.9f)
        ),
        VyoraPreset(
            id = "preset_typo_editorial",
            name = "Editorial Minimal Title",
            description = "Refined serif title style with smooth fade entry",
            category = PresetCategory.TYPOGRAPHY,
            isPro = false,
            textStyle = TextStyleConfig(
                text = "VYORA STUDIO",
                fontStyle = VyoraFontStyle.SERIF_EDITORIAL,
                fontSizeSp = 38f,
                letterSpacing = 0.14f,
                animation = TextAnimationType.FADE
            )
        ),
        VyoraPreset(
            id = "preset_social_reels",
            name = "Reels Crisp Boost",
            description = "Balanced contrast, warmth, and pop transition for vertical feeds",
            category = PresetCategory.SOCIAL_MEDIA,
            isPro = false,
            effects = listOf(
                AppliedEffect(type = EffectType.CONTRAST, intensity = 0.35f),
                AppliedEffect(type = EffectType.SATURATION, intensity = 0.25f)
            ),
            filter = AppliedFilter("warm_golden", "Golden Hour", 0.55f),
            transition = TransitionConfig(TransitionType.ZOOM, 280L, 0.65f)
        )
    )
}
