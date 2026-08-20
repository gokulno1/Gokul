package com.example.ui.editor

import android.content.Context
import android.graphics.*
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * High-performance engine for optical-grade Portrait & Group Portrait background bokeh blur.
 */
object PortraitBokehProcessor {

    private const val TAG = "PortraitBokehProcessor"

    enum class Aperture(val label: String, val fStop: String, val blurRadiusFactor: Float, val description: String) {
        F1_4("f/1.4", "f/1.4", 1.4f, "Dreamy Deep Bokeh"),
        F2_0("f/2.0", "f/2.0", 1.0f, "Classic Studio Portrait"),
        F2_8("f/2.8", "f/2.8", 0.75f, "Natural Soft Depth"),
        F4_0("f/4.0", "f/4.0", 0.5f, "Wide Group Depth"),
        F5_6("f/5.6", "f/5.6", 0.3f, "Subtle Background Falloff")
    }

    /**
     * Applies optical Bokeh background blur for single subject Portrait or Group Portrait.
     *
     * @param sourceBitmap The input captured image bitmap.
     * @param isGroupPortrait True if in Group Portrait mode (preserves all group members).
     * @param aperture Selected virtual lens aperture controlling depth of field.
     * @param blurIntensity User override strength (0.0f to 1.0f, default 0.85f).
     * @return A newly composited Bitmap with crisp in-focus subjects and smoothly blurred background.
     */
    suspend fun applyPortraitBokeh(
        sourceBitmap: Bitmap,
        isGroupPortrait: Boolean = false,
        aperture: Aperture = if (isGroupPortrait) Aperture.F2_8 else Aperture.F2_0,
        blurIntensity: Float = 0.85f
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = sourceBitmap.width
        val height = sourceBitmap.height
        if (width <= 0 || height <= 0) return@withContext sourceBitmap

        Log.d(TAG, "Starting portrait blur processing: ${width}x${height}, isGroup=$isGroupPortrait, aperture=${aperture.fStop}")

        // 1. Generate the blurred background layer
        val baseBlurRadius = (max(width, height) * 0.035f * aperture.blurRadiusFactor * blurIntensity.coerceIn(0.1f, 1.5f)).toInt().coerceIn(8, 60)
        val blurredBackground = createOpticalBokehBitmap(sourceBitmap, baseBlurRadius)

        // 2. Generate the Foreground Subject Mask (Alpha Bitmap: White = Foreground Subject, Black = Blurred Background)
        val subjectAlphaMask = tryGenerateSubjectMask(sourceBitmap, isGroupPortrait)

        // 3. Composite Foreground Subject over Blurred Background using Mask
        val outputBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outputBitmap)

        // Draw blurred background first
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(blurredBackground, 0f, 0f, bgPaint)

        // Mask and draw sharp foreground
        val sharpForeground = extractSharpForeground(sourceBitmap, subjectAlphaMask)
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(sharpForeground, 0f, 0f, fgPaint)

        // Clean up temporary layers
        if (blurredBackground != sourceBitmap) blurredBackground.recycle()
        if (subjectAlphaMask != sourceBitmap) subjectAlphaMask.recycle()
        if (sharpForeground != sourceBitmap) sharpForeground.recycle()

        Log.d(TAG, "Portrait blur processing finished successfully.")
        outputBitmap
    }

    /**
     * Attempts ML Kit Selfie Segmentation first; falls back / merges with Face Detection for multi-subject and robust groups.
     */
    private suspend fun tryGenerateSubjectMask(sourceBitmap: Bitmap, isGroupPortrait: Boolean): Bitmap {
        val width = sourceBitmap.width
        val height = sourceBitmap.height

        var segmentationMaskBitmap: Bitmap? = null

        // Try ML Kit Selfie Segmentation
        try {
            val segmenterOptions = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()

            val segmenter = Segmentation.getClient(segmenterOptions)
            val inputImage = InputImage.fromBitmap(sourceBitmap, 0)
            val maskResult = Tasks.await(segmenter.process(inputImage), 3500, TimeUnit.MILLISECONDS)

            val maskBuffer = maskResult.buffer
            val maskW = maskResult.width
            val maskH = maskResult.height

            if (maskW > 0 && maskH > 0 && maskBuffer.remaining() >= maskW * maskH * 4) {
                maskBuffer.rewind()
                val pixels = IntArray(maskW * maskH)
                var hasStrongForeground = false

                for (i in 0 until (maskW * maskH)) {
                    val confidence = maskBuffer.float
                    if (confidence > 0.45f) hasStrongForeground = true

                    // Smooth sigmoid-like feathering for natural hair and edge blending
                    val smoothAlpha = when {
                        confidence >= 0.80f -> 255
                        confidence <= 0.15f -> 0
                        else -> {
                            val normalized = (confidence - 0.15f) / (0.80f - 0.15f)
                            (normalized * normalized * (3 - 2 * normalized) * 255).toInt().coerceIn(0, 255)
                        }
                    }
                    pixels[i] = Color.argb(smoothAlpha, 255, 255, 255)
                }

                if (hasStrongForeground) {
                    val rawMask = Bitmap.createBitmap(pixels, maskW, maskH, Bitmap.Config.ARGB_8888)
                    segmentationMaskBitmap = if (maskW != width || maskH != height) {
                        Bitmap.createScaledBitmap(rawMask, width, height, true).also { rawMask.recycle() }
                    } else {
                        rawMask
                    }
                }
            }
            segmenter.close()
        } catch (e: Exception) {
            Log.w(TAG, "Selfie segmentation unavailable or timed out, utilizing smart face & body fallbacks: ${e.message}")
        }

        // Detect Faces (Essential for Group Portrait and as robust enhancer/fallback)
        val detectedFaceRects = mutableListOf<RectF>()
        try {
            val faceDetectorOptions = FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
                .build()

            val detector = FaceDetection.getClient(faceDetectorOptions)
            val inputImage = InputImage.fromBitmap(sourceBitmap, 0)
            val faces = Tasks.await(detector.process(inputImage), 2500, TimeUnit.MILLISECONDS)

            for (face in faces) {
                val box = face.boundingBox
                detectedFaceRects.add(RectF(box))
            }
            detector.close()
        } catch (e: Exception) {
            Log.w(TAG, "Face detection fallback failed: ${e.message}")
        }

        // If we have both segmentation mask and group faces, ensure ALL group faces are covered!
        if (segmentationMaskBitmap != null) {
            if (isGroupPortrait && detectedFaceRects.isNotEmpty()) {
                // Enhance segmentation mask to ensure every person in group is clearly included
                val combinedMask = segmentationMaskBitmap.copy(Bitmap.Config.ARGB_8888, true)
                val maskCanvas = Canvas(combinedMask)
                val addPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
                }

                for (faceBox in detectedFaceRects) {
                    drawSoftSubjectBody(maskCanvas, faceBox, width, height, addPaint)
                }
                segmentationMaskBitmap.recycle()
                return combinedMask
            }
            return segmentationMaskBitmap
        }

        // Fallback: Generate smart geometric subject masks from detected faces
        val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(maskBitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }

        if (detectedFaceRects.isNotEmpty()) {
            for (faceBox in detectedFaceRects) {
                drawSoftSubjectBody(canvas, faceBox, width, height, paint)
            }
        } else {
            // Default center-weighted optical depth mask (for macro/objects/pets)
            val centerX = width / 2f
            val centerY = height * 0.48f
            val radiusX = width * 0.36f
            val radiusY = height * 0.40f

            val gradient = RadialGradient(
                centerX, centerY, max(radiusX, radiusY),
                intArrayOf(Color.WHITE, Color.WHITE, Color.argb(160, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 0.75f, 1.0f),
                Shader.TileMode.CLAMP
            )
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = gradient
            }
            canvas.drawOval(RectF(centerX - radiusX, centerY - radiusY, centerX + radiusX, centerY + radiusY * 1.2f), centerPaint)
        }

        return maskBitmap
    }

    /**
     * Draws an anatomically contoured soft body mask (head, hair, neck, shoulders, torso) around a detected face.
     */
    private fun drawSoftSubjectBody(
        canvas: Canvas,
        faceBox: RectF,
        bitmapWidth: Int,
        bitmapHeight: Int,
        paint: Paint
    ) {
        val faceWidth = faceBox.width()
        val faceHeight = faceBox.height()
        val faceCenterX = faceBox.centerX()
        val faceCenterY = faceBox.centerY()

        // 1. Head & Hair Oval
        val headRadiusX = faceWidth * 0.72f
        val headRadiusY = faceHeight * 0.85f
        val headRect = RectF(
            faceCenterX - headRadiusX,
            faceCenterY - headRadiusY * 0.9f,
            faceCenterX + headRadiusX,
            faceCenterY + headRadiusY * 0.95f
        )
        
        val headGradient = RadialGradient(
            faceCenterX, faceCenterY, max(headRadiusX, headRadiusY),
            intArrayOf(Color.WHITE, Color.WHITE, Color.argb(180, 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 0.65f, 0.88f, 1.0f),
            Shader.TileMode.CLAMP
        )
        val headPaint = Paint(paint).apply { shader = headGradient }
        canvas.drawOval(headRect, headPaint)

        // 2. Shoulders and Upper Torso Region
        val shoulderWidth = faceWidth * 2.3f
        val torsoBottom = min(bitmapHeight.toFloat(), faceCenterY + faceHeight * 3.5f)
        val shoulderTop = faceCenterY + faceHeight * 0.4f

        val torsoRect = RectF(
            faceCenterX - shoulderWidth / 2f,
            shoulderTop,
            faceCenterX + shoulderWidth / 2f,
            torsoBottom
        )

        val torsoGradient = LinearGradient(
            faceCenterX, shoulderTop,
            faceCenterX, torsoBottom,
            intArrayOf(Color.WHITE, Color.WHITE, Color.argb(140, 255, 255, 255)),
            floatArrayOf(0f, 0.7f, 1.0f),
            Shader.TileMode.CLAMP
        )
        val torsoPaint = Paint(paint).apply { shader = torsoGradient }
        canvas.drawRoundRect(torsoRect, faceWidth * 0.5f, faceWidth * 0.5f, torsoPaint)
    }

    /**
     * Extracts sharp foreground pixels from source using alpha mask.
     */
    private fun extractSharpForeground(source: Bitmap, alphaMask: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Draw source bitmap
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Apply alpha mask with DST_IN mode (keeps source only where mask has alpha)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawBitmap(alphaMask, 0f, 0f, maskPaint)

        return result
    }

    /**
     * Generates a rich, creamy optical Bokeh blur simulation with luminous highlight spread.
     */
    private fun createOpticalBokehBitmap(source: Bitmap, blurRadius: Int): Bitmap {
        val scale = 0.35f
        val smallWidth = (source.width * scale).toInt().coerceAtLeast(16)
        val smallHeight = (source.height * scale).toInt().coerceAtLeast(16)

        // Downscale for performance and large optical blur radius
        val smallBitmap = Bitmap.createScaledBitmap(source, smallWidth, smallHeight, true)
        
        // Multi-pass fast stack blur for silky DSLR-like bokeh
        val effectiveRadius = (blurRadius * scale).toInt().coerceIn(3, 25)
        fastStackBlur(smallBitmap, effectiveRadius)
        fastStackBlur(smallBitmap, (effectiveRadius * 0.7f).toInt().coerceAtLeast(2))

        // Upscale back with bilinear filtering
        val blurredOutput = Bitmap.createScaledBitmap(smallBitmap, source.width, source.height, true)
        smallBitmap.recycle()

        // Apply subtle optical vignette and color temperature depth enhancement to the background
        val canvas = Canvas(blurredOutput)
        val vignetteRadius = sqrt((source.width * source.width + source.height * source.height).toDouble()).toFloat() * 0.55f
        val bokehVignette = RadialGradient(
            source.width / 2f,
            source.height / 2f,
            vignetteRadius,
            intArrayOf(Color.TRANSPARENT, Color.argb(45, 0, 0, 0)),
            floatArrayOf(0.6f, 1.0f),
            Shader.TileMode.CLAMP
        )
        val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = bokehVignette
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), vigPaint)

        return blurredOutput
    }

    /**
     * High-speed in-place StackBlur implementation for Android Bitmaps.
     */
    private fun fastStackBlur(sentBitmap: Bitmap, radius: Int) {
        if (radius < 1) return

        val w = sentBitmap.width
        val h = sentBitmap.height
        val pix = IntArray(w * h)
        sentBitmap.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        var rsum: Int
        var gsum: Int
        var bsum: Int
        var x: Int
        var y: Int
        var i: Int
        var p: Int
        var yp: Int
        var yi: Int
        var yw: Int
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum)
        for (idx in 0 until 256 * divsum) {
            dv[idx] = (idx / divsum)
        }

        yi = 0
        yw = 0

        val stack = Array(div) { IntArray(3) }
        var stackpointer: Int
        var stackstart: Int
        var sir: IntArray
        var rbs: Int
        val r1 = radius + 1
        var routsum: Int
        var goutsum: Int
        var boutsum: Int
        var rinsum: Int
        var ginsum: Int
        var binsum: Int

        for (row in 0 until h) {
            rinsum = 0
            ginsum = 0
            binsum = 0
            routsum = 0
            goutsum = 0
            boutsum = 0
            rsum = 0
            gsum = 0
            bsum = 0
            for (colOffset in -radius..radius) {
                p = pix[yi + min(wm, max(colOffset, 0))]
                sir = stack[colOffset + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = (p and 0x0000ff)

                rbs = r1 - Math.abs(colOffset)
                rsum += sir[0] * rbs
                gsum += sir[1] * rbs
                bsum += sir[2] * rbs
                if (colOffset > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }
            }
            stackpointer = radius

            for (col in 0 until w) {
                r[yi] = dv[rsum]
                g[yi] = dv[gsum]
                b[yi] = dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (row == 0) {
                    vmin[col] = min(col + radius + 1, wm)
                }
                p = pix[yw + vmin[col]]

                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = (p and 0x0000ff)

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi++
            }
            yw += w
        }

        for (col in 0 until w) {
            rinsum = 0
            ginsum = 0
            binsum = 0
            routsum = 0
            goutsum = 0
            boutsum = 0
            rsum = 0
            gsum = 0
            bsum = 0
            yp = -radius * w
            for (rowOffset in -radius..radius) {
                yi = max(0, yp) + col
                sir = stack[rowOffset + radius]
                sir[0] = r[yi]
                sir[1] = g[yi]
                sir[2] = b[yi]

                rbs = r1 - Math.abs(rowOffset)
                rsum += r[yi] * rbs
                gsum += g[yi] * rbs
                bsum += b[yi] * rbs

                if (rowOffset > 0) {
                    rinsum += sir[0]
                    ginsum += sir[1]
                    binsum += sir[2]
                } else {
                    routsum += sir[0]
                    goutsum += sir[1]
                    boutsum += sir[2]
                }

                if (rowOffset < hm) {
                    yp += w
                }
            }
            yi = col
            stackpointer = radius
            for (row in 0 until h) {
                pix[yi] = (-0x1000000 and pix[yi]) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

                rsum -= routsum
                gsum -= goutsum
                bsum -= boutsum

                stackstart = stackpointer - radius + div
                sir = stack[stackstart % div]

                routsum -= sir[0]
                goutsum -= sir[1]
                boutsum -= sir[2]

                if (col == 0) {
                    vmin[row] = min(row + r1, hm) * w
                }
                p = col + vmin[row]

                sir[0] = r[p]
                sir[1] = g[p]
                sir[2] = b[p]

                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]

                rsum += rinsum
                gsum += ginsum
                bsum += binsum

                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]

                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]

                rinsum -= sir[0]
                ginsum -= sir[1]
                binsum -= sir[2]

                yi += w
            }
        }

        sentBitmap.setPixels(pix, 0, w, 0, 0, w, h)
    }
}
