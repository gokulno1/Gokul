package com.example.model

import android.graphics.RectF

data class TrackedFace(
    val id: Int,
    val bounds: RectF, // Normalized 0f..1f coordinates relative to preview
    val estimatedAge: String = "Estimating...",
    val ageRange: String = "",
    val emotion: String = "Neutral",
    val confidence: String = "92%",
    val isAnalyzing: Boolean = true,
    val lastAnalyzedTime: Long = 0L
)
