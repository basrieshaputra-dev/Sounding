package com.example.ui.components

import android.content.Context
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.SoundingThemeExtras
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

sealed interface CameraHardwareState {
    data object PermissionRequired : CameraHardwareState
    data object Initializing : CameraHardwareState
    data object Ready : CameraHardwareState
    data class Unavailable(val reason: String? = null) : CameraHardwareState
}

@Stable
class LiveCameraController {
    internal var imageCapture: ImageCapture? = null
    internal var boundCamera: Camera? = null

    var hardwareState by mutableStateOf<CameraHardwareState>(CameraHardwareState.Initializing)
        internal set
    var hasFlashUnit by mutableStateOf(false)
        internal set
    var torchEnabled by mutableStateOf(false)
        internal set
    var canSwitchLens by mutableStateOf(false)
        internal set
    var lensFacing by mutableIntStateOf(CameraSelector.LENS_FACING_BACK)
        internal set
    var bindAttemptKey by mutableIntStateOf(0)
        internal set

    fun toggleTorch() {
        val cam = boundCamera ?: return
        if (!hasFlashUnit) return
        val next = !torchEnabled
        torchEnabled = next
        runCatching { cam.cameraControl.enableTorch(next) }
    }

    fun switchLens() {
        if (!canSwitchLens) return
        torchEnabled = false
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
    }

    fun retryBind() {
        torchEnabled = false
        hardwareState = CameraHardwareState.Initializing
        bindAttemptKey++
    }

    fun captureToFile(
        context: Context,
        outputFile: File,
        onSaved: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture
        if (capture == null || hardwareState != CameraHardwareState.Ready) {
            onError(context.getString(R.string.photo_report_msg_camera_failed))
            return
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        capture.takePicture(
            outputOptions,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onSaved(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "CameraX capture failed", exception)
                    onError(context.getString(R.string.photo_report_msg_capture_failed))
                }
            }
        )
    }

    companion object {
        private const val TAG = "LiveCameraController"
    }
}

@Composable
fun rememberLiveCameraController(): LiveCameraController {
    return remember { LiveCameraController() }
}

/**
 * Full-bleed real CameraX preview surface with tap-to-focus, crisp vector document corner guides,
 * and a sharp vector fallback UI (never an upscaled small pixel bitmap) when permission is missing
 * or camera hardware is unavailable.
 */
@Composable
fun LiveCameraViewfinder(
    hasCameraPermission: Boolean,
    controller: LiveCameraController,
    onRequestCameraPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extras = SoundingThemeExtras.colors

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var activeProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (!hasCameraPermission) {
            controller.hardwareState = CameraHardwareState.PermissionRequired
            controller.hasFlashUnit = false
            controller.torchEnabled = false
            controller.boundCamera = null
            controller.imageCapture = null
            runCatching { activeProvider?.unbindAll() }
        } else if (controller.hardwareState is CameraHardwareState.PermissionRequired) {
            controller.retryBind()
        }
    }

    DisposableEffect(
        hasCameraPermission,
        previewViewRef,
        lifecycleOwner,
        controller.lensFacing,
        controller.bindAttemptKey
    ) {
        if (!hasCameraPermission) {
            onDispose { }
        } else {
            val previewView = previewViewRef
            if (previewView == null) {
                onDispose { }
            } else {
                var disposed = false
                controller.hardwareState = CameraHardwareState.Initializing
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val mainExecutor = ContextCompat.getMainExecutor(context)

                cameraProviderFuture.addListener(
                    {
                        if (disposed) return@addListener
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            activeProvider = provider

                            val hasBack = runCatching {
                                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                            }.getOrDefault(false)
                            val hasFront = runCatching {
                                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                            }.getOrDefault(false)

                            controller.canSwitchLens = hasBack && hasFront

                            val selector = when {
                                controller.lensFacing == CameraSelector.LENS_FACING_BACK && hasBack ->
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                controller.lensFacing == CameraSelector.LENS_FACING_FRONT && hasFront ->
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                hasBack -> {
                                    controller.lensFacing = CameraSelector.LENS_FACING_BACK
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                hasFront -> {
                                    controller.lensFacing = CameraSelector.LENS_FACING_FRONT
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                }
                                else -> null
                            }

                            if (selector == null) {
                                provider.unbindAll()
                                controller.boundCamera = null
                                controller.imageCapture = null
                                controller.hasFlashUnit = false
                                controller.hardwareState = CameraHardwareState.Unavailable()
                                return@runCatching
                            }

                            val preview = Preview.Builder().build().apply {
                                surfaceProvider = previewView.surfaceProvider
                            }
                            val imageCapture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                .build()

                            provider.unbindAll()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageCapture
                            )
                            controller.boundCamera = camera
                            controller.imageCapture = imageCapture
                            controller.hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                            if (controller.hasFlashUnit && controller.torchEnabled) {
                                camera.cameraControl.enableTorch(true)
                            }
                            controller.hardwareState = CameraHardwareState.Ready
                        }.onFailure { err ->
                            Log.e("LiveCameraViewfinder", "Failed binding CameraX preview", err)
                            controller.boundCamera = null
                            controller.imageCapture = null
                            controller.hasFlashUnit = false
                            controller.hardwareState = CameraHardwareState.Unavailable(err.localizedMessage)
                        }
                    },
                    mainExecutor
                )

                onDispose {
                    disposed = true
                    runCatching {
                        controller.boundCamera?.cameraControl?.enableTorch(false)
                    }
                    runCatching { activeProvider?.unbindAll() }
                    controller.boundCamera = null
                    controller.imageCapture = null
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extras.headerGradientStart,
                        MaterialTheme.colorScheme.scrim
                    )
                )
            )
            .testTag("live_camera_viewfinder_container")
    ) {
        if (hasCameraPermission && controller.hardwareState !is CameraHardwareState.Unavailable) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }.also { previewViewRef = it }
                },
                update = { view ->
                    if (previewViewRef !== view) {
                        previewViewRef = view
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_camera_preview_surface")
                    .pointerInput(controller.hardwareState) {
                        detectTapGestures { offset ->
                            val pv = previewViewRef ?: return@detectTapGestures
                            val cam = controller.boundCamera ?: return@detectTapGestures
                            focusTapOffset = offset
                            val meteringPoint = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(meteringPoint)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            runCatching { cam.cameraControl.startFocusAndMetering(action) }
                        }
                    }
            )

            // Crisp vector framing brackets drawn cleanly at native DPI
            if (controller.hardwareState is CameraHardwareState.Ready) {
                DocumentFramingGuideOverlay(
                    accentColor = extras.onlineIndicatorDot,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Animated tap-to-focus ring
            val tapPos = focusTapOffset
            AnimatedVisibility(
                visible = tapPos != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (tapPos != null) {
                    val ringRadiusPx = with(LocalDensity.current) { 30.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (tapPos.x - ringRadiusPx).roundToInt(),
                                    (tapPos.y - ringRadiusPx).roundToInt()
                                )
                            }
                            .size(60.dp)
                            .background(Color.Transparent, CircleShape)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = extras.onlineIndicatorDot,
                                radius = size.minDimension / 2f - 2.dp.toPx(),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Clean, razor-sharp vector states for Initializing / PermissionRequired / Unavailable
        when (controller.hardwareState) {
            CameraHardwareState.Initializing -> {
                if (hasCameraPermission) {
                    CameraInitializingOverlay(modifier = Modifier.fillMaxSize())
                }
            }
            CameraHardwareState.PermissionRequired -> {
                CameraFallbackPanel(
                    isPermissionMode = true,
                    onPrimaryAction = onRequestCameraPermission,
                    onPickFromGallery = onPickFromGallery,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is CameraHardwareState.Unavailable -> {
                CameraFallbackPanel(
                    isPermissionMode = false,
                    onPrimaryAction = { controller.retryBind() },
                    onPickFromGallery = onPickFromGallery,
                    modifier = Modifier.fillMaxSize()
                )
            }
            CameraHardwareState.Ready -> Unit
        }
    }
}

@Composable
private fun DocumentFramingGuideOverlay(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val horizontalMargin = size.width * 0.08f
        val topMargin = size.height * 0.16f
        val bottomMargin = size.height * 0.24f
        val left = horizontalMargin
        val right = size.width - horizontalMargin
        val top = topMargin
        val bottom = (size.height - bottomMargin).coerceAtLeast(top + 80f)
        val cornerLen = (size.minDimension * 0.075f).coerceIn(28f, 64f)
        val strokePx = 3.dp.toPx()

        // Top-left corner
        drawLine(accentColor, Offset(left, top), Offset(left + cornerLen, top), strokePx, StrokeCap.Round)
        drawLine(accentColor, Offset(left, top), Offset(left, top + cornerLen), strokePx, StrokeCap.Round)
        // Top-right corner
        drawLine(accentColor, Offset(right, top), Offset(right - cornerLen, top), strokePx, StrokeCap.Round)
        drawLine(accentColor, Offset(right, top), Offset(right, top + cornerLen), strokePx, StrokeCap.Round)
        // Bottom-left corner
        drawLine(accentColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokePx, StrokeCap.Round)
        drawLine(accentColor, Offset(left, bottom), Offset(left, bottom - cornerLen), strokePx, StrokeCap.Round)
        // Bottom-right corner
        drawLine(accentColor, Offset(right, bottom), Offset(right - cornerLen, bottom), strokePx, StrokeCap.Round)
        drawLine(accentColor, Offset(right, bottom), Offset(right, bottom - cornerLen), strokePx, StrokeCap.Round)
    }
}

@Composable
private fun CameraInitializingOverlay(modifier: Modifier = Modifier) {
    val extras = SoundingThemeExtras.colors
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extras.headerGradientStart,
                        extras.headerGradientEnd
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            CircularProgressIndicator(
                color = extras.onlineIndicatorDot,
                strokeWidth = 3.dp
            )
            Text(
                text = stringResource(R.string.photo_camera_initializing),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CameraFallbackPanel(
    isPermissionMode: Boolean,
    onPrimaryAction: () -> Unit,
    onPickFromGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extras.headerGradientStart,
                        extras.headerGradientEnd
                    )
                )
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle crisp vector framing lines behind the fallback card
        DocumentFramingGuideOverlay(
            accentColor = extras.onlineIndicatorDot.copy(alpha = 0.25f),
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag(if (isPermissionMode) "camera_permission_fallback_card" else "camera_unavailable_fallback_card"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, extras.cardBorder),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = if (isPermissionMode) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        extras.warningSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isPermissionMode) extras.sagePrimary.copy(alpha = 0.4f) else extras.warningBorder
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPermissionMode) Icons.Filled.CameraAlt else Icons.Filled.NoPhotography,
                            contentDescription = null,
                            tint = if (isPermissionMode) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                extras.warningText
                            },
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (isPermissionMode) R.string.photo_report_camera_permission_title
                        else R.string.photo_camera_unavailable_title
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(
                        if (isPermissionMode) R.string.photo_report_camera_permission_desc
                        else R.string.photo_camera_unavailable_desc
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag(if (isPermissionMode) "photo_capture_grant_camera_button" else "photo_capture_retry_camera_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isPermissionMode) Icons.Filled.CameraAlt else Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (isPermissionMode) R.string.photo_report_action_grant_camera
                            else R.string.photo_camera_action_retry
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onPickFromGallery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("photo_capture_pick_gallery_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.photo_report_action_pick_gallery),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
