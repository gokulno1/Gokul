package com.example.ui.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.ColorFilterPreset
import com.example.model.PhotoAdjustments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.sin

object ImageProcessingUtils {

    /**
     * Builds a comprehensive ColorMatrix combining Brightness, Contrast, Saturation, Warmth, Exposure, and Presets.
     */
    fun createCombinedColorMatrix(adjustments: PhotoAdjustments): ColorMatrix {
        val finalMatrix = ColorMatrix()

        // 1. Filter Preset base matrix
        val presetMatrix = getPresetColorMatrix(adjustments.filterPreset)
        finalMatrix.postConcat(presetMatrix)

        // 2. Exposure & Brightness
        val totalBrightness = (adjustments.brightness + adjustments.exposure * 0.8f) * 1.8f
        if (totalBrightness != 0f) {
            val brightnessMatrix = ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, totalBrightness,
                    0f, 1f, 0f, 0f, totalBrightness,
                    0f, 0f, 1f, 0f, totalBrightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            finalMatrix.postConcat(brightnessMatrix)
        }

        // 3. Contrast
        if (adjustments.contrast != 0f) {
            val scale = (adjustments.contrast + 100f) / 100f
            val contrastScale = scale * scale
            val translate = (-0.5f * contrastScale + 0.5f) * 255f
            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    contrastScale, 0f, 0f, 0f, translate,
                    0f, contrastScale, 0f, 0f, translate,
                    0f, 0f, contrastScale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            finalMatrix.postConcat(contrastMatrix)
        }

        // 4. Saturation
        if (adjustments.saturation != 0f) {
            val sat = (adjustments.saturation + 100f) / 100f
            val satMatrix = ColorMatrix()
            satMatrix.setSaturation(sat.coerceAtLeast(0f))
            finalMatrix.postConcat(satMatrix)
        }

        // 5. Warmth / Temperature (Red/Blue balance)
        if (adjustments.warmth != 0f) {
            val warmthFactor = adjustments.warmth / 100f
            val redGain = 1f + (warmthFactor * 0.25f)
            val blueGain = 1f - (warmthFactor * 0.25f)
            val warmthMatrix = ColorMatrix(
                floatArrayOf(
                    redGain, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, blueGain, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            finalMatrix.postConcat(warmthMatrix)
        }

        // 6. Beauty Rosy Tone & Soft Radiance
        if (adjustments.beautyRosy > 0f) {
            val rosyFactor = adjustments.beautyRosy / 100f
            val rosyMatrix = ColorMatrix(
                floatArrayOf(
                    1f + (rosyFactor * 0.15f), 0f, 0f, 0f, rosyFactor * 15f,
                    0f, 1f + (rosyFactor * 0.05f), 0f, 0f, rosyFactor * 5f,
                    0f, 0f, 1f - (rosyFactor * 0.05f), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            finalMatrix.postConcat(rosyMatrix)
        }

        return finalMatrix
    }

    /**
     * Preset color matrix curves for quick aesthetic transformations.
     */
    fun getPresetColorMatrix(preset: ColorFilterPreset): ColorMatrix {
        val matrix = ColorMatrix()
        when (preset) {
            ColorFilterPreset.ORIGINAL -> {
                // Identity
            }
            ColorFilterPreset.BEAUTY_GLOW -> {
                matrix.set(
                    floatArrayOf(
                        1.12f, 0.05f, 0.02f, 0f, 15f,
                        0.02f, 1.08f, 0.02f, 0f, 12f,
                        0.01f, 0.02f, 1.05f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.ROSY_BLUSH -> {
                matrix.set(
                    floatArrayOf(
                        1.22f, 0.0f, 0.0f, 0f, 22f,
                        0.0f, 1.04f, 0.0f, 0f, 8f,
                        0.0f, 0.0f, 0.96f, 0f, 4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.GOLDEN_HOUR -> {
                matrix.set(
                    floatArrayOf(
                        1.28f, 0.12f, 0.0f, 0f, 24f,
                        0.05f, 1.15f, 0.0f, 0f, 16f,
                        0.0f, 0.05f, 0.82f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.SUNSET_WARM -> {
                matrix.set(
                    floatArrayOf(
                        1.35f, 0.0f, 0.0f, 0f, 28f,
                        0.0f, 1.08f, 0.0f, 0f, 12f,
                        0.0f, 0.0f, 0.85f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.COOL_BREEZE -> {
                matrix.set(
                    floatArrayOf(
                        0.88f, 0.0f, 0.0f, 0f, -10f,
                        0.0f, 1.06f, 0.0f, 0f, 8f,
                        0.0f, 0.0f, 1.25f, 0f, 20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.CYBERPUNK -> {
                matrix.set(
                    floatArrayOf(
                        1.3f, 0.1f, 0.2f, 0f, 20f,
                        0.0f, 0.9f, 0.1f, 0f, -5f,
                        0.3f, 0.1f, 1.4f, 0f, 30f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.VINTAGE_90S -> {
                matrix.set(
                    floatArrayOf(
                        1.15f, 0.1f, 0.0f, 0f, 18f,
                        0.05f, 1.05f, 0.05f, 0f, 14f,
                        0.0f, 0.1f, 0.88f, 0f, 25f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.FILM_GRAIN -> {
                matrix.set(
                    floatArrayOf(
                        0.95f, 0.05f, 0.05f, 0f, 12f,
                        0.05f, 0.95f, 0.05f, 0f, 12f,
                        0.05f, 0.05f, 0.90f, 0f, 16f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            ColorFilterPreset.CINEMATIC_BW -> {
                matrix.setSaturation(0f)
                val highContrast = ColorMatrix(
                    floatArrayOf(
                        1.35f, 0f, 0f, 0f, -30f,
                        0f, 1.35f, 0f, 0f, -30f,
                        0f, 0f, 1.35f, 0f, -30f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(highContrast)
            }
            ColorFilterPreset.VIVID_POP -> {
                matrix.setSaturation(1.5f)
                val pop = ColorMatrix(
                    floatArrayOf(
                        1.1f, 0f, 0f, 0f, 5f,
                        0f, 1.1f, 0f, 0f, 5f,
                        0f, 0f, 1.1f, 0f, 5f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(pop)
            }
            ColorFilterPreset.MOODY_DARK -> {
                matrix.set(
                    floatArrayOf(
                        0.85f, 0.0f, 0.0f, 0f, -20f,
                        0.0f, 0.85f, 0.0f, 0f, -20f,
                        0.0f, 0.0f, 0.95f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }
        return matrix
    }

    /**
     * Renders a fully transformed and adjusted Bitmap with Beauty Skin Smoothing, Vignette, Rotations, and Flips.
     */
    suspend fun applyAdjustmentsToBitmap(
        source: Bitmap,
        adjustments: PhotoAdjustments
    ): Bitmap = withContext(Dispatchers.Default) {
        // Step 1: Base Bitmap Matrix for Transformation (Rotation & Flip)
        val transformMatrix = Matrix().apply {
            if (adjustments.isFlippedHorizontal) {
                postScale(-1f, 1f, source.width / 2f, source.height / 2f)
            }
            if (adjustments.isFlippedVertical) {
                postScale(1f, -1f, source.width / 2f, source.height / 2f)
            }
            if (adjustments.rotationDegrees != 0f) {
                postRotate(adjustments.rotationDegrees, source.width / 2f, source.height / 2f)
            }
        }

        val transformedBitmap = if (adjustments.rotationDegrees != 0f || adjustments.isFlippedHorizontal || adjustments.isFlippedVertical) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, transformMatrix, true)
        } else {
            source.copy(source.config ?: Bitmap.Config.ARGB_8888, true)
        }

        // Step 2: Render with Color Filter and Adjustments
        val resultBitmap = Bitmap.createBitmap(transformedBitmap.width, transformedBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(resultBitmap)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val colorMatrix = createCombinedColorMatrix(adjustments)
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)

        canvas.drawBitmap(transformedBitmap, 0f, 0f, paint)

        // Step 3: Beauty Skin Smoothing & Soft Focus Simulation
        if (adjustments.beautySmoothness > 5f) {
            val smoothAlpha = ((adjustments.beautySmoothness / 100f) * 110).toInt().coerceIn(10, 140)
            val blurScaled = Bitmap.createScaledBitmap(resultBitmap, (resultBitmap.width * 0.35f).toInt().coerceAtLeast(10), (resultBitmap.height * 0.35f).toInt().coerceAtLeast(10), true)
            val softPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = smoothAlpha
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            }
            canvas.drawBitmap(blurScaled, null, Rect(0, 0, resultBitmap.width, resultBitmap.height), softPaint)
            blurScaled.recycle()
        }

        // Step 4: Portrait Bokeh Depth Blur
        var finalProcessedBitmap = resultBitmap
        if (adjustments.portraitBokeh > 0f) {
            val intensity = adjustments.portraitBokeh / 100f
            val bokehBitmap = PortraitBokehProcessor.applyPortraitBokeh(
                sourceBitmap = resultBitmap,
                isGroupPortrait = false,
                blurIntensity = intensity
            )
            finalProcessedBitmap = bokehBitmap
            if (resultBitmap != transformedBitmap && resultBitmap != finalProcessedBitmap) {
                resultBitmap.recycle()
            }
        }

        // Step 5: Vignette Effect
        if (adjustments.vignette > 0f) {
            val canvas = Canvas(finalProcessedBitmap)
            val radius = (Math.hypot(finalProcessedBitmap.width.toDouble(), finalProcessedBitmap.height.toDouble()) / 2f).toFloat()
            val vignetteAlpha = ((adjustments.vignette / 100f) * 220).toInt()

            val radialGradient = RadialGradient(
                finalProcessedBitmap.width / 2f,
                finalProcessedBitmap.height / 2f,
                radius * 0.85f,
                intArrayOf(Color.TRANSPARENT, Color.argb(vignetteAlpha, 0, 0, 0)),
                floatArrayOf(0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )

            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = radialGradient
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            }
            canvas.drawRect(0f, 0f, finalProcessedBitmap.width.toFloat(), finalProcessedBitmap.height.toFloat(), vignettePaint)
        }

        if (transformedBitmap != source && transformedBitmap != finalProcessedBitmap && transformedBitmap != resultBitmap) {
            transformedBitmap.recycle()
        }

        finalProcessedBitmap
    }

    /**
     * Saves a high quality edited Bitmap directly to Android MediaStore Gallery.
     */
    suspend fun saveBitmapToMediaStore(
        context: Context,
        bitmap: Bitmap,
        baseName: String = "AI_EDITED"
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = "${baseName}_${System.currentTimeMillis()}.jpg"
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SmartCamera")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

        if (uri != null) {
            try {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 96, outputStream)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                uri
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        } else {
            null
        }
    }

    /**
     * Decodes a Bitmap safely from a content Uri with bounded memory size.
     */
    suspend fun loadBitmapFromUri(context: Context, uri: Uri, maxDimension: Int = 1920): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }

            var inSampleSize = 1
            val outHeight = options.outHeight
            val outWidth = options.outWidth
            if (outHeight > maxDimension || outWidth > maxDimension) {
                while ((outHeight / inSampleSize) > maxDimension || (outWidth / inSampleSize) > maxDimension) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            }
        } catch (e: Exception) {
            null
        }
    }
}
