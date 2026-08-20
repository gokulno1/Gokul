package com.example.ui.components

import android.graphics.RectF
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TrackedFace

@Composable
fun FaceAgeOverlay(
    faces: List<TrackedFace>,
    onFaceClick: (TrackedFace) -> Unit,
    modifier: Modifier = Modifier
) {
    if (faces.isEmpty()) return

    val infiniteTransition = rememberInfiniteTransition(label = "face_box_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight

        // Canvas for high-tech corner brackets and bounding rectangles
        Canvas(modifier = Modifier.fillMaxSize()) {
            faces.forEach { face ->
                val left = face.bounds.left * size.width
                val top = face.bounds.top * size.height
                val width = (face.bounds.right - face.bounds.left) * size.width
                val height = (face.bounds.bottom - face.bounds.top) * size.height

                if (width > 20 && height > 20) {
                    val boxColor = if (face.isAnalyzing) Color(0xFF00E5FF) else Color(0xFF00E676)
                    val bracketLength = (width.coerceAtMost(height) * 0.22f).coerceIn(12f, 36f)
                    val strokeWidth = 3.dp.toPx()

                    // Subtle background glow for the detected face
                    drawRoundRect(
                        color = boxColor.copy(alpha = 0.08f * pulseAlpha),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(16f, 16f)
                    )

                    // Corner bracket reticles (Top-Left)
                    val pathTL = Path().apply {
                        moveTo(left, top + bracketLength)
                        lineTo(left, top)
                        lineTo(left + bracketLength, top)
                    }
                    drawPath(pathTL, boxColor.copy(alpha = pulseAlpha), style = Stroke(strokeWidth))

                    // Top-Right
                    val pathTR = Path().apply {
                        moveTo(left + width - bracketLength, top)
                        lineTo(left + width, top)
                        lineTo(left + width, top + bracketLength)
                    }
                    drawPath(pathTR, boxColor.copy(alpha = pulseAlpha), style = Stroke(strokeWidth))

                    // Bottom-Left
                    val pathBL = Path().apply {
                        moveTo(left, top + height - bracketLength)
                        lineTo(left, top + height)
                        lineTo(left + bracketLength, top + height)
                    }
                    drawPath(pathBL, boxColor.copy(alpha = pulseAlpha), style = Stroke(strokeWidth))

                    // Bottom-Right
                    val pathBR = Path().apply {
                        moveTo(left + width - bracketLength, top + height)
                        lineTo(left + width, top + height)
                        lineTo(left + width, top + height - bracketLength)
                    }
                    drawPath(pathBR, boxColor.copy(alpha = pulseAlpha), style = Stroke(strokeWidth))
                }
            }
        }

        // Floating Age & Attributes Labels above each face
        faces.forEach { face ->
            val leftDp = screenWidth * face.bounds.left
            val topDp = screenHeight * face.bounds.top
            val widthDp = screenWidth * (face.bounds.right - face.bounds.left)

            // Clamp vertical position so label doesn't clip off top edge of screen
            val labelTopDp = (topDp - 44.dp).coerceAtLeast(60.dp)
            val labelLeftDp = (leftDp + (widthDp / 2f) - 65.dp).coerceIn(12.dp, screenWidth - 145.dp)

            Box(
                modifier = Modifier
                    .offset(x = labelLeftDp, y = labelTopDp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (face.isAnalyzing) listOf(
                                Color(0xFF0F2027).copy(alpha = 0.90f),
                                Color(0xFF203A43).copy(alpha = 0.90f)
                            ) else listOf(
                                Color(0xFF134E5E).copy(alpha = 0.92f),
                                Color(0xFF71B280).copy(alpha = 0.92f)
                            )
                        )
                    )
                    .clickable { onFaceClick(face) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (face.isAnalyzing) Color(0xFF00E5FF) else Color(0xFF69F0AE)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (face.isAnalyzing) Icons.Default.AutoAwesome else Icons.Default.Face,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Age: ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = face.estimatedAge,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        if (face.emotion.isNotBlank() && !face.isAnalyzing) {
                            Text(
                                text = face.emotion,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB9F6CA)
                            )
                        }
                    }
                }
            }
        }
    }
}
