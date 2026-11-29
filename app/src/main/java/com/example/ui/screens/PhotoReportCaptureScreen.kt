package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.OperatorSection
import com.example.data.photoreport.PhotoImageCompressor
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoReportNotifier
import com.example.data.photoreport.PhotoReportOcrWorker
import com.example.data.photoreport.PhotoReportStore
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.ui.components.CameraHardwareState
import com.example.ui.components.LiveCameraViewfinder
import com.example.ui.components.rememberLiveCameraController
import com.example.ui.theme.SoundingThemeExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * 1-tap embedded CameraX capture flow for "Foto Laporan Serah Terima Shift" supporting 1-2 sequential pages.
 * Displays the real device camera preview (with crisp vector fallback when permission is missing or
 * camera hardware is unavailable) — zero small upscaled mock images.
 */
@Composable
fun PhotoReportCaptureScreen(
    activeSectionId: String,
    autoLaunchCamera: Boolean = true,
    onJobQueued: (recordId: String, isOnlineNow: Boolean) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val extras = SoundingThemeExtras.colors
    val scope = rememberCoroutineScope()
    val cameraController = rememberLiveCameraController()

    val jobId = remember { "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}" }
    var capturedPages by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeCapturePageIndex by remember { mutableIntStateOf(1) }
    var showCameraViewfinder by remember { mutableStateOf(true) }
    var isCapturing by remember { mutableStateOf(false) }
    var isCompressing by remember { mutableStateOf(false) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var didAutoRequestPermission by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Best-effort notification opt-in */ }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            errorMessage = null
            cameraController.retryBind()
        }
    }

    // Zero-permission Android Photo Picker fallback (max 2 pages)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 2)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isCompressing = true
            errorMessage = null
            val compressedPaths = withContext(Dispatchers.IO) {
                uris.take(2).mapIndexedNotNull { idx, uri ->
                    PhotoImageCompressor.compressUriToPage(context, uri, jobId, idx + 1)?.absolutePath
                }
            }
            isCompressing = false
            if (compressedPaths.isNotEmpty()) {
                capturedPages.forEach { oldPath ->
                    if (oldPath !in compressedPaths) runCatching { File(oldPath).delete() }
                }
                capturedPages = compressedPaths
                showCameraViewfinder = false
            } else {
                errorMessage = context.getString(R.string.photo_report_msg_capture_failed)
            }
        }
    }

    LaunchedEffect(autoLaunchCamera) {
        if (autoLaunchCamera && !didAutoRequestPermission && !hasCameraPermission) {
            didAutoRequestPermission = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(showShutterFlash) {
        if (showShutterFlash) {
            delay(130L)
            showShutterFlash = false
        }
    }

    fun cleanupAndClose() {
        if (isCapturing || isCompressing) return
        capturedPages.forEach { path -> runCatching { File(path).delete() } }
        onClose()
    }

    fun handleBackAction() {
        if (isCapturing || isCompressing) return
        if (showCameraViewfinder && capturedPages.isNotEmpty()) {
            showCameraViewfinder = false
        } else {
            cleanupAndClose()
        }
    }

    BackHandler(enabled = !isCapturing && !isCompressing) {
        handleBackAction()
    }

    fun openGalleryPicker() {
        if (isCapturing || isCompressing) return
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    fun triggerLiveCapture() {
        if (isCapturing || isCompressing) return
        if (cameraController.hardwareState !is CameraHardwareState.Ready) return

        val pageIdx = activeCapturePageIndex.coerceIn(1, 2)
        val tempFile = PhotoImageCompressor.createTempCaptureFile(context, pageIdx)
        isCapturing = true
        showShutterFlash = true
        errorMessage = null

        cameraController.captureToFile(
            context = context,
            outputFile = tempFile,
            onSaved = { savedFile ->
                scope.launch {
                    isCapturing = false
                    isCompressing = true
                    val compressed = withContext(Dispatchers.IO) {
                        val out = PhotoImageCompressor.compressFileToPage(context, savedFile, jobId, pageIdx)
                        runCatching { savedFile.delete() }
                        out
                    }
                    isCompressing = false
                    if (compressed != null) {
                        capturedPages = if (pageIdx == 1 && capturedPages.isNotEmpty()) {
                            listOf(compressed.absolutePath) + capturedPages.drop(1)
                        } else if (pageIdx == 2 && capturedPages.size >= 2) {
                            listOf(capturedPages.first(), compressed.absolutePath)
                        } else {
                            (capturedPages + compressed.absolutePath).take(2)
                        }
                        showCameraViewfinder = false
                    } else {
                        errorMessage = context.getString(R.string.photo_report_msg_capture_failed)
                    }
                }
            },
            onError = { message ->
                runCatching { tempFile.delete() }
                isCapturing = false
                errorMessage = message
            }
        )
    }

    fun submitForBackgroundOcr() {
        if (capturedPages.isEmpty() || isCompressing || isCapturing) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PhotoReportNotifier.hasNotificationPermission(context)
        ) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val onlineNow = isNetworkConnectedNow(context)
        val newRecord = PhotoShiftReportRecord(
            id = jobId,
            sectionId = OperatorSection.normalizeId(activeSectionId),
            createdAtEpochMs = System.currentTimeMillis(),
            updatedAtEpochMs = System.currentTimeMillis(),
            status = if (onlineNow) {
                PhotoReportJobStatus.PROCESSING.name
            } else {
                PhotoReportJobStatus.QUEUED_OFFLINE.name
            },
            photoPaths = capturedPages
        )
        PhotoReportStore.upsertRecord(context, newRecord)
        PhotoReportNotifier.ensureChannel(context)
        PhotoReportOcrWorker.enqueue(context, jobId)
        onJobQueued(jobId, onlineNow)
    }

    if (showCameraViewfinder) {
        // Full-bleed real CameraX viewfinder mode
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .testTag("photo_report_capture_screen")
        ) {
            LiveCameraViewfinder(
                hasCameraPermission = hasCameraPermission,
                controller = cameraController,
                onRequestCameraPermission = {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onPickFromGallery = ::openGalleryPicker,
                modifier = Modifier.fillMaxSize()
            )

            // Crisp shutter feedback flash
            AnimatedVisibility(
                visible = showShutterFlash,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f))
                )
            }

            // Top translucent emerald header with safe status bar insets
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                extras.headerGradientStart.copy(alpha = 0.92f),
                                extras.headerGradientStart.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = ::handleBackAction,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("photo_capture_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_photo_report_back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_report_capture_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stringResource(R.string.photo_report_page_badge, activeCapturePageIndex)} • ${OperatorSection.fromId(activeSectionId).label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = extras.headerSubtitleAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (cameraController.hasFlashUnit && cameraController.hardwareState is CameraHardwareState.Ready) {
                        IconButton(
                            onClick = { cameraController.toggleTorch() },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("photo_capture_flash_button")
                        ) {
                            Icon(
                                imageVector = if (cameraController.torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = stringResource(R.string.cd_camera_toggle_flash),
                                tint = if (cameraController.torchEnabled) {
                                    extras.amberAccent
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            )
                        }
                    }

                    if (cameraController.canSwitchLens && cameraController.hardwareState is CameraHardwareState.Ready) {
                        IconButton(
                            onClick = { cameraController.switchLens() },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("photo_capture_switch_lens_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = stringResource(R.string.cd_camera_switch_lens),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Compressing / saving overlay
            if (isCapturing || isCompressing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extras.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.photo_camera_capturing),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Bottom translucent emerald control dock (shown when camera is Ready or Initializing)
            if (cameraController.hardwareState is CameraHardwareState.Ready) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    extras.headerGradientStart.copy(alpha = 0.78f),
                                    extras.headerGradientStart.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extras.headerGradientStart.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, extras.onlineIndicatorDot.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(R.string.photo_camera_guide_hint),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Gallery picker (>= 56dp)
                        OutlinedButton(
                            onClick = ::openGalleryPicker,
                            enabled = !isCapturing && !isCompressing,
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .widthIn(min = 96.dp)
                                .testTag("photo_capture_pick_gallery_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = extras.headerGradientStart.copy(alpha = 0.6f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.photo_report_action_pick_gallery),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }

                        // Large tactile 76dp shutter button
                        val shutterCd = stringResource(R.string.cd_camera_shutter, activeCapturePageIndex)
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(extras.headerGradientStart.copy(alpha = 0.5f))
                                .border(4.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                                .semantics { contentDescription = shutterCd }
                                .clickable(
                                    enabled = !isCapturing && !isCompressing,
                                    role = Role.Button,
                                    onClick = ::triggerLiveCapture
                                )
                                .testTag("photo_capture_shutter_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary)
                            )
                        }

                        // Right slot: Review pages if at least 1 captured, else balanced spacer
                        if (capturedPages.isNotEmpty()) {
                            Button(
                                onClick = { showCameraViewfinder = false },
                                enabled = !isCapturing && !isCompressing,
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .widthIn(min = 96.dp)
                                    .testTag("photo_capture_review_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extras.onlineIndicatorDot,
                                    contentColor = extras.headerGradientStart
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.photo_camera_action_review, capturedPages.size),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(96.dp))
                        }
                    }
                }
            }
        }
        return
    }

    // Review Mode: inspect 1-2 captured pages, add Page 2, retake via real camera, or submit for OCR
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("photo_report_capture_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = extras.headerGradientStart,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = ::cleanupAndClose,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("photo_capture_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_photo_report_back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_report_capture_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = OperatorSection.fromId(activeSectionId).label,
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.headerSubtitleAccent
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                capturedPages.forEachIndexed { index, path ->
                    CapturedPagePreviewCard(
                        pageNumber = index + 1,
                        filePath = path,
                        onRetake = {
                            activeCapturePageIndex = index + 1
                            showCameraViewfinder = true
                        },
                        onRemove = {
                            runCatching { File(path).delete() }
                            val remaining = capturedPages.filterNot { it == path }
                            capturedPages = remaining
                            if (remaining.isEmpty()) {
                                activeCapturePageIndex = 1
                                showCameraViewfinder = true
                            }
                        }
                    )
                }

                if (capturedPages.size < 2) {
                    OutlinedButton(
                        onClick = {
                            activeCapturePageIndex = 2
                            showCameraViewfinder = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("photo_capture_add_page2_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.photo_report_action_add_page2),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Button(
                    onClick = ::submitForBackgroundOcr,
                    enabled = capturedPages.isNotEmpty() && !isCompressing && !isCapturing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("photo_capture_process_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.photo_report_action_process),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                    )
                }

                OutlinedButton(
                    onClick = ::cleanupAndClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("photo_capture_cancel_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.photo_report_action_cancel),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CapturedPagePreviewCard(
    pageNumber: Int,
    filePath: String,
    onRetake: () -> Unit,
    onRemove: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    var previewBitmap by remember(filePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(filePath) {
        previewBitmap = withContext(Dispatchers.IO) {
            PhotoImageCompressor.decodeSafePreviewBitmap(filePath, maxWidth = 1080)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.photo_report_page_badge, pageNumber),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val bmp = previewBitmap
            if (bmp != null) {
                val aspect = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.62f, 1.6f)
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_photo_report_page_thumb, pageNumber),
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(14.dp))
                        .background(extras.innerContainer)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(extras.innerContainer),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            OutlinedButton(
                onClick = onRetake,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("photo_capture_retake_page_$pageNumber"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.photo_report_action_retake),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

private fun isNetworkConnectedNow(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
