package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.AiService
import com.example.model.Language
import com.example.model.PhotoTranslationResult
import com.example.ui.editor.ImageProcessingUtils
import com.example.ui.editor.PhotoEditorDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class GalleryMediaItem(
    val uri: Uri,
    val isVideo: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val name: String = "Media"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryViewer(
    mediaList: List<GalleryMediaItem>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit,
    onDelete: (GalleryMediaItem) -> Unit,
    onPhotoEdited: (GalleryMediaItem) -> Unit = {}
) {
    val context = LocalContext.current
    var isGridView by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0))) }
    var editingItemUri by remember { mutableStateOf<Uri?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var galleryTranslationResult by remember { mutableStateOf<PhotoTranslationResult?>(null) }
    var isTranslatingPhoto by remember { mutableStateOf(false) }
    var galleryTargetLang by remember { mutableStateOf(Language.ENGLISH) }
    var showTargetLangPicker by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = currentIndex,
        pageCount = { mediaList.size }
    )

    LaunchedEffect(pagerState.currentPage) {
        if (mediaList.isNotEmpty()) {
            currentIndex = pagerState.currentPage
        }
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
                .background(Color.Black)
        ) {
            if (mediaList.isEmpty()) {
                // Empty state view
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Photos Yet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Photos and videos you capture with Smart Camera will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = {
                            openSystemGallery(context)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Collections, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Device Photos")
                    }
                }
            } else if (isGridView) {
                // Grid View of All Media
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Bar for Grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .background(Color.DarkGray.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Camera",
                                tint = Color.White
                            )
                        }

                        Text(
                            text = "Gallery (${mediaList.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        IconButton(
                            onClick = { openSystemGallery(context) },
                            modifier = Modifier
                                .background(Color.DarkGray.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Collections,
                                contentDescription = "Open System Gallery",
                                tint = Color.White
                            )
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(mediaList) { index, item ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.DarkGray)
                                    .clickable {
                                        currentIndex = index
                                        isGridView = false
                                    }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(item.uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (item.isVideo) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Videocam,
                                            contentDescription = "Video",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Full Screen Media Pager View
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = mediaList.getOrNull(page)
                    if (item != null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(item.uri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (item.isVideo) {
                                IconButton(
                                    onClick = {
                                        playMedia(context, item.uri, "video/*")
                                    },
                                    modifier = Modifier
                                        .size(68.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Play Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top Controls Overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(Color.DarkGray.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Camera",
                            tint = Color.White
                        )
                    }

                    val currentItem = mediaList.getOrNull(currentIndex)
                    if (currentItem != null) {
                        val dateFormat = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
                        val formattedDate = dateFormat.format(Date(currentItem.timestamp))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${currentIndex + 1} of ${mediaList.size}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { isGridView = true },
                            modifier = Modifier
                                .background(Color.DarkGray.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.GridView,
                                contentDescription = "Grid View",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Action Bar (Share, Open, Delete)
                val currentItem = mediaList.getOrNull(currentIndex)
                if (currentItem != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp, start = 20.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Photo Editor Button (Available for Photos)
                        if (!currentItem.isVideo) {
                            Button(
                                onClick = {
                                    editingItemUri = currentItem.uri
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            // Translate Photo Button
                            Button(
                                onClick = {
                                    isTranslatingPhoto = true
                                    Toast.makeText(context, "Extracting text & translating...", Toast.LENGTH_SHORT).show()
                                    coroutineScope.launch(Dispatchers.IO) {
                                        try {
                                            val bmp = ImageProcessingUtils.loadBitmapFromUri(context, currentItem.uri, maxDimension = 1920)
                                            if (bmp != null) {
                                                val res = AiService.translateImage(
                                                    bitmap = bmp,
                                                    sourceLang = Language.AUTO,
                                                    targetLang = galleryTargetLang
                                                )
                                                withContext(Dispatchers.Main) {
                                                    galleryTranslationResult = res
                                                }
                                                bmp.recycle()
                                            }
                                        } catch (e: Exception) {
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Translation failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        } finally {
                                            withContext(Dispatchers.Main) {
                                                isTranslatingPhoto = false
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E5FF).copy(alpha = 0.2f),
                                    contentColor = Color(0xFF00E5FF)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Translate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Share Button
                        IconButton(
                            onClick = {
                                shareMedia(context, currentItem.uri, if (currentItem.isVideo) "video/mp4" else "image/jpeg")
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.DarkGray.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Share",
                                tint = Color.White
                            )
                        }

                        // Open in Device Gallery
                        IconButton(
                            onClick = {
                                openMediaInDeviceGallery(context, currentItem.uri)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.DarkGray.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Collections,
                                contentDescription = "Open in Device Photos",
                                tint = Color.White
                            )
                        }

                        // Delete Button
                        IconButton(
                            onClick = {
                                onDelete(currentItem)
                                Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(Color.DarkGray.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.Red.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Photo Editor Dialog
            if (editingItemUri != null) {
                PhotoEditorDialog(
                    initialUri = editingItemUri!!,
                    onDismiss = { editingItemUri = null },
                    onSaveSuccess = { savedUri ->
                        editingItemUri = null
                        val newItem = GalleryMediaItem(
                            uri = savedUri,
                            isVideo = false,
                            timestamp = System.currentTimeMillis(),
                            name = "Edited Photo"
                        )
                        onPhotoEdited(newItem)
                    }
                )
            }

            // Photo Translation Dialog
            if (galleryTranslationResult != null) {
                TranslationResultDialog(
                    result = galleryTranslationResult!!,
                    targetLanguage = galleryTargetLang,
                    onDismiss = { galleryTranslationResult = null }
                )
            }

            // Language Picker Dialog
            if (showTargetLangPicker) {
                LanguagePickerDialog(
                    title = "Select Translation Language",
                    languages = Language.SUPPORTED_LANGUAGES,
                    selectedLanguage = galleryTargetLang,
                    onLanguageSelected = { galleryTargetLang = it },
                    onDismiss = { showTargetLangPicker = false }
                )
            }
        }
    }
}

fun openSystemGallery(context: Context) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(pickIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "No gallery app found", Toast.LENGTH_SHORT).show()
        }
    }
}

fun openMediaInDeviceGallery(context: Context, uri: Uri) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, if (uri.toString().contains("mp4") || uri.toString().contains("video")) "video/*" else "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        openSystemGallery(context)
    }
}

fun playMedia(context: Context, uri: Uri, mimeType: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to play video", Toast.LENGTH_SHORT).show()
    }
}

fun shareMedia(context: Context, uri: Uri, mimeType: String) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share via").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to share media", Toast.LENGTH_SHORT).show()
    }
}
