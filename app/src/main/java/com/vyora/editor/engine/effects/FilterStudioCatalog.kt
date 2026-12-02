package com.vyora.editor.engine.effects

import com.vyora.editor.data.model.FilterCategory
import com.vyora.editor.data.model.FilterDefinition

object FilterStudioCatalog {
    val builtInFilters: List<FilterDefinition> = listOf(
        FilterDefinition("cin_obsidian", "Obsidian Cine", FilterCategory.CINEMATIC, false, 0xFF3A4454, 0.94f, 0.98f, 1.08f, 0.16f, -0.04f, -0.10f),
        FilterDefinition("cin_teal_amber", "Teal & Amber", FilterCategory.CINEMATIC, true, 0xFF4A6B7C, 1.06f, 0.98f, 0.92f, 0.22f, -0.02f, 0.08f),
        FilterDefinition("film_kodak", "35mm Grain", FilterCategory.FILM, false, 0xFF8C7458, 1.05f, 1.01f, 0.92f, 0.10f, 0.02f, -0.06f),
        FilterDefinition("film_fuji", "Fuji Slate", FilterCategory.FILM, true, 0xFF5D7068, 0.95f, 1.04f, 1.01f, 0.12f, 0.0f, -0.04f),
        FilterDefinition("vin_sepia", "Warm Archive", FilterCategory.VINTAGE, false, 0xFF8E775D, 1.12f, 1.02f, 0.82f, -0.05f, 0.04f, -0.25f),
        FilterDefinition("mood_noir", "Velvet Moody", FilterCategory.MOODY, false, 0xFF3E3A47, 0.96f, 0.94f, 1.04f, 0.20f, -0.10f, -0.22f),
        FilterDefinition("warm_golden", "Golden Hour", FilterCategory.WARM, false, 0xFFB0855B, 1.12f, 1.03f, 0.88f, 0.06f, 0.04f, 0.10f),
        FilterDefinition("cold_nordic", "Nordic Mist", FilterCategory.COLD, false, 0xFF5B738A, 0.90f, 0.99f, 1.14f, 0.08f, 0.0f, -0.12f),
        FilterDefinition("dark_shadow", "Low Key Dark", FilterCategory.DARK, true, 0xFF28282E, 0.94f, 0.94f, 0.98f, 0.26f, -0.14f, -0.18f),
        FilterDefinition("soft_pastel", "Soft Silk", FilterCategory.SOFT, false, 0xFFA59CA8, 1.02f, 1.00f, 1.03f, -0.10f, 0.07f, -0.15f),
        FilterDefinition("retro_vhs", "Retro Tape", FilterCategory.RETRO, true, 0xFF7D5C6E, 1.08f, 0.94f, 1.05f, 0.14f, -0.03f, -0.12f),
        FilterDefinition("mono_silver", "Silver B&W", FilterCategory.MONOCHROME, false, 0xFF757575, 1.0f, 1.0f, 1.0f, 0.22f, 0.0f, -1.0f),
        FilterDefinition("aes_lilac", "Vyora Lilac", FilterCategory.AESTHETIC, false, 0xFFA99ACB, 1.04f, 0.98f, 1.08f, 0.08f, 0.03f, -0.08f)
    )

    fun findById(id: String, customFilters: List<FilterDefinition> = emptyList()): FilterDefinition? {
        return builtInFilters.firstOrNull { it.id == id } ?: customFilters.firstOrNull { it.id == id }
    }
}
