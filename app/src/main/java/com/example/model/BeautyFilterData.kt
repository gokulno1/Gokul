package com.example.model

import androidx.compose.ui.graphics.Color

enum class BeautyPreset(val label: String, val iconName: String, val smoothness: Float, val brightness: Float, val rosy: Float, val warmth: Float) {
    NATURAL("Natural", "🌿", 0.35f, 0.1f, 0.15f, 0.05f),
    SMOOTH("Soft Skin", "✨", 0.65f, 0.2f, 0.25f, 0.08f),
    ROSY_GLOW("Rosy Glow", "🌸", 0.5f, 0.15f, 0.45f, 0.12f),
    PORCELAIN("Porcelain", "💎", 0.8f, 0.35f, 0.2f, -0.05f),
    WARM_GOLD("Golden Hour", "☀️", 0.45f, 0.18f, 0.3f, 0.35f),
    GLAMOUR("Glamour", "💄", 0.7f, 0.25f, 0.5f, 0.15f),
    OFF("Original", "🚫", 0.0f, 0.0f, 0.0f, 0.0f)
}

enum class ColorFilterPreset(val label: String, val category: String) {
    ORIGINAL("Original", "Standard"),
    BEAUTY_GLOW("Beauty Glow", "Beauty"),
    ROSY_BLUSH("Rosy Blush", "Beauty"),
    GOLDEN_HOUR("Golden Hour", "Warm"),
    SUNSET_WARM("Sunset Warm", "Warm"),
    COOL_BREEZE("Cool Breeze", "Cool"),
    CYBERPUNK("Cyberpunk", "Stylized"),
    VINTAGE_90S("Vintage '90", "Retro"),
    FILM_GRAIN("Classic Film", "Retro"),
    CINEMATIC_BW("Noir B&W", "Monochrome"),
    VIVID_POP("Vivid Pop", "Dynamic"),
    MOODY_DARK("Moody Dark", "Stylized")
}

data class BeautySettings(
    val isEnabled: Boolean = false,
    val preset: BeautyPreset = BeautyPreset.NATURAL,
    val smoothness: Float = 0.5f, // 0f to 1f
    val brightness: Float = 0.2f, // 0f to 1f
    val rosyTone: Float = 0.25f,  // 0f to 1f
    val warmth: Float = 0.1f,     // -0.5f to 0.5f
    val slimEffect: Float = 0.0f  // 0f to 1f
)

data class PhotoAdjustments(
    val brightness: Float = 0f,      // -100f to 100f
    val contrast: Float = 0f,        // -100f to 100f
    val saturation: Float = 0f,      // -100f to 100f
    val warmth: Float = 0f,          // -100f to 100f
    val sharpness: Float = 0f,       // 0f to 100f
    val vignette: Float = 0f,        // 0f to 100f
    val exposure: Float = 0f,        // -100f to 100f
    val portraitBokeh: Float = 0f,   // 0f to 100f
    val filterPreset: ColorFilterPreset = ColorFilterPreset.ORIGINAL,
    val beautySmoothness: Float = 0f, // 0f to 100f
    val beautyRosy: Float = 0f,       // 0f to 100f
    val rotationDegrees: Float = 0f,  // 0, 90, 180, 270
    val isFlippedHorizontal: Boolean = false,
    val isFlippedVertical: Boolean = false
) {
    val isModified: Boolean
        get() = brightness != 0f || contrast != 0f || saturation != 0f ||
                warmth != 0f || sharpness != 0f || vignette != 0f || exposure != 0f ||
                portraitBokeh != 0f ||
                filterPreset != ColorFilterPreset.ORIGINAL ||
                beautySmoothness != 0f || beautyRosy != 0f ||
                rotationDegrees != 0f || isFlippedHorizontal || isFlippedVertical
}

enum class EditorTab(val label: String) {
    FILTERS("Filters"),
    BEAUTY("Beauty"),
    ADJUST("Adjust"),
    TRANSFORM("Crop & Rotate"),
    MARKUP("Doodle & Text")
}
