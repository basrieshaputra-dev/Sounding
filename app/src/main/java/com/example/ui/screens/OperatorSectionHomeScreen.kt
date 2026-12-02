package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OperatorSection
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import kotlinx.coroutines.launch

@Composable
fun OperatorSectionHomeScreen(
    activeAccountName: String,
    selectedSection: OperatorSection,
    isDarkTheme: Boolean,
    isOnlineRealtime: Boolean,
    photoReports: List<PhotoShiftReportRecord> = emptyList(),
    onToggleTheme: () -> Unit,
    onOpenDisplaySettings: () -> Unit = {},
    onOpenPhotoReportCamera: () -> Unit = {},
    onOpenLatestReadyPhotoReport: (PhotoShiftReportRecord) -> Unit = {},
    onSelectAvailableSection: (OperatorSection) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val underDevMessage = stringResource(R.string.msg_section_under_development)
    val extras = SoundingThemeExtras.colors
    val density = SoundingThemeExtras.display.layoutDensity
    val readyPhotoReports = remember(photoReports) {
        photoReports.filter {
            it.jobStatus == PhotoReportJobStatus.READY_DRAFT || it.jobStatus == PhotoReportJobStatus.VERIFIED
        }
    }
    val queuedPhotoCount = remember(photoReports) {
        photoReports.count {
            it.jobStatus == PhotoReportJobStatus.QUEUED_OFFLINE || it.jobStatus == PhotoReportJobStatus.PROCESSING
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("operator_section_home_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            OperatorHomeHeader(
                activeAccountName = activeAccountName,
                isDarkTheme = isDarkTheme,
                isOnlineRealtime = isOnlineRealtime,
                onToggleTheme = onToggleTheme,
                onOpenDisplaySettings = onOpenDisplaySettings
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("operator_section_grid"),
                contentPadding = PaddingValues(
                    horizontal = density.screenHorizontalPaddingDp.dp,
                    vertical = (density.screenVerticalPaddingDp + 4).dp
                ),
                horizontalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenPhotoReportCamera,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .testTag("home_photo_report_cta"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extras.sagePrimary,
                                contentColor = extras.onSagePrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = if (extras.isDark) 0.dp else 3.dp
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.photo_report_home_cta),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = stringResource(R.string.photo_report_home_cta_sub),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.onSagePrimary.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (readyPhotoReports.isNotEmpty() || queuedPhotoCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (readyPhotoReports.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onOpenLatestReadyPhotoReport(readyPhotoReports.first()) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .testTag("home_photo_report_ready_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, extras.sagePrimary),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = extras.sageContainer,
                                            contentColor = extras.onSageContainer
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FactCheck,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.photo_report_home_ready_badge,
                                                readyPhotoReports.size
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (queuedPhotoCount > 0) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = extras.warningSurface,
                                        border = BorderStroke(1.2.dp, extras.warningBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.photo_report_home_queued_badge,
                                                    queuedPhotoCount
                                                ),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = extras.warningText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.section_home_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("section_home_heading")
                            )
                            Text(
                                text = stringResource(R.string.section_home_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(
                    items = OperatorSection.entries,
                    key = { it.id }
                ) { section ->
                    OperatorSectionCard(
                        section = section,
                        isLastSelected = section == selectedSection,
                        onClick = {
                            if (section.isAvailable) {
                                onSelectAvailableSection(section)
                            } else {
                                scope.launch {
                                    runCatching {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = underDevMessage,
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OperatorHomeHeader(
    activeAccountName: String,
    isDarkTheme: Boolean,
    isOnlineRealtime: Boolean,
    onToggleTheme: () -> Unit,
    onOpenDisplaySettings: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            extras.headerGradientStart,
            extras.headerGradientMid,
            extras.headerGradientEnd
        )
    )
    val toggleCd = stringResource(
        if (isDarkTheme) R.string.cd_switch_to_light else R.string.cd_switch_to_dark
    )
    val settingsCd = stringResource(R.string.cd_open_display_settings)
    val logoCd = stringResource(R.string.cd_company_logo)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = if (isDarkTheme) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("section_home_logo_badge"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_etxt_foreground),
                            contentDescription = logoCd,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_header_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 20.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("section_home_header_title")
                        )

                        if (activeAccountName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.testTag("section_home_user_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = activeAccountName,
                                        style = MonoTypography.badge.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_header_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.45.sp
                        ),
                        color = extras.headerSubtitleAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val statusBg = if (isOnlineRealtime) {
                        extras.emeraldAccent.copy(alpha = 0.22f)
                    } else {
                        extras.amberAccent.copy(alpha = 0.24f)
                    }
                    val statusBorder = if (isOnlineRealtime) {
                        extras.emeraldAccent.copy(alpha = 0.65f)
                    } else {
                        extras.amberAccent.copy(alpha = 0.65f)
                    }
                    val dotColor = if (isOnlineRealtime) extras.onlineIndicatorDot else extras.amberAccent

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBg,
                        border = BorderStroke(1.dp, statusBorder),
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .testTag("section_home_connection_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Icon(
                                imageVector = if (isOnlineRealtime) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (isOnlineRealtime) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isOnlineRealtime) R.string.status_online_header else R.string.status_offline_local
                                ),
                                style = MonoTypography.badge.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val pillShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable(
                                role = Role.Switch,
                                onClick = onToggleTheme
                            )
                            .semantics { contentDescription = toggleCd }
                            .testTag("section_home_theme_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = pillShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onOpenDisplaySettings
                            )
                            .semantics { contentDescription = settingsCd }
                            .testTag("section_home_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = pillShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperatorSectionCard(
    section: OperatorSection,
    isLastSelected: Boolean,
    onClick: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val isAvailable = section.isAvailable

    val cardBg = if (isAvailable) extras.sectionActiveBg else extras.sectionInactiveBg
    val cardBorder = if (isAvailable) extras.sectionActiveBorder else extras.sectionInactiveBorder
    val badgeBg = if (isAvailable) extras.sectionActiveBadgeBg else extras.sectionInactiveBadgeBg
    val badgeText = if (isAvailable) extras.sectionActiveBadgeText else extras.sectionInactiveBadgeText
    val iconBg = if (isAvailable) extras.sectionActiveIconBg else extras.sectionInactiveIconBg
    val iconTint = if (isAvailable) extras.sectionActiveIconTint else extras.sectionInactiveIconTint

    val badgeLabel = stringResource(
        if (isAvailable) R.string.section_badge_active else R.string.section_badge_coming_soon
    )
    val subtextLabel = stringResource(
        if (isAvailable) R.string.section_subtext_available else R.string.section_subtext_development
    )
    val cardCd = stringResource(
        if (isAvailable) R.string.cd_section_card_available else R.string.cd_section_card_unavailable,
        section.label
    )

    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 138.dp)
            .clip(cardShape)
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = cardCd }
            .testTag("section_card_${section.id.lowercase()}"),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(
            width = if (isAvailable && isLastSelected) 1.5.dp else 1.dp,
            color = cardBorder
        ),
        shadowElevation = if (isAvailable && !extras.isDark) 1.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(13.dp),
                    color = iconBg
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val customIconRes = section.iconRes
                        if (customIconRes != null) {
                            Icon(
                                painter = painterResource(id = customIconRes),
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(23.dp)
                            )
                        } else {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = badgeText,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp
                    ),
                    color = if (isAvailable) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("section_card_title_${section.id.lowercase()}")
                )
                Text(
                    text = subtextLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isAvailable) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (isAvailable) {
                        badgeText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
