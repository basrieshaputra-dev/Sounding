package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.SoundingFormatters

/**
 * Displays saved Foto Laporan Serah Terima Shift drafts (tagged by sectionId) inside the Draft tab.
 * All action buttons enforce >= 56dp touch height with high contrast.
 */
@Composable
fun PhotoReportDraftSection(
    sectionLabel: String,
    records: List<PhotoShiftReportRecord>,
    onOpenCamera: () -> Unit,
    onOpenQuickCheck: (String) -> Unit,
    onShareJpg: (PhotoShiftReportRecord) -> Unit,
    onRetry: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("draft_photo_reports_section"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.cardBorder),
        shadowElevation = if (extras.isDark) 0.dp else 2.dp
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.quick_check_section_draft_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.quick_check_section_draft_subtitle, sectionLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onOpenCamera,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag("draft_photo_report_camera_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.photo_report_home_cta),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (records.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = extras.innerContainer
                ) {
                    Text(
                        text = "Belum ada draft Foto Laporan untuk bagian $sectionLabel. Ketuk Foto Laporan untuk memotret lembar serah terima shift.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                records.forEach { record ->
                    PhotoReportDraftRowCard(
                        record = record,
                        onOpenQuickCheck = { onOpenQuickCheck(record.id) },
                        onShareJpg = { onShareJpg(record) },
                        onRetry = { onRetry(record.id) },
                        onDelete = { onDelete(record.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoReportDraftRowCard(
    record: PhotoShiftReportRecord,
    onOpenQuickCheck: () -> Unit,
    onShareJpg: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val status = record.jobStatus
    val pendingCount = remember(record) { record.extractQuickCheckItems().size }

    val titleLine = listOf(record.header.hari, record.header.tanggal, record.header.shift)
        .filter { it.isNotBlank() }
        .joinToString(" • ")
        .ifBlank { SoundingFormatters.formatDisplayDateTime(record.createdAtEpochMs) }

    val statusText = when (status) {
        PhotoReportJobStatus.QUEUED_OFFLINE -> stringResource(R.string.quick_check_status_queued)
        PhotoReportJobStatus.PROCESSING -> stringResource(R.string.quick_check_status_processing)
        PhotoReportJobStatus.READY_DRAFT -> {
            if (pendingCount > 0) stringResource(R.string.quick_check_status_ready_draft, pendingCount)
            else stringResource(R.string.quick_check_status_ready_clean)
        }
        PhotoReportJobStatus.VERIFIED -> stringResource(R.string.quick_check_status_verified)
        PhotoReportJobStatus.FAILED -> "DRAF • ${stringResource(R.string.quick_check_status_failed)}"
    }

    val badgeBg = when (status) {
        PhotoReportJobStatus.VERIFIED -> MaterialTheme.colorScheme.primaryContainer
        PhotoReportJobStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        else -> extras.warningSurface
    }
    val badgeInk = when (status) {
        PhotoReportJobStatus.VERIFIED -> MaterialTheme.colorScheme.onPrimaryContainer
        PhotoReportJobStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
        else -> extras.warningText
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_draft_row_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        color = extras.innerContainer,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = titleLine,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            when (status) {
                                PhotoReportJobStatus.PROCESSING -> CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = badgeInk
                                )
                                PhotoReportJobStatus.QUEUED_OFFLINE -> Icon(
                                    Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = badgeInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                PhotoReportJobStatus.VERIFIED -> Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = badgeInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                PhotoReportJobStatus.FAILED -> Icon(
                                    Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = badgeInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                PhotoReportJobStatus.READY_DRAFT -> Icon(
                                    Icons.Filled.FactCheck,
                                    contentDescription = null,
                                    tint = badgeInk,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeInk
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_photo_report_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (status == PhotoReportJobStatus.FAILED && record.errorMessage.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = record.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status == PhotoReportJobStatus.FAILED) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quick_check_action_retry),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    Button(
                        onClick = onOpenQuickCheck,
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (record.isVerified) R.string.quick_check_action_open_verified else R.string.quick_check_action_open
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }

                    if (status == PhotoReportJobStatus.READY_DRAFT || status == PhotoReportJobStatus.VERIFIED) {
                        OutlinedButton(
                            onClick = onShareJpg,
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 56.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.quick_check_action_share),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
