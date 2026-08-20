package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.media.MediaActionSound
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.editor.PhotoEditorDialog
import com.example.ui.editor.PortraitBokehProcessor
import com.example.ui.editor.ImageProcessingUtils
import com.example.ui.theme.MyApplicationTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

enum class CameraMode(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    NIGHT("Night"),
    PORTRAIT("Portrait"),
    TRANSLATOR("Translate"),
    HI_RES("Hi-Res"),
    GROUP_PORTRAIT("Group")
}

class MainActivity : ComponentActivity() {
    private lateinit var cameraExecutor: ExecutorService
    private var volumeKeyActionHandler: ((isVolumeUp: Boolean) -> Boolean)? = null

    fun setVolumeKeyHandler(handler: ((isVolumeUp: Boolean) -> Boolean)?) {
        volumeKeyActionHandler = handler
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (volumeKeyActionHandler?.invoke(true) == true) return true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (volumeKeyActionHandler?.invoke(false) == true) return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        cameraExecutor = Executors.newSingleThreadExecutor()

        setContent {
            MyApplicationTheme {
                val permissionsState = rememberMultiplePermissionsState(
                    permissions = listOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.RECORD_AUDIO
                    )
                )

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (permissionsState.allPermissionsGranted) {
                        SmartCameraScreen(cameraExecutor)
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Beautiful Nature Background
                            AsyncImage(
                                model = "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?q=80&w=1080&auto=format&fit=crop",
                                contentDescription = "Nature Background",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Dark overlay for text readability
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Camera & Audio Required",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "To take photos, record videos, and run live AI features, please grant camera and microphone access.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(40.dp))
                                Button(
                                    onClick = { permissionsState.launchMultiplePermissionRequest() },
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(56.dp)
                                ) {
                                    Text("Grant Permissions", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@SuppressLint("RestrictedApi")
@Composable
fun SmartCameraScreen(cameraExecutor: ExecutorService) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settingsManager = remember { CameraSettingsManager(context) }
    var settings by remember { mutableStateOf(settingsManager.loadSettings()) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var cameraMode by remember { mutableStateOf(CameraMode.PHOTO) }
    var currentCamera by remember { mutableStateOf<Camera?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }

    var countdownSeconds by remember { mutableIntStateOf(0) }
    var isCountingDown by remember { mutableStateOf(false) }
    var isFrontFlashActive by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }

    var showGalleryViewer by remember { mutableStateOf(false) }
    var galleryMediaList by remember { mutableStateOf<List<GalleryMediaItem>>(emptyList()) }
    var photoToEditUri by remember { mutableStateOf<Uri?>(null) }

    // Live AI Beauty Filter State
    var beautySettings by remember { mutableStateOf(BeautySettings()) }
    var showBeautyHud by remember { mutableStateOf(false) }

    // Portrait & Group Portrait Bokeh Depth State
    var portraitAperture by remember { mutableStateOf(PortraitBokehProcessor.Aperture.F2_0) }
    var groupPortraitAperture by remember { mutableStateOf(PortraitBokehProcessor.Aperture.F2_8) }
    var isProcessingPortraitPhoto by remember { mutableStateOf(false) }

    // Photo Translator State
    var translatorSourceLang by remember { mutableStateOf(Language.AUTO) }
    var translatorTargetLang by remember { mutableStateOf(Language.ENGLISH) }
    var showSourceLangPicker by remember { mutableStateOf(false) }
    var showTargetLangPicker by remember { mutableStateOf(false) }
    var detectedTextBlocks by remember { mutableStateOf<List<TrackedTextBlock>>(emptyList()) }
    var currentTranslationResult by remember { mutableStateOf<PhotoTranslationResult?>(null) }
    var isTranslatingPhoto by remember { mutableStateOf(false) }

    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    DisposableEffect(Unit) {
        onDispose {
            textRecognizer.close()
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val media = loadDeviceRecentMedia(context)
            withContext(Dispatchers.Main) {
                galleryMediaList = media
            }
        }
    }

    // Live Face Detection & AI Age Estimation State
    var detectedFaces by remember { mutableStateOf<List<TrackedFace>>(emptyList()) }
    val faceAgeCache = remember { ConcurrentHashMap<Int, TrackedFace>() }
    var isEstimatingFaceAge by remember { mutableStateOf(false) }

    // Face Detection & AI Mode
    var activeDetectionMode by remember { mutableStateOf(settings.detectionMode) }

    val coroutineScope = rememberCoroutineScope()

    val faceDetector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build()
        FaceDetection.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            faceDetector.close()
        }
    }

    val mediaActionSound = remember {
        MediaActionSound().apply {
            load(MediaActionSound.SHUTTER_CLICK)
            load(MediaActionSound.START_VIDEO_RECORDING)
            load(MediaActionSound.STOP_VIDEO_RECORDING)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaActionSound.release()
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    fun applyZoom(ratio: Float) {
        val bounded = ratio.coerceIn(1f, 10f)
        zoomRatio = bounded
        currentCamera?.cameraControl?.setZoomRatio(bounded)
    }

    // Function to trigger Gemini AI age estimation on a cropped face frame
    fun requestAiAgeEstimation(faceId: Int, bounds: RectF) {
        if (isEstimatingFaceAge) return
        val previewBmp = previewView.bitmap ?: return
        isEstimatingFaceAge = true

        coroutineScope.launch {
            try {
                val cropLeft = (bounds.left * previewBmp.width).toInt().coerceIn(0, previewBmp.width - 2)
                val cropTop = (bounds.top * previewBmp.height).toInt().coerceIn(0, previewBmp.height - 2)
                val cropWidth = ((bounds.right - bounds.left) * previewBmp.width).toInt().coerceIn(2, previewBmp.width - cropLeft)
                val cropHeight = ((bounds.bottom - bounds.top) * previewBmp.height).toInt().coerceIn(2, previewBmp.height - cropTop)

                val faceCrop = Bitmap.createBitmap(previewBmp, cropLeft, cropTop, cropWidth, cropHeight)
                val (estimatedAge, mood) = AiService.estimateFaceAge(faceCrop)

                val updatedFace = TrackedFace(
                    id = faceId,
                    bounds = bounds,
                    estimatedAge = estimatedAge,
                    emotion = mood,
                    isAnalyzing = false,
                    lastAnalyzedTime = System.currentTimeMillis()
                )
                faceAgeCache[faceId] = updatedFace

                // Update UI state with AI result
                detectedFaces = detectedFaces.map {
                    if (it.id == faceId) updatedFace else it
                }
            } catch (e: Exception) {
                Log.e("FaceAge", "AI Age estimation failed", e)
            } finally {
                isEstimatingFaceAge = false
            }
        }
    }

    // Rebind camera use cases when settings or mode change
    LaunchedEffect(lensFacing, cameraMode, settings.videoResolution, settings.flashMode, settings.isFaceAgeOverlayEnabled, activeDetectionMode) {
        val cameraProvider = context.getCameraProvider()
        cameraProvider.unbindAll()

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

        val isPortraitMode = cameraMode == CameraMode.PORTRAIT || cameraMode == CameraMode.GROUP_PORTRAIT
        val shouldDetectFaces = (activeDetectionMode == DetectionMode.FACES && settings.isFaceAgeOverlayEnabled) || isPortraitMode
        val isTranslatorMode = cameraMode == CameraMode.TRANSLATOR
        val needsAnalysis = isTranslatorMode || shouldDetectFaces

        // Setup real-time ImageAnalysis for ML Kit Object & Face Detection only when active
        val imageAnalysis = if (needsAnalysis) {
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .setTargetResolution(android.util.Size(640, 480))
                .build()

            val isAnalyzingFrame = AtomicBoolean(false)
            val lastAnalysisTimestamp = AtomicLong(0L)

            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                val now = System.currentTimeMillis()
                val throttleMs = if (isTranslatorMode) 220L else 180L
                if (now - lastAnalysisTimestamp.get() < throttleMs || !isAnalyzingFrame.compareAndSet(false, true)) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val mediaImage = imageProxy.image
                if (mediaImage == null) {
                    isAnalyzingFrame.set(false)
                    imageProxy.close()
                    return@setAnalyzer
                }

                try {
                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                    val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)
                    val isRotated = rotationDegrees == 90 || rotationDegrees == 270
                    val imgWidth = if (isRotated) imageProxy.height else imageProxy.width
                    val imgHeight = if (isRotated) imageProxy.width else imageProxy.height
                    val isFront = lensFacing == CameraSelector.LENS_FACING_FRONT

                    if (isTranslatorMode) {
                        textRecognizer.process(inputImage)
                            .addOnSuccessListener { visionText ->
                                lastAnalysisTimestamp.set(System.currentTimeMillis())
                                val blocks = visionText.textBlocks.mapIndexed { index, block ->
                                    val box = block.boundingBox ?: android.graphics.Rect()
                                    val leftNorm = if (isFront) {
                                        1f - (box.right.toFloat() / imgWidth.toFloat())
                                    } else {
                                        box.left.toFloat() / imgWidth.toFloat()
                                    }
                                    val rightNorm = if (isFront) {
                                        1f - (box.left.toFloat() / imgWidth.toFloat())
                                    } else {
                                        box.right.toFloat() / imgWidth.toFloat()
                                    }
                                    val topNorm = box.top.toFloat() / imgHeight.toFloat()
                                    val bottomNorm = box.bottom.toFloat() / imgHeight.toFloat()

                                    TrackedTextBlock(
                                        id = index,
                                        text = block.text,
                                        bounds = androidx.compose.ui.geometry.Rect(
                                            leftNorm.coerceIn(0f, 1f),
                                            topNorm.coerceIn(0f, 1f),
                                            rightNorm.coerceIn(0f, 1f),
                                            bottomNorm.coerceIn(0f, 1f)
                                        )
                                    )
                                }
                                detectedTextBlocks = blocks
                            }
                            .addOnFailureListener {
                                detectedTextBlocks = emptyList()
                            }
                            .addOnCompleteListener {
                                isAnalyzingFrame.set(false)
                                imageProxy.close()
                            }
                    } else if (shouldDetectFaces) {
                        faceDetector.process(inputImage)
                            .addOnSuccessListener { detectedFaceList ->
                                lastAnalysisTimestamp.set(System.currentTimeMillis())
                                if (detectedFaceList.isEmpty()) {
                                    detectedFaces = emptyList()
                                } else {
                                    val mapped = detectedFaceList.mapIndexed { index, face ->
                                        val box = face.boundingBox

                                        val leftNorm = if (isFront) {
                                            1f - (box.right.toFloat() / imgWidth.toFloat())
                                        } else {
                                            box.left.toFloat() / imgWidth.toFloat()
                                        }
                                        val rightNorm = if (isFront) {
                                            1f - (box.left.toFloat() / imgWidth.toFloat())
                                        } else {
                                            box.right.toFloat() / imgWidth.toFloat()
                                        }
                                        val topNorm = box.top.toFloat() / imgHeight.toFloat()
                                        val bottomNorm = box.bottom.toFloat() / imgHeight.toFloat()

                                        val normRect = RectF(
                                            leftNorm.coerceIn(0f, 1f),
                                            topNorm.coerceIn(0f, 1f),
                                            rightNorm.coerceIn(0f, 1f),
                                            bottomNorm.coerceIn(0f, 1f)
                                        )

                                        val cached = faceAgeCache[index]
                                        val smileProb = face.smilingProbability ?: 0f
                                        val expression = if (smileProb > 0.65f) "Smiling 😊" else if (smileProb > 0.35f) "Joyful" else "Neutral"

                                        if (activeDetectionMode == DetectionMode.FACES && settings.isFaceAgeOverlayEnabled) {
                                            if ((cached == null || (now - cached.lastAnalyzedTime > 5000L)) && !isEstimatingFaceAge) {
                                                requestAiAgeEstimation(index, normRect)
                                            }
                                        }

                                        TrackedFace(
                                            id = index,
                                            bounds = normRect,
                                            estimatedAge = cached?.estimatedAge ?: "Scanning...",
                                            emotion = cached?.emotion ?: expression,
                                            isAnalyzing = cached?.isAnalyzing ?: (cached == null),
                                            lastAnalyzedTime = cached?.lastAnalyzedTime ?: now
                                        )
                                    }
                                    detectedFaces = mapped
                                }
                            }
                            .addOnFailureListener {
                                detectedFaces = emptyList()
                            }
                            .addOnCompleteListener {
                                isAnalyzingFrame.set(false)
                                imageProxy.close()
                            }
                    } else {
                        isAnalyzingFrame.set(false)
                        imageProxy.close()
                    }
                } catch (e: Exception) {
                    isAnalyzingFrame.set(false)
                    imageProxy.close()
                }
            }
            analysis
        } else null

        try {
            when (cameraMode) {
                CameraMode.PHOTO, CameraMode.PORTRAIT, CameraMode.NIGHT, 
                CameraMode.TRANSLATOR, CameraMode.HI_RES, CameraMode.GROUP_PORTRAIT -> {
                    val builder = ImageCapture.Builder()

                    if (settings.flashMode != FlashMode.TORCH) {
                        builder.setFlashMode(settings.flashMode.flashModeInt)
                    }

                    if (settings.photoResolution != PhotoResolution.AUTO && settings.photoResolution.size != null) {
                        val resolutionSelector = androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
                            .setResolutionStrategy(androidx.camera.core.resolutionselector.ResolutionStrategy(settings.photoResolution.size!!, androidx.camera.core.resolutionselector.ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                            .build()
                        builder.setResolutionSelector(resolutionSelector)
                        builder.setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    } else if (cameraMode == CameraMode.NIGHT || cameraMode == CameraMode.HI_RES) {
                        builder.setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    } else {
                        builder.setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    }

                    val useCase = builder.build()
                    imageCapture = useCase

                    val boundUseCases = mutableListOf<androidx.camera.core.UseCase>(preview, useCase)
                    if (imageAnalysis != null) {
                        boundUseCases.add(imageAnalysis)
                    }

                    val cam = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        *boundUseCases.toTypedArray()
                    )
                    currentCamera = cam
                    cam.cameraControl.setZoomRatio(zoomRatio)

                    if (settings.flashMode == FlashMode.TORCH) {
                        cam.cameraControl.enableTorch(true)
                    } else {
                        cam.cameraControl.enableTorch(false)
                    }
                }
                CameraMode.VIDEO -> {
                    val qualitySelector = QualitySelector.fromOrderedList(
                        listOf(
                            settings.videoResolution.quality,
                            Quality.FHD,
                            Quality.HD,
                            Quality.SD,
                            Quality.LOWEST
                        ),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.LOWEST)
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .build()
                    val useCase = VideoCapture.withOutput(recorder)
                    videoCapture = useCase

                    try {
                        val cam = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            useCase
                        )
                        currentCamera = cam
                        cam.cameraControl.setZoomRatio(zoomRatio)

                        if (settings.flashMode == FlashMode.TORCH) {
                            cam.cameraControl.enableTorch(true)
                        } else {
                            cam.cameraControl.enableTorch(false)
                        }
                    } catch (e: Exception) {
                        // Fallback for emulators without hardware video encoders
                        Log.e("Camera", "Failed to bind video use case on emulator, binding preview only", e)
                        val cam = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview
                        )
                        currentCamera = cam
                    }
                }
            }
        } catch (exc: Exception) {
            Log.e("Camera", "Use case binding failed", exc)
        }
    }

    // Photo capture execution helper
    fun executePhotoCapture() {
        val imageCaptureUseCase = imageCapture ?: return
        
        val isFront = lensFacing == CameraSelector.LENS_FACING_FRONT
        val isFlashRequested = settings.flashMode == FlashMode.ON || settings.flashMode == FlashMode.TORCH || settings.flashMode == FlashMode.AUTO

        val isPortrait = cameraMode == CameraMode.PORTRAIT
        val isGroupPortrait = cameraMode == CameraMode.GROUP_PORTRAIT
        val isTranslator = cameraMode == CameraMode.TRANSLATOR
        val isBokehMode = isPortrait || isGroupPortrait
        val selectedAperture = if (isGroupPortrait) groupPortraitAperture else portraitAperture

        val captureLogic = {
            val name = if (isGroupPortrait) "GroupPortrait_${System.currentTimeMillis()}.jpg" 
                       else if (isPortrait) "Portrait_${System.currentTimeMillis()}.jpg" 
                       else if (isTranslator) "Translate_${System.currentTimeMillis()}.jpg"
                       else "SmartCamera_${System.currentTimeMillis()}.jpg"
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
                }
            }
            val outputOptions = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ).build()

            if (settings.isShutterSoundEnabled) {
                mediaActionSound.play(MediaActionSound.SHUTTER_CLICK)
            }

            imageCaptureUseCase.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        isFrontFlashActive = false
                        val savedUri = output.savedUri
                        if (savedUri != null) {
                            if (isBokehMode) {
                                isProcessingPortraitPhoto = true
                                Toast.makeText(
                                    context,
                                    if (isGroupPortrait) "Applying Group Portrait Depth..." else "Rendering Portrait Bokeh...",
                                    Toast.LENGTH_SHORT
                                ).show()

                                coroutineScope.launch(Dispatchers.IO) {
                                    try {
                                        val originalBitmap = ImageProcessingUtils.loadBitmapFromUri(context, savedUri, maxDimension = 3840)
                                        if (originalBitmap != null) {
                                            val bokehBitmap = PortraitBokehProcessor.applyPortraitBokeh(
                                                sourceBitmap = originalBitmap,
                                                isGroupPortrait = isGroupPortrait,
                                                aperture = selectedAperture
                                            )

                                            context.contentResolver.openOutputStream(savedUri, "wt")?.use { outStream ->
                                                bokehBitmap.compress(Bitmap.CompressFormat.JPEG, 96, outStream)
                                            }

                                            if (originalBitmap != bokehBitmap) {
                                                originalBitmap.recycle()
                                            }
                                            bokehBitmap.recycle()
                                        }
                                    } catch (e: Exception) {
                                        Log.e("Camera", "Failed to apply portrait bokeh blur", e)
                                    } finally {
                                        withContext(Dispatchers.Main) {
                                            isProcessingPortraitPhoto = false
                                            val newItem = GalleryMediaItem(
                                                uri = savedUri,
                                                isVideo = false,
                                                timestamp = System.currentTimeMillis(),
                                                name = name
                                            )
                                            galleryMediaList = listOf(newItem) + galleryMediaList.filter { it.uri != savedUri }
                                            Toast.makeText(
                                                context,
                                                if (isGroupPortrait) "Group Portrait saved with depth blur ✨" else "Portrait saved with bokeh blur ✨",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            } else if (isTranslator) {
                                isTranslatingPhoto = true
                                val newItem = GalleryMediaItem(
                                    uri = savedUri,
                                    isVideo = false,
                                    timestamp = System.currentTimeMillis(),
                                    name = name
                                )
                                galleryMediaList = listOf(newItem) + galleryMediaList
                                Toast.makeText(context, "Scanning & translating photo...", Toast.LENGTH_SHORT).show()

                                coroutineScope.launch(Dispatchers.IO) {
                                    try {
                                        val originalBitmap = ImageProcessingUtils.loadBitmapFromUri(context, savedUri, maxDimension = 1920)
                                        if (originalBitmap != null) {
                                            val ocrFallback = detectedTextBlocks.joinToString("\n") { it.text }
                                            val translationResult = AiService.translateImage(
                                                bitmap = originalBitmap,
                                                sourceLang = translatorSourceLang,
                                                targetLang = translatorTargetLang,
                                                recognizedTextFallback = ocrFallback
                                            )
                                            withContext(Dispatchers.Main) {
                                                currentTranslationResult = translationResult
                                            }
                                            originalBitmap.recycle()
                                        }
                                    } catch (e: Exception) {
                                        Log.e("Camera", "Photo translation error", e)
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Translation error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    } finally {
                                        withContext(Dispatchers.Main) {
                                            isTranslatingPhoto = false
                                        }
                                    }
                                }
                            } else {
                                val newItem = GalleryMediaItem(
                                    uri = savedUri,
                                    isVideo = false,
                                    timestamp = System.currentTimeMillis(),
                                    name = name
                                )
                                galleryMediaList = listOf(newItem) + galleryMediaList
                                Toast.makeText(context, "Photo saved to Gallery", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    override fun onError(exc: ImageCaptureException) {
                        isFrontFlashActive = false
                        Log.e("Camera", "Photo capture failed: ${exc.message}", exc)
                        Toast.makeText(context, "Capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        if (isFront && isFlashRequested) {
            isFrontFlashActive = true
            coroutineScope.launch {
                delay(150) // wait for screen to brighten
                captureLogic()
            }
        } else {
            captureLogic()
        }
    }

    // Unified Shutter Trigger (handles timer countdown & video toggle)
    fun triggerShutter() {
        if (cameraMode == CameraMode.VIDEO) {
            if (isRecording) {
                recording?.stop()
                recording = null
                isRecording = false
                if (settings.isShutterSoundEnabled) {
                    mediaActionSound.play(MediaActionSound.STOP_VIDEO_RECORDING)
                }
            } else {
                val videoCaptureUseCase = videoCapture ?: return
                val name = "SmartCamera_${System.currentTimeMillis()}.mp4"
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                }
                val mediaStoreOutputOptions = MediaStoreOutputOptions
                    .Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                    .setContentValues(contentValues)
                    .build()

                if (settings.isShutterSoundEnabled) {
                    mediaActionSound.play(MediaActionSound.START_VIDEO_RECORDING)
                }

                recording = videoCaptureUseCase.output
                    .prepareRecording(context, mediaStoreOutputOptions)
                    .apply {
                        if (settings.isAudioEnabledInVideo &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            withAudioEnabled()
                        }
                    }
                    .start(ContextCompat.getMainExecutor(context)) { recordEvent ->
                        when (recordEvent) {
                            is VideoRecordEvent.Start -> {
                                isRecording = true
                            }
                            is VideoRecordEvent.Finalize -> {
                                isRecording = false
                                if (!recordEvent.hasError()) {
                                    val outputUri = recordEvent.outputResults.outputUri
                                    val newItem = GalleryMediaItem(
                                        uri = outputUri,
                                        isVideo = true,
                                        timestamp = System.currentTimeMillis(),
                                        name = name
                                    )
                                    galleryMediaList = listOf(newItem) + galleryMediaList
                                    Toast.makeText(context, "Video saved successfully (${settings.videoResolution.label})", Toast.LENGTH_SHORT).show()
                                } else {
                                    recording?.close()
                                    recording = null
                                    Toast.makeText(context, "Video capture failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
            }
        } else {
            if (settings.timerOption.seconds > 0) {
                if (isCountingDown) return
                isCountingDown = true
                coroutineScope.launch {
                    for (sec in settings.timerOption.seconds downTo 1) {
                        countdownSeconds = sec
                        delay(1000)
                    }
                    countdownSeconds = 0
                    isCountingDown = false
                    executePhotoCapture()
                }
            } else {
                executePhotoCapture()
            }
        }
    }

    // Hardware Volume Button Action Interceptor
    DisposableEffect(settings.volumeKeyAction, isRecording, cameraMode, zoomRatio) {
        val activity = context as? MainActivity
        activity?.setVolumeKeyHandler { isVolumeUp ->
            when (settings.volumeKeyAction) {
                VolumeKeyAction.SHUTTER -> {
                    triggerShutter()
                    true
                }
                VolumeKeyAction.ZOOM -> {
                    val step = if (isVolumeUp) 0.5f else -0.5f
                    applyZoom(zoomRatio + step)
                    true
                }
                VolumeKeyAction.SYSTEM -> {
                    false
                }
            }
        }
        onDispose {
            activity?.setVolumeKeyHandler(null)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Camera Viewfinder
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        applyZoom(zoomRatio * zoom)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            val factory = previewView.meteringPointFactory
                            val point = factory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                .addPoint(point, FocusMeteringAction.FLAG_AE)
                                .build()
                            currentCamera?.cameraControl?.startFocusAndMetering(action)
                            
                            focusPoint = offset
                            coroutineScope.launch {
                                delay(1500)
                                focusPoint = null
                            }
                        }
                    )
                }
        )

        // Visual Focus Ring Feedback
        focusPoint?.let { point ->
            Box(
                modifier = Modifier
                    .offset(x = (point.x / context.resources.displayMetrics.density).dp - 30.dp,
                            y = (point.y / context.resources.displayMetrics.density).dp - 30.dp)
                    .size(60.dp)
                    .border(2.dp, Color.Yellow, CircleShape)
            )
        }

        // Live Face Detection & AI-Estimated Age Overlay
        if (activeDetectionMode == DetectionMode.FACES && settings.isFaceAgeOverlayEnabled) {
            FaceAgeOverlay(
                faces = detectedFaces,
                onFaceClick = { face ->
                    // Re-trigger live face age estimation if tapped
                    requestAiAgeEstimation(face.id, face.bounds)
                }
            )
        }

        // Live Portrait & Group Portrait Depth Focus Overlay
        if (cameraMode == CameraMode.PORTRAIT || cameraMode == CameraMode.GROUP_PORTRAIT) {
            PortraitDepthOverlay(
                isGroupPortrait = (cameraMode == CameraMode.GROUP_PORTRAIT),
                faces = detectedFaces,
                aperture = if (cameraMode == CameraMode.GROUP_PORTRAIT) groupPortraitAperture else portraitAperture
            )
        }

        // Live Text Recognition Overlay (Translate Mode)
        if (cameraMode == CameraMode.TRANSLATOR) {
            LiveTextRecognitionOverlay(textBlocks = detectedTextBlocks)
        }

        // Real-time Bokeh Processing Feedback Pill
        if (isProcessingPortraitPhoto) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(24.dp))
                    .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Color(0xFFFFD54F),
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (cameraMode == CameraMode.GROUP_PORTRAIT) "Rendering Group Depth..." else "Rendering Portrait Bokeh...",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Real-time Translation Processing Feedback Pill
        if (isTranslatingPhoto) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                    .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = Color(0xFF00E5FF),
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Translating Photo...",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Composition Grid Lines (Rule of Thirds)
        if (settings.isGridEnabled) {
            RuleOfThirdsGrid()
        }

        // Top Section: Settings, AI Mode Switcher & Flash
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings Button
                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }

                // AI Detection Mode Switcher (Faces / Off)
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf(
                        Triple(DetectionMode.FACES, "Faces", Icons.Default.Face),
                        Triple(DetectionMode.OFF, "Off", Icons.Default.VisibilityOff)
                    )
                    modes.forEach { (mode, label, icon) ->
                        val isSelected = activeDetectionMode == mode
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable {
                                    activeDetectionMode = mode
                                    val newSettings = settings.copy(detectionMode = mode)
                                    settings = newSettings
                                    settingsManager.saveSettings(newSettings)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Live Beauty Mode Button
                    IconButton(
                        onClick = { showBeautyHud = !showBeautyHud },
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (beautySettings.isEnabled) Color(0xFFFFB6C1).copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.5f),
                                CircleShape
                            )
                            .border(
                                1.5.dp,
                                if (beautySettings.isEnabled) Color(0xFFFFB6C1) else Color.Transparent,
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.FaceRetouchingNatural,
                            contentDescription = "Beauty Filter",
                            tint = if (beautySettings.isEnabled) Color(0xFFFFB6C1) else Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Flash Mode Quick Button
                    IconButton(
                        onClick = {
                            val nextFlash = when (settings.flashMode) {
                                FlashMode.AUTO -> FlashMode.ON
                                FlashMode.ON -> FlashMode.TORCH
                                FlashMode.TORCH -> FlashMode.OFF
                                FlashMode.OFF -> FlashMode.AUTO
                            }
                            val newSettings = settings.copy(flashMode = nextFlash)
                            settings = newSettings
                            settingsManager.saveSettings(newSettings)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = settings.flashMode.toIcon(),
                            contentDescription = "Flash: ${settings.flashMode.label}",
                            tint = if (settings.flashMode == FlashMode.TORCH || settings.flashMode == FlashMode.ON) Color.Yellow else Color.White
                        )
                    }
                }
            }

            // Live Beauty Filter Controls HUD Drawer
            LiveBeautyHudOverlay(
                beautySettings = beautySettings,
                isVisible = showBeautyHud,
                onBeautySettingsChange = { beautySettings = it },
                onClose = { showBeautyHud = false }
            )

            // Secondary Status Banner (Recording / Object Count / Video Res)
            if (isRecording) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color.Red.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("REC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(settings.videoResolution.label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }

            // Photo Translator Top Selector Header
            if (cameraMode == CameraMode.TRANSLATOR) {
                Spacer(modifier = Modifier.height(8.dp))
                PhotoTranslatorHeader(
                    sourceLanguage = translatorSourceLang,
                    targetLanguage = translatorTargetLang,
                    onSourceClick = { showSourceLangPicker = true },
                    onTargetClick = { showTargetLangPicker = true },
                    onSwapLanguages = {
                        if (translatorSourceLang != Language.AUTO) {
                            val temp = translatorSourceLang
                            translatorSourceLang = translatorTargetLang
                            translatorTargetLang = temp
                        }
                    }
                )
            }
        }

        // Timer Countdown Overlay
        TimerCountdownOverlay(
            remainingSeconds = countdownSeconds,
            modifier = Modifier.align(Alignment.Center)
        )

        // Bottom Controls Section
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Portrait & Group Portrait Aperture / Depth Controls
            if (cameraMode == CameraMode.PORTRAIT) {
                PortraitApertureSelector(
                    selectedAperture = portraitAperture,
                    onApertureSelected = { portraitAperture = it },
                    isGroupPortrait = false,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            } else if (cameraMode == CameraMode.GROUP_PORTRAIT) {
                PortraitApertureSelector(
                    selectedAperture = groupPortraitAperture,
                    onApertureSelected = { groupPortraitAperture = it },
                    isGroupPortrait = true,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // Mode Selector
            Row(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CameraMode.entries.forEach { mode ->
                    val isSelected = mode == cameraMode
                    Text(
                        text = mode.label,
                        color = if (isSelected) Color.Black else Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) Color.White else Color.Transparent)
                            .clickable { cameraMode = mode }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Capture / Record Button and Camera Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery / Last taken picture
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.DarkGray.copy(alpha = 0.8f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                        .clickable {
                            showGalleryViewer = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (galleryMediaList.isNotEmpty()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(galleryMediaList.first().uri)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Open Gallery",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = "Open Gallery",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Shutter Button
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .border(4.dp, if (cameraMode == CameraMode.TRANSLATOR) Color(0xFF00E5FF) else Color.White, CircleShape)
                        .clickable { triggerShutter() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                if (cameraMode == CameraMode.VIDEO && isRecording) Color.Red
                                else if (cameraMode == CameraMode.TRANSLATOR) Color(0xFF00E5FF)
                                else if (isCountingDown) Color.Yellow
                                else Color.White
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cameraMode == CameraMode.TRANSLATOR) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Translate",
                                tint = Color.Black,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // Switch Camera (Front/Back)
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color.DarkGray.copy(alpha = 0.8f), CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                ) {
                    Icon(
                        Icons.Default.FlipCameraIos,
                        contentDescription = "Switch Camera",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Translation Result Dialog
        if (currentTranslationResult != null) {
            TranslationResultDialog(
                result = currentTranslationResult!!,
                targetLanguage = translatorTargetLang,
                onDismiss = { currentTranslationResult = null }
            )
        }

        // Language Picker Dialogs
        if (showSourceLangPicker) {
            LanguagePickerDialog(
                title = "Select Source Language",
                languages = Language.SOURCE_LANGUAGES,
                selectedLanguage = translatorSourceLang,
                onLanguageSelected = { translatorSourceLang = it },
                onDismiss = { showSourceLangPicker = false }
            )
        }

        if (showTargetLangPicker) {
            LanguagePickerDialog(
                title = "Select Target Language",
                languages = Language.SUPPORTED_LANGUAGES,
                selectedLanguage = translatorTargetLang,
                onLanguageSelected = { translatorTargetLang = it },
                onDismiss = { showTargetLangPicker = false }
            )
        }

        // Gallery Viewer Dialog
        if (showGalleryViewer) {
            GalleryViewer(
                mediaList = galleryMediaList,
                onDismiss = { showGalleryViewer = false },
                onDelete = { itemToDelete ->
                    try {
                        context.contentResolver.delete(itemToDelete.uri, null, null)
                    } catch (e: Exception) {
                        Log.e("Gallery", "Error deleting item", e)
                    }
                    galleryMediaList = galleryMediaList.filter { it.uri != itemToDelete.uri }
                },
                onPhotoEdited = { editedItem ->
                    galleryMediaList = listOf(editedItem) + galleryMediaList
                }
            )
        }

        // Direct Photo Editor Dialog
        if (photoToEditUri != null) {
            PhotoEditorDialog(
                initialUri = photoToEditUri!!,
                onDismiss = { photoToEditUri = null },
                onSaveSuccess = { savedUri ->
                    photoToEditUri = null
                    val newItem = GalleryMediaItem(
                        uri = savedUri,
                        isVideo = false,
                        timestamp = System.currentTimeMillis(),
                        name = "Edited Photo"
                    )
                    galleryMediaList = listOf(newItem) + galleryMediaList
                }
            )
        }

        // Settings Bottom Sheet
        if (showSettingsSheet) {
            SettingsBottomSheet(
                settings = settings,
                onSettingsChanged = { newSettings ->
                    settings = newSettings
                    settingsManager.saveSettings(newSettings)
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        // Front Flash Overlay (Full Screen White)
        if (isFrontFlashActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }
    }
}

fun loadDeviceRecentMedia(context: Context): List<GalleryMediaItem> {
    val items = mutableListOf<GalleryMediaItem>()
    try {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            var count = 0
            while (cursor.moveToNext() && count < 30) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn) ?: "Image"
                val date = cursor.getLong(dateColumn) * 1000L
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                items.add(
                    GalleryMediaItem(
                        uri = contentUri,
                        isVideo = false,
                        timestamp = date,
                        name = name
                    )
                )
                count++
            }
        }
    } catch (e: Exception) {
        Log.e("Gallery", "Error loading recent media", e)
    }
    return items
}

suspend fun Context.getCameraProvider(): ProcessCameraProvider = suspendCoroutine { continuation ->
    ProcessCameraProvider.getInstance(this).also { cameraProvider ->
        cameraProvider.addListener({
            continuation.resume(cameraProvider.get())
        }, ContextCompat.getMainExecutor(this))
    }
}
