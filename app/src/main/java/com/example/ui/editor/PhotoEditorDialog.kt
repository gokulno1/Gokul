package com.example.ui.editor

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.AiService
import com.example.model.*
import kotlinx.coroutines.launch

data class DrawPath(
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float = 8f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorDialog(
    initialUri: Uri,
    onDismiss: () -> Unit,
    onSaveSuccess: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var adjustments by remember { mutableStateOf(PhotoAdjustments()) }
    var undoHistory by remember { mutableStateOf<List<PhotoAdjustments>>(emptyList()) }

    var selectedTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var isComparingBefore by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isAiRetouching by remember { mutableStateOf(false) }

    // Adjust sub-tab selection
    var selectedAdjustProperty by remember { mutableStateOf("Brightness") }

    // Markup drawing state
    var paths by remember { mutableStateOf<List<DrawPath>>(emptyList()) }
    var currentPath by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var drawColor by remember { mutableStateOf(Color.Yellow) }
    var watermarkText by remember { mutableStateOf<String?>(null) }

    // Load initial bitmap
    LaunchedEffect(initialUri) {
        originalBitmap = ImageProcessingUtils.loadBitmapFromUri(context, initialUri)
    }

    fun updateAdjustments(newAdjustments: PhotoAdjustments) {
        undoHistory = undoHistory + adjustments
        adjustments = newAdjustments
    }

    fun undo() {
        if (undoHistory.isNotEmpty()) {
            adjustments = undoHistory.last()
            undoHistory = undoHistory.dropLast(1)
        }
    }

    fun resetAll() {
        undoHistory = undoHistory + adjustments
        adjustments = PhotoAdjustments()
        paths = emptyList()
        watermarkText = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F0F14))
        ) {
            if (originalBitmap == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                val currentBmp = originalBitmap!!

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top App Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.12f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Undo button
                            IconButton(
                                onClick = { undo() },
                                enabled = undoHistory.isNotEmpty(),
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(if (undoHistory.isNotEmpty()) Color.White.copy(alpha = 0.15f) else Color.Transparent, CircleShape)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    tint = if (undoHistory.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Reset button
                            IconButton(
                                onClick = { resetAll() },
                                enabled = adjustments.isModified || paths.isNotEmpty() || watermarkText != null,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color.White.copy(alpha = 0.12f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reset All",
                                    tint = if (adjustments.isModified || paths.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // AI Magic Retouch button
                            Button(
                                onClick = {
                                    if (isAiRetouching) return@Button
                                    isAiRetouching = true
                                    scope.launch {
                                        try {
                                            // Apply Smart AI Radiant Glow & Balance
                                            updateAdjustments(
                                                adjustments.copy(
                                                    brightness = 8f,
                                                    contrast = 12f,
                                                    saturation = 10f,
                                                    warmth = 6f,
                                                    beautySmoothness = 40f,
                                                    beautyRosy = 25f,
                                                    filterPreset = ColorFilterPreset.BEAUTY_GLOW
                                                )
                                            )
                                            Toast.makeText(context, "✨ AI Magic Retouch Applied!", Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "AI Retouch failed", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isAiRetouching = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6750A4),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                if (isAiRetouching) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("AI Retouch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Save Button
                            Button(
                                onClick = {
                                    if (isSaving) return@Button
                                    isSaving = true
                                    scope.launch {
                                        try {
                                            val finalProcessed = ImageProcessingUtils.applyAdjustmentsToBitmap(currentBmp, adjustments)
                                            val savedUri = ImageProcessingUtils.saveBitmapToMediaStore(context, finalProcessed, "SMART_EDIT")
                                            if (savedUri != null) {
                                                Toast.makeText(context, "Photo Saved to Gallery 📸", Toast.LENGTH_SHORT).show()
                                                onSaveSuccess(savedUri)
                                            } else {
                                                Toast.makeText(context, "Failed to save photo", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error saving: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isSaving = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Main Image Preview Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val activeMatrix = if (isComparingBefore) {
                            android.graphics.ColorMatrix()
                        } else {
                            ImageProcessingUtils.createCombinedColorMatrix(adjustments)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        ) {
                            Image(
                                bitmap = currentBmp.asImageBitmap(),
                                contentDescription = "Editable Photo",
                                modifier = Modifier
                                    .fillMaxHeight(0.95f)
                                    .aspectRatio(
                                        if (adjustments.rotationDegrees == 90f || adjustments.rotationDegrees == 270f)
                                            currentBmp.height.toFloat() / currentBmp.width.toFloat()
                                        else
                                            currentBmp.width.toFloat() / currentBmp.height.toFloat()
                                    ),
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.colorMatrix(
                                    androidx.compose.ui.graphics.ColorMatrix(activeMatrix.array)
                                )
                            )

                            // Markup / Doodle overlay
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .then(
                                        if (selectedTab == EditorTab.MARKUP) {
                                            Modifier.pointerInput(drawColor) {
                                                detectDragGestures(
                                                    onDragStart = { offset ->
                                                        currentPath = listOf(offset)
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        currentPath = currentPath + change.position
                                                    },
                                                    onDragEnd = {
                                                        if (currentPath.isNotEmpty()) {
                                                            paths = paths + DrawPath(currentPath, drawColor)
                                                            currentPath = emptyList()
                                                        }
                                                    }
                                                )
                                            }
                                        } else Modifier
                                    )
                            ) {
                                paths.forEach { path ->
                                    if (path.points.size > 1) {
                                        for (i in 0 until path.points.size - 1) {
                                            drawLine(
                                                color = path.color,
                                                start = path.points[i],
                                                end = path.points[i + 1],
                                                strokeWidth = path.strokeWidth
                                            )
                                        }
                                    }
                                }
                                if (currentPath.size > 1) {
                                    for (i in 0 until currentPath.size - 1) {
                                        drawLine(
                                            color = drawColor,
                                            start = currentPath[i],
                                            end = currentPath[i + 1],
                                            strokeWidth = 8f
                                        )
                                    }
                                }
                            }

                            // Watermark / Stamp Text
                            if (watermarkText != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(16.dp)
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = watermarkText!!,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Hold to compare "Before" floating button
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { isComparingBefore = true },
                                        onDragEnd = { isComparingBefore = false },
                                        onDragCancel = { isComparingBefore = false },
                                        onDrag = { change, _ -> change.consume() }
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Compare, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isComparingBefore) "ORIGINAL" else "Hold to Compare", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Bottom Controls & Tooling Drawer
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        color = Color(0xFF181822),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        tonalElevation = 6.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 12.dp)) {
                            // Sub-Tool Configuration Content
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(115.dp)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (selectedTab) {
                                    EditorTab.FILTERS -> {
                                        FiltersTabContent(
                                            currentPreset = adjustments.filterPreset,
                                            onPresetSelected = { updateAdjustments(adjustments.copy(filterPreset = it)) }
                                        )
                                    }
                                    EditorTab.BEAUTY -> {
                                        BeautyTabContent(
                                            adjustments = adjustments,
                                            onAdjustmentsChange = { updateAdjustments(it) }
                                        )
                                    }
                                    EditorTab.ADJUST -> {
                                        AdjustTabContent(
                                            selectedProperty = selectedAdjustProperty,
                                            onPropertySelect = { selectedAdjustProperty = it },
                                            adjustments = adjustments,
                                            onAdjustmentsChange = { updateAdjustments(it) }
                                        )
                                    }
                                    EditorTab.TRANSFORM -> {
                                        TransformTabContent(
                                            adjustments = adjustments,
                                            onRotate = {
                                                val next = (adjustments.rotationDegrees + 90f) % 360f
                                                updateAdjustments(adjustments.copy(rotationDegrees = next))
                                            },
                                            onFlipH = {
                                                updateAdjustments(adjustments.copy(isFlippedHorizontal = !adjustments.isFlippedHorizontal))
                                            },
                                            onFlipV = {
                                                updateAdjustments(adjustments.copy(isFlippedVertical = !adjustments.isFlippedVertical))
                                            }
                                        )
                                    }
                                    EditorTab.MARKUP -> {
                                        MarkupTabContent(
                                            selectedColor = drawColor,
                                            onColorSelect = { drawColor = it },
                                            onClear = { paths = emptyList() },
                                            onToggleWatermark = { stamp ->
                                                watermarkText = if (watermarkText == stamp) null else stamp
                                            },
                                            activeWatermark = watermarkText
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 8.dp))

                            // Main Tool Tab Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val tabs = listOf(
                                    Pair(EditorTab.FILTERS, Icons.Default.FilterFrames),
                                    Pair(EditorTab.BEAUTY, Icons.Default.FaceRetouchingNatural),
                                    Pair(EditorTab.ADJUST, Icons.Default.Tune),
                                    Pair(EditorTab.TRANSFORM, Icons.AutoMirrored.Filled.RotateRight),
                                    Pair(EditorTab.MARKUP, Icons.Default.Draw)
                                )

                                tabs.forEach { (tab, icon) ->
                                    val isSelected = selectedTab == tab
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedTab = tab }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = tab.label,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FiltersTabContent(
    currentPreset: ColorFilterPreset,
    onPresetSelected: (ColorFilterPreset) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(ColorFilterPreset.entries) { preset ->
            val isSelected = currentPreset == preset
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f))
                    .border(
                        1.5.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onPresetSelected(preset) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            when (preset) {
                                ColorFilterPreset.ORIGINAL -> Color.Gray
                                ColorFilterPreset.BEAUTY_GLOW -> Color(0xFFFFB6C1)
                                ColorFilterPreset.ROSY_BLUSH -> Color(0xFFFF69B4)
                                ColorFilterPreset.GOLDEN_HOUR -> Color(0xFFFFA500)
                                ColorFilterPreset.SUNSET_WARM -> Color(0xFFFF4500)
                                ColorFilterPreset.COOL_BREEZE -> Color(0xFF00CED1)
                                ColorFilterPreset.CYBERPUNK -> Color(0xFF9400D3)
                                ColorFilterPreset.VINTAGE_90S -> Color(0xFFD2B48C)
                                ColorFilterPreset.FILM_GRAIN -> Color(0xFF8FBC8F)
                                ColorFilterPreset.CINEMATIC_BW -> Color(0xFF2F4F4F)
                                ColorFilterPreset.VIVID_POP -> Color(0xFFFF1493)
                                ColorFilterPreset.MOODY_DARK -> Color(0xFF1C1C1C)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preset.label,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun BeautyTabContent(
    adjustments: PhotoAdjustments,
    onAdjustmentsChange: (PhotoAdjustments) -> Unit
) {
    var activeBeautySlider by remember { mutableStateOf("Smooth") }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Beauty Presets quick chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val beautyPresets = listOf(
                Pair("Soft Skin", 50f to 25f),
                Pair("Rosy Glow", 40f to 50f),
                Pair("Glamour", 75f to 40f),
                Pair("Off", 0f to 0f)
            )

            beautyPresets.forEach { (name, values) ->
                val isSelected = adjustments.beautySmoothness == values.first && adjustments.beautyRosy == values.second
                AssistChip(
                    onClick = {
                        onAdjustmentsChange(
                            adjustments.copy(
                                beautySmoothness = values.first,
                                beautyRosy = values.second
                            )
                        )
                    },
                    label = { Text(name, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f),
                        labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Custom Slider (Smooth or Rosy)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Smoothness (${adjustments.beautySmoothness.toInt()}%)",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.width(110.dp)
            )
            Slider(
                value = adjustments.beautySmoothness,
                onValueChange = { onAdjustmentsChange(adjustments.copy(beautySmoothness = it)) },
                valueRange = 0f..100f,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun AdjustTabContent(
    selectedProperty: String,
    onPropertySelect: (String) -> Unit,
    adjustments: PhotoAdjustments,
    onAdjustmentsChange: (PhotoAdjustments) -> Unit
) {
    val properties = listOf("Brightness", "Contrast", "Saturation", "Warmth", "Exposure", "Portrait Blur", "Vignette")

    val currentValue = when (selectedProperty) {
        "Brightness" -> adjustments.brightness
        "Contrast" -> adjustments.contrast
        "Saturation" -> adjustments.saturation
        "Warmth" -> adjustments.warmth
        "Exposure" -> adjustments.exposure
        "Portrait Blur" -> adjustments.portraitBokeh
        "Vignette" -> adjustments.vignette
        else -> 0f
    }

    val valueRange = if (selectedProperty == "Vignette" || selectedProperty == "Portrait Blur") 0f..100f else -100f..100f

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(properties) { prop ->
                val isSelected = prop == selectedProperty
                FilterChip(
                    selected = isSelected,
                    onClick = { onPropertySelect(prop) },
                    label = { Text(prop, fontSize = 11.sp) },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${currentValue.toInt()}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.width(36.dp)
            )
            Slider(
                value = currentValue,
                onValueChange = { newVal ->
                    val updated = when (selectedProperty) {
                        "Brightness" -> adjustments.copy(brightness = newVal)
                        "Contrast" -> adjustments.copy(contrast = newVal)
                        "Saturation" -> adjustments.copy(saturation = newVal)
                        "Warmth" -> adjustments.copy(warmth = newVal)
                        "Exposure" -> adjustments.copy(exposure = newVal)
                        "Portrait Blur" -> adjustments.copy(portraitBokeh = newVal)
                        "Vignette" -> adjustments.copy(vignette = newVal)
                        else -> adjustments
                    }
                    onAdjustmentsChange(updated)
                },
                valueRange = valueRange,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TransformTabContent(
    adjustments: PhotoAdjustments,
    onRotate: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onRotate,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Rotate 90°", color = Color.White, fontSize = 12.sp)
        }

        Button(
            onClick = onFlipH,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (adjustments.isFlippedHorizontal) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Flip, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Flip Horiz", color = Color.White, fontSize = 12.sp)
        }

        Button(
            onClick = onFlipV,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (adjustments.isFlippedVertical) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.SwapVert, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Flip Vert", color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
fun MarkupTabContent(
    selectedColor: Color,
    onColorSelect: (Color) -> Unit,
    onClear: () -> Unit,
    onToggleWatermark: (String) -> Unit,
    activeWatermark: String?
) {
    val colors = listOf(Color.Yellow, Color.Red, Color.Green, Color.Cyan, Color.Magenta, Color.White)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colors.forEach { col ->
                    val isSelected = col == selectedColor
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(2.dp, if (isSelected) Color.White else Color.Transparent, CircleShape)
                            .clickable { onColorSelect(col) }
                    )
                }
            }

            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Doodles", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Watermark stamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val stamps = listOf("Ai 2027 📸", "Golden Hour ✨", "Ai Camera Pro")
            stamps.forEach { stamp ->
                val isSelected = activeWatermark == stamp
                AssistChip(
                    onClick = { onToggleWatermark(stamp) },
                    label = { Text(stamp, fontSize = 11.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f),
                        labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }
}
