package com.example.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.AppCheckInitializer
import com.example.data.photoreport.PhotoImageCompressor
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoReportOcrWorker
import com.example.data.photoreport.PhotoReportStore
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.data.photoreport.QuickCheckItem
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.PhotoShiftReportJpgGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Periksa Cepat" screen:
 * - Shows ONLY flagged/uncertain/crossed-out/auto-filled items (never clutters with clear rows).
 * - Zero QWERTY keyboard: uses large (>= 56dp) quick-select choice buttons & a custom numeric keypad.
 * - Renders 1080px JPG with "DRAF – belum diverifikasi" watermark until operator taps "Semua Benar".
 * - Shares JPG via existing FileProvider + ACTION_SEND image/jpeg.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoReportQuickCheckScreen(
    record: PhotoShiftReportRecord,
    onShareJpgFile: (File) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val extras = SoundingThemeExtras.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val quickItems = remember(record) { record.extractQuickCheckItems() }
    var editingItem by remember { mutableStateOf<QuickCheckItem?>(null) }
    var isRenderingJpg by remember { mutableStateOf(false) }
    var jpgPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showFullScreenJpg by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (showFullScreenJpg) {
            showFullScreenJpg = false
        } else if (editingItem != null) {
            editingItem = null
        } else {
            onClose()
        }
    }

    // Load preview bitmap whenever jpgPath or updatedAt changes
    LaunchedEffect(record.jpgPath, record.updatedAtEpochMs) {
        val path = record.jpgPath
        if (path.isNotBlank() && File(path).exists()) {
            jpgPreviewBitmap = withContext(Dispatchers.IO) {
                PhotoImageCompressor.decodeSafePreviewBitmap(path, maxWidth = 1080)
            }
        } else {
            jpgPreviewBitmap = null
        }
    }

    fun showToast(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun applyEditAndRegenerate(item: QuickCheckItem, newValue: String) {
        scope.launch {
            isRenderingJpg = true
            val updated = withContext(Dispatchers.IO) {
                val edited = record.applyQuickCheckEdit(item, newValue)
                val jpgFile = PhotoShiftReportJpgGenerator.renderAndSave(
                    context = context,
                    record = edited,
                    showDraftWatermark = !edited.isVerified
                )
                PhotoReportStore.upsertRecord(
                    context = context,
                    record = edited.copy(jpgPath = jpgFile.absolutePath)
                )
            }
            isRenderingJpg = false
            editingItem = null
            if (updated.jpgPath.isNotBlank()) {
                showToast(context.getString(R.string.quick_check_msg_updated))
            }
        }
    }

    fun markAllCorrectAndRemoveWatermark() {
        scope.launch {
            isRenderingJpg = true
            withContext(Dispatchers.IO) {
                val verifiedRecord = record.copy(
                    isVerified = true,
                    status = PhotoReportJobStatus.VERIFIED.name,
                    header = record.header.copy(
                        resolvedFields = listOf("hari", "tanggal", "shift", "operatorName")
                    ),
                    stockAwalRows = record.stockAwalRows.map { it.copy(isResolved = true) },
                    activityRows = record.activityRows.map { it.copy(isResolved = true) },
                    stockAkhirRows = record.stockAkhirRows.map { it.copy(isResolved = true) },
                    notes = record.notes.map { it.copy(isResolved = true) }
                )
                val cleanJpg = PhotoShiftReportJpgGenerator.renderAndSave(
                    context = context,
                    record = verifiedRecord,
                    showDraftWatermark = false
                )
                PhotoReportStore.upsertRecord(
                    context = context,
                    record = verifiedRecord.copy(jpgPath = cleanJpg.absolutePath)
                )
            }
            isRenderingJpg = false
            showToast(context.getString(R.string.quick_check_msg_verified))
        }
    }

    fun shareCurrentJpg() {
        scope.launch {
            val fileToShare = withContext(Dispatchers.IO) {
                val existing = record.jpgPath.takeIf { it.isNotBlank() }?.let { File(it) }
                if (existing != null && existing.exists() && existing.length() > 0L) {
                    existing
                } else {
                    val generated = PhotoShiftReportJpgGenerator.renderAndSave(
                        context = context,
                        record = record,
                        showDraftWatermark = !record.isVerified
                    )
                    PhotoReportStore.upsertRecord(
                        context = context,
                        record = record.copy(jpgPath = generated.absolutePath)
                    )
                    generated
                }
            }
            onShareJpgFile(fileToShare)
        }
    }

    fun retryOcr() {
        val requeued = PhotoReportStore.upsertRecord(
            context,
            record.copy(
                status = PhotoReportJobStatus.QUEUED_OFFLINE.name,
                errorMessage = ""
            )
        )
        PhotoReportOcrWorker.enqueue(context, requeued.id)
        showToast(context.getString(R.string.quick_check_msg_requeued))
    }

    val status = record.jobStatus
    val isReady = status == PhotoReportJobStatus.READY_DRAFT || status == PhotoReportJobStatus.VERIFIED

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("photo_report_quick_check_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                        onClick = onClose,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("quick_check_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_photo_report_back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quick_check_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        val metaLine = listOf(record.header.hari, record.header.tanggal, record.header.shift)
                            .filter { it.isNotBlank() }
                            .joinToString(" • ")
                            .ifBlank { record.sectionId }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.headerSubtitleAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (record.isVerified) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            extras.warningSurface
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = if (record.isVerified) {
                                stringResource(R.string.quick_check_badge_verified)
                            } else {
                                "DRAF"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (record.isVerified) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                extras.warningText
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (isReady) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extras.cardBorder),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!record.isVerified) {
                            Button(
                                onClick = ::markAllCorrectAndRemoveWatermark,
                                enabled = !isRenderingJpg,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .heightIn(min = 60.dp)
                                    .testTag("quick_check_all_correct_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.quick_check_action_all_correct),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = ::shareCurrentJpg,
                            enabled = !isRenderingJpg,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .testTag("quick_check_share_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (record.isVerified) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = if (record.isVerified) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.quick_check_action_share),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                ),
                                maxLines = 1
                            )
                        }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (status) {
                    PhotoReportJobStatus.QUEUED_OFFLINE -> {
                        item(key = "status_offline") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = extras.warningSurface,
                                border = BorderStroke(1.5.dp, extras.warningBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        tint = extras.warningText,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.quick_check_status_queued),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = extras.warningText
                                    )
                                    Text(
                                        text = stringResource(R.string.photo_report_msg_queued_offline),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    PhotoReportJobStatus.PROCESSING -> {
                        item(key = "status_processing") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, extras.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = stringResource(R.string.quick_check_status_processing),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Sedang membaca lembar laporan apa adanya… Anda boleh menutup layar ini; notifikasi \"Laporan siap\" akan muncul saat selesai.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    PhotoReportJobStatus.FAILED -> {
                        item(key = "status_failed") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = stringResource(R.string.quick_check_status_failed),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (record.errorMessage.isNotBlank()) {
                                        Text(
                                            text = record.errorMessage,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    val isAppCheckRelated = record.errorMessage.contains("App Check", ignoreCase = true) ||
                                        record.errorMessage.contains("debug token", ignoreCase = true) ||
                                        record.errorMessage.contains("SHA", ignoreCase = true) ||
                                        record.errorMessage.contains("403", ignoreCase = true)
                                    if (isAppCheckRelated) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quick_check_app_check_guidance"),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                            border = BorderStroke(1.dp, extras.warningBorder)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.photo_report_error_app_check_tip),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }

                                        if (BuildConfig.DEBUG) {
                                            var displayedDebugToken by remember(record.id) {
                                                mutableStateOf<String?>(null)
                                            }
                                            val clipLabel = stringResource(R.string.photo_report_debug_token_clip_label)
                                            val copiedMessage = stringResource(R.string.photo_report_debug_token_copied)
                                            val missingMessage = stringResource(R.string.photo_report_debug_token_missing)

                                            OutlinedButton(
                                                onClick = {
                                                    val token = AppCheckInitializer.readDebugToken(context)
                                                    if (token != null) {
                                                        displayedDebugToken = token
                                                        runCatching {
                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            val clip = ClipData.newPlainText(clipLabel, token).apply {
                                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                                    description.extras = PersistableBundle().apply {
                                                                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                                                    }
                                                                }
                                                            }
                                                            clipboard?.setPrimaryClip(clip)
                                                        }
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(
                                                                message = copiedMessage,
                                                                duration = SnackbarDuration.Short
                                                            )
                                                        }
                                                    } else {
                                                        displayedDebugToken = null
                                                        scope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(
                                                                message = missingMessage,
                                                                duration = SnackbarDuration.Long
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                                    .testTag("quick_check_copy_debug_token_button"),
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.surface,
                                                    contentColor = MaterialTheme.colorScheme.onSurface
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.photo_report_action_copy_debug_token),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                )
                                            }

                                            val tokenToShow = displayedDebugToken
                                            if (tokenToShow != null) {
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("quick_check_debug_token_card"),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.photo_report_debug_token_label),
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        SelectionContainer {
                                                            Text(
                                                                text = tokenToShow,
                                                                style = MonoTypography.detailValue.copy(
                                                                    fontSize = 14.sp,
                                                                    lineHeight = 20.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.testTag("quick_check_debug_token_text")
                                                            )
                                                        }
                                                        Text(
                                                            text = stringResource(R.string.photo_report_debug_token_register_hint),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = ::retryOcr,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .testTag("quick_check_retry_button"),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.quick_check_action_retry),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    PhotoReportJobStatus.READY_DRAFT,
                    PhotoReportJobStatus.VERIFIED -> {
                        if (record.isPlaceholderSample) {
                            item(key = "placeholder_ocr_notice") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_check_placeholder_notice"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(22.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.quick_check_placeholder_notice_title),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = stringResource(R.string.quick_check_placeholder_notice),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Watermark notice banner until verified
                        if (!record.isVerified) {
                            item(key = "draft_watermark_banner") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = extras.warningSurface,
                                    border = BorderStroke(1.5.dp, extras.warningBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = extras.warningText,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.quick_check_badge_draft),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = extras.warningText
                                            )
                                            Text(
                                                text = "JPG masih bertanda air DRAF sampai Anda menekan Semua Benar.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Flagged items ONLY (or All Clear banner)
                        if (quickItems.isEmpty()) {
                            item(key = "all_clear_card") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = stringResource(R.string.quick_check_all_clear_title),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = stringResource(R.string.quick_check_all_clear_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "pending_header") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.quick_check_pending_count, quickItems.size),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = stringResource(R.string.quick_check_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(items = quickItems, key = { it.key }) { item ->
                                QuickCheckFlaggedCard(
                                    item = item,
                                    onTapEdit = { editingItem = item },
                                    onQuickAccept = { accepted -> applyEditAndRegenerate(item, accepted) }
                                )
                            }
                        }

                        // 1080px JPG Preview Card
                        item(key = "jpg_preview_card") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, extras.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.quick_check_action_view_jpg),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isRenderingJpg) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.5.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    val bmp = jpgPreviewBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = stringResource(R.string.cd_photo_report_preview),
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { showFullScreenJpg = true }
                                                .testTag("quick_check_jpg_preview_image")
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

    // No-Keyboard Quick Editor Bottom Sheet (Large >= 56dp choices + Custom Numeric Keypad)
    val activeItem = editingItem
    if (activeItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingItem = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            NoKeyboardQuickCheckEditor(
                item = activeItem,
                onSaveValue = { newVal -> applyEditAndRegenerate(activeItem, newVal) },
                onDismiss = { editingItem = null }
            )
        }
    }

    // Full-screen JPG inspector dialog
    if (showFullScreenJpg && jpgPreviewBitmap != null) {
        Dialog(
            onDismissRequest = { showFullScreenJpg = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.quick_check_action_view_jpg),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(
                            onClick = { showFullScreenJpg = false },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Image(
                            bitmap = jpgPreviewBitmap!!.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_photo_report_preview),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCheckFlaggedCard(
    item: QuickCheckItem,
    onTapEdit: () -> Unit,
    onQuickAccept: (String) -> Unit
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_check_item_${item.key}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, extras.warningBorder)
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
                    color = extras.warningSurface
                ) {
                    Text(
                        text = item.sectionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = extras.warningText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = item.fieldLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Current value highlight box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTapEdit),
                shape = RoundedCornerShape(14.dp),
                color = extras.innerContainer,
                border = BorderStroke(1.dp, extras.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.currentValue.ifBlank { "[?]" },
                        style = MonoTypography.subMetric.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "UBAH",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Reasons list
            item.reasons.forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = extras.warningText
                )
            }

            if (item.contextSummary.isNotBlank()) {
                Text(
                    text = item.contextSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 1-tap >= 56dp quick action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTapEdit,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "Ubah Angka",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                val cleanKeep = item.currentValue.replace("[?]", "").trim()
                if (cleanKeep.isNotEmpty()) {
                    Button(
                        onClick = { onQuickAccept(cleanKeep) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quick_check_action_keep_as_is),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }

            if (item.suggestedValue.isNotBlank()) {
                OutlinedButton(
                    onClick = { onQuickAccept(item.suggestedValue) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_check_suggested_prev_label, item.suggestedValue),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (item.originalStruckText.isNotBlank()) {
                OutlinedButton(
                    onClick = { onQuickAccept(item.originalStruckText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_check_original_struck_label, item.originalStruckText),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Custom No-Keyboard Quick Editor: strictly uses large >= 56dp choice buttons and a custom numeric keypad.
 * Never opens Android soft QWERTY keyboard.
 */
@Composable
private fun NoKeyboardQuickCheckEditor(
    item: QuickCheckItem,
    onSaveValue: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    var draftText by remember(item.key) {
        mutableStateOf(item.currentValue.replace("[?]", "").trim())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "${item.sectionLabel} • ${item.fieldLabel}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface
        )

        // Read-only large monospace display (NO TextField -> NO QWERTY keyboard!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            shape = RoundedCornerShape(16.dp),
            color = extras.innerContainer,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = draftText.ifEmpty { "—" },
                    style = MonoTypography.subMetric.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (draftText.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { draftText = "" },
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Text("Hapus", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Quick-select choices (candidates, presets, struck-out text, previous shift value)
        val allChoices = remember(item) {
            buildList {
                if (item.suggestedValue.isNotBlank()) add(item.suggestedValue)
                if (item.originalStruckText.isNotBlank()) add(item.originalStruckText)
                addAll(item.quickChoices)
            }.distinct()
        }

        if (allChoices.isNotEmpty()) {
            Text(
                text = stringResource(R.string.quick_check_keypad_label),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allChoices.forEach { choice ->
                    OutlinedButton(
                        onClick = { draftText = choice },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .testTag("quick_choice_$choice"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = choice,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Custom Large High-Contrast Numeric Keypad (all buttons >= 58dp)
        val keypadRows = listOf(
            listOf("1", "2", "3", "BACKSPACE"),
            listOf("4", "5", "6", ":"),
            listOf("7", "8", "9", "."),
            listOf("-", "0", " ", "CONFIRM")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keypadRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowKeys.forEach { key ->
                        when (key) {
                            "BACKSPACE" -> {
                                OutlinedButton(
                                    onClick = {
                                        if (draftText.isNotEmpty()) {
                                            draftText = draftText.dropLast(1)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 58.dp)
                                        .testTag("keypad_backspace"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = stringResource(R.string.cd_keypad_backspace),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            "CONFIRM" -> {
                                Button(
                                    onClick = {
                                        if (draftText.isNotBlank()) {
                                            onSaveValue(draftText)
                                        }
                                    },
                                    enabled = draftText.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 58.dp)
                                        .testTag("keypad_confirm"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.cd_keypad_confirm),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            else -> {
                                val label = if (key == " ") "Spasi" else key
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 58.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { draftText += key }
                                        .testTag("keypad_key_$label"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = extras.innerContainer,
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MonoTypography.subMetric.copy(
                                                fontSize = if (key == " ") 14.sp else 22.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            Button(
                onClick = {
                    if (draftText.isNotBlank()) onSaveValue(draftText)
                },
                enabled = draftText.isNotBlank(),
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 56.dp)
                    .testTag("quick_check_editor_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.quick_check_action_confirm_value),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}
