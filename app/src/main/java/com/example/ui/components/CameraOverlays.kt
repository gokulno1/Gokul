package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FlashMode
import com.example.model.TrackedFace
import com.example.ui.editor.PortraitBokehProcessor

@Composable
fun RuleOfThirdsGrid(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val lineColor = Color.White.copy(alpha = 0.35f)
        val stroke = 1.dp.toPx()

        // Vertical lines
        drawLine(
            color = lineColor,
            start = Offset(width / 3f, 0f),
            end = Offset(width / 3f, height),
            strokeWidth = stroke
        )
        drawLine(
            color = lineColor,
            start = Offset(2f * width / 3f, 0f),
            end = Offset(2f * width / 3f, height),
            strokeWidth = stroke
        )

        // Horizontal lines
        drawLine(
            color = lineColor,
            start = Offset(0f, height / 3f),
            end = Offset(width, height / 3f),
            strokeWidth = stroke
        )
        drawLine(
            color = lineColor,
            start = Offset(0f, 2f * height / 3f),
            end = Offset(width, 2f * height / 3f),
            strokeWidth = stroke
        )
    }
}

@Composable
fun TimerCountdownOverlay(
    remainingSeconds: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = remainingSeconds > 0,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$remainingSeconds",
                color = Color.White,
                fontSize = 54.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun ZoomLevelBadge(
    zoomRatio: Float,
    onZoomClick: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(1f, 2f, 3f).forEach { ratio ->
            val isSelected = kotlin.math.abs(zoomRatio - ratio) < 0.2f
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onZoomClick(ratio) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${ratio.toInt()}x",
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color.Black else Color.White
                )
            }
        }
    }
}

@Composable
fun PortraitDepthOverlay(
    isGroupPortrait: Boolean,
    faces: List<TrackedFace>,
    aperture: PortraitBokehProcessor.Aperture,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "portraitPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Draw Portrait Focus Brackets for each detected face
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val bracketColor = if (isGroupPortrait) Color(0xFF4EFA8B) else Color(0xFFFFD54F)

            faces.forEach { face ->
                val left = face.bounds.left * width
                val top = face.bounds.top * height
                val right = face.bounds.right * width
                val bottom = face.bounds.bottom * height

                val cornerLen = ((right - left) * 0.22f).coerceAtLeast(15.dp.toPx())
                val strokeW = 2.5.dp.toPx()

                // Top-Left Corner
                val tlPath = Path().apply {
                    moveTo(left, top + cornerLen)
                    lineTo(left, top)
                    lineTo(left + cornerLen, top)
                }
                drawPath(tlPath, bracketColor.copy(alpha = pulseAlpha), style = Stroke(strokeW))

                // Top-Right Corner
                val trPath = Path().apply {
                    moveTo(right - cornerLen, top)
                    lineTo(right, top)
                    lineTo(right, top + cornerLen)
                }
                drawPath(trPath, bracketColor.copy(alpha = pulseAlpha), style = Stroke(strokeW))

                // Bottom-Left Corner
                val blPath = Path().apply {
                    moveTo(left, bottom - cornerLen)
                    lineTo(left, bottom)
                    lineTo(left + cornerLen, bottom)
                }
                drawPath(blPath, bracketColor.copy(alpha = pulseAlpha), style = Stroke(strokeW))

                // Bottom-Right Corner
                val brPath = Path().apply {
                    moveTo(right - cornerLen, bottom)
                    lineTo(right, bottom)
                    lineTo(right, bottom - cornerLen)
                }
                drawPath(brPath, bracketColor.copy(alpha = pulseAlpha), style = Stroke(strokeW))
            }
        }
    }
}

@Composable
fun PortraitApertureSelector(
    selectedAperture: PortraitBokehProcessor.Aperture,
    onApertureSelected: (PortraitBokehProcessor.Aperture) -> Unit,
    isGroupPortrait: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Camera,
                contentDescription = null,
                tint = if (isGroupPortrait) Color(0xFF4EFA8B) else Color(0xFFFFD54F),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isGroupPortrait) "Group Depth (${selectedAperture.fStop})" else "Bokeh Aperture (${selectedAperture.fStop})",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PortraitBokehProcessor.Aperture.entries.forEach { ap ->
                val isSelected = ap == selectedAperture
                val activeColor = if (isGroupPortrait) Color(0xFF4EFA8B) else Color(0xFFFFD54F)

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) activeColor else Color.White.copy(alpha = 0.12f))
                        .clickable { onApertureSelected(ap) }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ap.fStop,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

fun FlashMode.toIcon(): ImageVector {
    return when (this) {
        FlashMode.OFF -> Icons.Default.FlashOff
        FlashMode.ON -> Icons.Default.FlashOn
        FlashMode.AUTO -> Icons.Default.FlashAuto
        FlashMode.TORCH -> Icons.Default.Highlight
    }
}
