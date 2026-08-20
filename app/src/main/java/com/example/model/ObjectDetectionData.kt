package com.example.model

import android.graphics.RectF

data class DetectedObjectItem(
    val id: Int,
    val bounds: RectF, // Normalized 0..1 bounding box
    val label: String,
    val confidence: Float,
    val category: String = "Object",
    val description: String? = null,
    val funFact: String? = null,
    val isAnalyzing: Boolean = false,
    val lastAnalyzedTime: Long = 0L
)

data class IdentifiedObjectResult(
    val name: String,
    val category: String,
    val description: String,
    val funFact: String,
    val confidence: String = "95%"
)

enum class DetectionMode {
    FACES,
    OFF
}
