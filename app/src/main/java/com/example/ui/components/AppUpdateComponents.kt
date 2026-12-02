package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppUpdateStatus
import com.example.ui.AppUpdateUiState
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.AppUpdateChecker
import com.example.util.GitHubReleaseInfo

@Composable
fun UpdateAvailableBanner(
    currentVersionLabel: String,
    release: GitHubReleaseInfo,
    onOpenDetails: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("update_available_banner"),
        shape = RoundedCornerShape(16.dp),
        color = extras.resultSurface,
        border = BorderStroke(1.2.dp, extras.leafAccent),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(extras.sagePrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = extras.onSagePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_banner_title, release.displayVersion),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.update_banner_subtitle, currentVersionLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = extras.sagePrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenDetails)
                    .testTag("update_banner_action_button")
            ) {
                Text(
                    text = stringResource(R.string.update_banner_action_view),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = extras.onSagePrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("update_banner_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_dismiss_update_banner),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    currentVersionLabel: String,
    release: GitHubReleaseInfo,
    onDownloadApk: (GitHubReleaseInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val notesText = release.body.trim().ifEmpty {
        stringResource(R.string.update_release_notes_fallback)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(extras.leafContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.NewReleases,
                    contentDescription = null,
                    tint = extras.leafAccentReadable,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.leafContainer,
                    border = BorderStroke(1.dp, extras.leafAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(
                            R.string.update_dialog_version_transition,
                            currentVersionLabel,
                            release.displayVersion
                        ),
                        style = MonoTypography.badge.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = extras.onLeafContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.update_dialog_release_notes_label),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = extras.elevatedSurface,
                    border = BorderStroke(1.dp, extras.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = notesText,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("update_dialog_release_notes")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDownloadApk(release) },
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("update_dialog_download_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extras.sagePrimary,
                    contentColor = extras.onSagePrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.update_action_download_apk),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_dialog_dismiss_button"),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(
                    text = stringResource(R.string.update_action_later),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    )
}

@Composable
fun AboutAppUpdateCard(
    updateState: AppUpdateUiState,
    installedVersionLabel: String,
    onCheckForUpdate: () -> Unit,
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val extras = SoundingThemeExtras.colors
    val release = updateState.availableRelease
    val resolvedVersion = installedVersionLabel.ifBlank { updateState.currentVersionLabel }
    val repoPath = "${AppUpdateChecker.GITHUB_OWNER}/${AppUpdateChecker.GITHUB_REPO}"

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (embedded) Modifier.testTag("about_update_card") else Modifier.padding(14.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Header Row: Title + Installed Version Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(17.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (updateState.hasUpdate) extras.leafAccentReadable else extras.interactiveAccent)
                    )
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = if (updateState.hasUpdate) extras.leafAccentReadable else extras.interactiveAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = stringResource(R.string.about_section_update),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.innerContainer,
                    border = BorderStroke(1.dp, extras.cardBorder)
                ) {
                    Text(
                        text = resolvedVersion,
                        style = MonoTypography.badge.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Repo + Check Update button side-by-side in a tight inner container
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(13.dp),
                color = extras.innerContainer,
                border = BorderStroke(1.dp, extras.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.about_update_repo_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = repoPath,
                            style = MonoTypography.badge.copy(fontSize = 11.5.sp),
                            color = extras.interactiveAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        enabled = !updateState.isChecking,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("about_check_update_button"),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, extras.sagePrimary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = extras.sagePrimary
                        )
                    ) {
                        if (updateState.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = extras.interactiveAccent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.update_action_checking),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.update_action_check_now),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Compact live status strip
            val statusText = when (updateState.status) {
                AppUpdateStatus.IDLE -> stringResource(R.string.about_update_status_idle)
                AppUpdateStatus.CHECKING -> stringResource(R.string.about_update_status_checking)
                AppUpdateStatus.UP_TO_DATE -> stringResource(
                    R.string.about_update_status_up_to_date,
                    updateState.latestTagSeen.ifBlank { updateState.currentVersionLabel }
                )
                AppUpdateStatus.UPDATE_AVAILABLE -> stringResource(
                    R.string.about_update_status_available,
                    release?.displayVersion ?: "-"
                )
                AppUpdateStatus.OFFLINE_OR_TIMEOUT -> stringResource(R.string.about_update_status_offline)
                AppUpdateStatus.RATE_LIMITED -> stringResource(R.string.about_update_status_rate_limited)
                AppUpdateStatus.NO_RELEASES_YET -> stringResource(R.string.about_update_status_no_release)
                AppUpdateStatus.ERROR -> stringResource(R.string.about_update_status_error)
            }

            val statusContainerColor = when (updateState.status) {
                AppUpdateStatus.UPDATE_AVAILABLE, AppUpdateStatus.UP_TO_DATE -> extras.leafContainer
                AppUpdateStatus.OFFLINE_OR_TIMEOUT, AppUpdateStatus.RATE_LIMITED, AppUpdateStatus.ERROR -> extras.warningSurface
                else -> extras.elevatedSurface
            }
            val statusBorderColor = when (updateState.status) {
                AppUpdateStatus.UPDATE_AVAILABLE, AppUpdateStatus.UP_TO_DATE -> extras.leafAccent.copy(alpha = 0.45f)
                AppUpdateStatus.OFFLINE_OR_TIMEOUT, AppUpdateStatus.RATE_LIMITED, AppUpdateStatus.ERROR -> extras.warningBorder
                else -> extras.cardBorder
            }
            val statusTextColor = when (updateState.status) {
                AppUpdateStatus.UPDATE_AVAILABLE, AppUpdateStatus.UP_TO_DATE -> extras.onLeafContainer
                AppUpdateStatus.OFFLINE_OR_TIMEOUT, AppUpdateStatus.RATE_LIMITED, AppUpdateStatus.ERROR -> extras.warningText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_update_status_box"),
                shape = RoundedCornerShape(10.dp),
                color = statusContainerColor,
                border = BorderStroke(1.dp, statusBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val statusIcon = when (updateState.status) {
                        AppUpdateStatus.UPDATE_AVAILABLE -> Icons.Filled.NewReleases
                        AppUpdateStatus.UP_TO_DATE -> Icons.Filled.CheckCircle
                        AppUpdateStatus.OFFLINE_OR_TIMEOUT, AppUpdateStatus.RATE_LIMITED, AppUpdateStatus.ERROR -> Icons.Filled.CloudOff
                        else -> Icons.Filled.SystemUpdate
                    }
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusTextColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp
                        ),
                        color = statusTextColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (release != null && updateState.hasUpdate) {
                Button(
                    onClick = { onDownloadUpdate(release) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("about_download_update_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.sagePrimary,
                        contentColor = extras.onSagePrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.update_action_download_apk),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (embedded) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("about_update_card"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = if (extras.isDark || updateState.hasUpdate) {
                BorderStroke(
                    width = 1.dp,
                    color = if (updateState.hasUpdate) extras.sagePrimary else extras.cardBorder
                )
            } else null,
            shadowElevation = if (extras.isDark) 0.dp else 1.5.dp
        ) {
            content()
        }
    }
}
