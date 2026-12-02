package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AccentColorScheme
import com.example.data.local.AppTextScale
import com.example.data.local.AppThemeMode
import com.example.data.local.DisplaySettingsState
import com.example.data.local.JpgReportFontSize
import com.example.data.local.LayoutDensity
import com.example.data.local.NavGradientSpeed
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun DisplaySettingsScreen(
    settings: DisplaySettingsState,
    onUpdateSettings: ((DisplaySettingsState) -> DisplaySettingsState) -> Unit,
    onResetToDefaults: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val extras = SoundingThemeExtras.colors
    val density = settings.layoutDensity
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }
    val resetDoneMessage = stringResource(R.string.display_reset_done_msg)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("display_settings_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            DisplaySettingsTopBar(onClose = onClose)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = density.screenHorizontalPaddingDp.dp,
                    vertical = density.screenVerticalPaddingDp.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(density.sectionSpacingDp.dp)
            ) {
                // Live Preview Card (Pratinjau Tampilan)
                DisplayLivePreviewCard(settings = settings)

                // A. Tema & Warna
                SettingsSectionCard(
                    icon = Icons.Default.Palette,
                    title = stringResource(R.string.display_section_theme_title),
                    testTag = "settings_section_theme"
                ) {
                    // Mode Tema (3-segment: Sistem, Terang, Gelap)
                    SettingBlockHeader(
                        title = stringResource(R.string.display_theme_mode_label),
                        subtitle = stringResource(R.string.display_theme_mode_desc)
                    )
                    SegmentedOptionRow(
                        options = listOf(
                            AppThemeMode.SYSTEM to stringResource(R.string.display_theme_system),
                            AppThemeMode.LIGHT to stringResource(R.string.display_theme_light),
                            AppThemeMode.DARK to stringResource(R.string.display_theme_dark)
                        ),
                        selected = settings.themeMode,
                        onSelect = { mode ->
                            onUpdateSettings { it.copy(themeMode = mode) }
                        },
                        tagPrefix = "setting_theme_mode"
                    )

                    HorizontalDivider(color = extras.cardBorder)

                    // Skema Warna Aksen
                    SettingBlockHeader(
                        title = stringResource(R.string.display_accent_label)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_emerald_title),
                            description = stringResource(R.string.display_accent_emerald_desc),
                            swatches = listOf(Color(0xFF123C35), Color(0xFF167A60), Color(0xFFD6B978)),
                            selected = settings.accentScheme == AccentColorScheme.EMERALD_LUXURY,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.EMERALD_LUXURY) }
                            },
                            testTag = "setting_accent_emerald"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_high_contrast_title),
                            description = stringResource(R.string.display_accent_high_contrast_desc),
                            swatches = listOf(Color(0xFF061B17), Color(0xFF0B5D47), Color(0xFF66FFD2)),
                            selected = settings.accentScheme == AccentColorScheme.HIGH_CONTRAST_FIELD,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.HIGH_CONTRAST_FIELD) }
                            },
                            testTag = "setting_accent_high_contrast"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_dim_night_title),
                            description = stringResource(R.string.display_accent_dim_night_desc),
                            swatches = listOf(Color(0xFF0E1514), Color(0xFF3CB592), Color(0xFFC0A76E)),
                            selected = settings.accentScheme == AccentColorScheme.DIM_NIGHT_SHIFT,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.DIM_NIGHT_SHIFT) }
                            },
                            testTag = "setting_accent_dim_night"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_royal_sapphire_title),
                            description = stringResource(R.string.display_accent_royal_sapphire_desc),
                            swatches = listOf(Color(0xFF0F2342), Color(0xFF1D56A8), Color(0xFFCBD5E1)),
                            selected = settings.accentScheme == AccentColorScheme.ROYAL_SAPPHIRE_PLATINUM,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.ROYAL_SAPPHIRE_PLATINUM) }
                            },
                            testTag = "setting_accent_royal_sapphire"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_obsidian_gold_title),
                            description = stringResource(R.string.display_accent_obsidian_gold_desc),
                            swatches = listOf(Color(0xFF141414), Color(0xFFC69749), Color(0xFFF3D078)),
                            selected = settings.accentScheme == AccentColorScheme.OBSIDIAN_GOLD,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.OBSIDIAN_GOLD) }
                            },
                            testTag = "setting_accent_obsidian_gold"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_burgundy_velvet_title),
                            description = stringResource(R.string.display_accent_burgundy_velvet_desc),
                            swatches = listOf(Color(0xFF3B1222), Color(0xFF8C2D4F), Color(0xFFE6A49C)),
                            selected = settings.accentScheme == AccentColorScheme.BURGUNDY_VELVET_ROSE_GOLD,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.BURGUNDY_VELVET_ROSE_GOLD) }
                            },
                            testTag = "setting_accent_burgundy_velvet"
                        )
                        AccentSchemeOptionCard(
                            title = stringResource(R.string.display_accent_imperial_jade_title),
                            description = stringResource(R.string.display_accent_imperial_jade_desc),
                            swatches = listOf(Color(0xFF1A3636), Color(0xFF366863), Color(0xFFC89D66)),
                            selected = settings.accentScheme == AccentColorScheme.IMPERIAL_JADE_BRONZE,
                            onClick = {
                                onUpdateSettings { it.copy(accentScheme = AccentColorScheme.IMPERIAL_JADE_BRONZE) }
                            },
                            testTag = "setting_accent_imperial_jade"
                        )
                    }

                    HorizontalDivider(color = extras.cardBorder)

                    // Animasi Gradasi Menu + Kecepatan
                    SettingSwitchRow(
                        title = stringResource(R.string.display_nav_gradient_title),
                        subtitle = stringResource(R.string.display_nav_gradient_desc),
                        checked = settings.navGradientEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(navGradientEnabled = enabled) }
                        },
                        testTag = "setting_nav_gradient_switch"
                    )

                    if (settings.navGradientEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.display_nav_speed_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedOptionRow(
                                options = listOf(
                                    NavGradientSpeed.SLOW to stringResource(R.string.display_nav_speed_slow),
                                    NavGradientSpeed.NORMAL to stringResource(R.string.display_nav_speed_normal),
                                    NavGradientSpeed.STATIC to stringResource(R.string.display_nav_speed_static)
                                ),
                                selected = settings.navGradientSpeed,
                                onSelect = { speed ->
                                    onUpdateSettings { it.copy(navGradientSpeed = speed) }
                                },
                                tagPrefix = "setting_nav_speed"
                            )
                        }
                    }
                }

                // B. Ukuran Teks & Angka
                SettingsSectionCard(
                    icon = Icons.Default.FormatSize,
                    title = stringResource(R.string.display_section_text_title),
                    testTag = "settings_section_text"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingBlockHeader(
                            title = stringResource(R.string.display_text_scale_label),
                            subtitle = stringResource(R.string.display_text_scale_desc),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.sageContainer
                        ) {
                            Text(
                                text = settings.textScale.percentLabel,
                                style = MonoTypography.badge.copy(fontWeight = FontWeight.ExtraBold),
                                color = extras.onSageContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Slider(
                        value = settings.textScale.ordinal.toFloat(),
                        onValueChange = { raw ->
                            val picked = AppTextScale.fromIndex(raw.roundToInt())
                            if (picked != settings.textScale) {
                                onUpdateSettings { it.copy(textScale = picked) }
                            }
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = extras.sagePrimary,
                            activeTrackColor = extras.sagePrimary,
                            inactiveTrackColor = extras.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_text_scale_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val scaleLabels = listOf(
                            AppTextScale.SMALL to stringResource(R.string.display_text_scale_small),
                            AppTextScale.NORMAL to stringResource(R.string.display_text_scale_normal),
                            AppTextScale.LARGE to stringResource(R.string.display_text_scale_large),
                            AppTextScale.EXTRA_LARGE to stringResource(R.string.display_text_scale_xlarge)
                        )
                        scaleLabels.forEach { (scaleOption, label) ->
                            val isSelected = settings.textScale == scaleOption
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.RadioButton) {
                                        onUpdateSettings { it.copy(textScale = scaleOption) }
                                    }
                                    .testTag("setting_text_scale_${scaleOption.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) extras.sagePrimary else extras.innerContainer,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) extras.sagePrimary else extras.cardBorder
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = if (isSelected) extras.onSagePrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = extras.cardBorder)

                    SettingSwitchRow(
                        title = stringResource(R.string.display_bold_numbers_title),
                        subtitle = stringResource(R.string.display_bold_numbers_desc),
                        checked = settings.boldPrimaryNumbers,
                        onCheckedChange = { bold ->
                            onUpdateSettings { it.copy(boldPrimaryNumbers = bold) }
                        },
                        testTag = "setting_bold_numbers_switch"
                    )
                }

                // C. Tata Letak Layar Operasional
                SettingsSectionCard(
                    icon = Icons.Default.GridView,
                    title = stringResource(R.string.display_section_layout_title),
                    testTag = "settings_section_layout"
                ) {
                    SettingBlockHeader(
                        title = stringResource(R.string.display_density_label)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DensityOptionCard(
                            title = stringResource(R.string.display_density_comfortable),
                            subtitle = stringResource(R.string.display_density_comfortable_desc),
                            selected = settings.layoutDensity == LayoutDensity.COMFORTABLE,
                            onClick = {
                                onUpdateSettings { it.copy(layoutDensity = LayoutDensity.COMFORTABLE) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setting_density_comfortable")
                        )
                        DensityOptionCard(
                            title = stringResource(R.string.display_density_compact),
                            subtitle = stringResource(R.string.display_density_compact_desc),
                            selected = settings.layoutDensity == LayoutDensity.COMPACT,
                            onClick = {
                                onUpdateSettings { it.copy(layoutDensity = LayoutDensity.COMPACT) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("setting_density_compact")
                        )
                    }

                    HorizontalDivider(color = extras.cardBorder)

                    SettingSwitchRow(
                        title = stringResource(R.string.display_show_tank_title),
                        subtitle = stringResource(R.string.display_show_tank_desc),
                        checked = settings.showTankVisual,
                        onCheckedChange = { show ->
                            onUpdateSettings { it.copy(showTankVisual = show) }
                        },
                        testTag = "setting_show_tank_switch"
                    )

                    HorizontalDivider(color = extras.cardBorder)

                    SettingSwitchRow(
                        title = stringResource(R.string.display_show_temp_chips_title),
                        subtitle = stringResource(R.string.display_show_temp_chips_desc),
                        checked = settings.showQuickTempChips,
                        onCheckedChange = { show ->
                            onUpdateSettings { it.copy(showQuickTempChips = show) }
                        },
                        testTag = "setting_show_temp_chips_switch"
                    )
                }

                // D. Pengaturan Tampilan Ekspor Laporan JPG
                SettingsSectionCard(
                    icon = Icons.Default.Image,
                    title = stringResource(R.string.display_section_jpg_title),
                    testTag = "settings_section_jpg"
                ) {
                    SettingBlockHeader(
                        title = stringResource(R.string.display_jpg_font_label),
                        subtitle = stringResource(R.string.display_jpg_font_desc)
                    )
                    SegmentedOptionRow(
                        options = listOf(
                            JpgReportFontSize.STANDARD to stringResource(R.string.display_jpg_font_standard),
                            JpgReportFontSize.LARGE to stringResource(R.string.display_jpg_font_large)
                        ),
                        selected = settings.jpgFontSize,
                        onSelect = { fontSize ->
                            onUpdateSettings { it.copy(jpgFontSize = fontSize) }
                        },
                        tagPrefix = "setting_jpg_font"
                    )

                    HorizontalDivider(color = extras.cardBorder)

                    SettingSwitchRow(
                        title = stringResource(R.string.display_jpg_logo_title),
                        subtitle = stringResource(R.string.display_jpg_logo_desc),
                        checked = settings.showJpgLogoAndIdentity,
                        onCheckedChange = { show ->
                            onUpdateSettings { it.copy(showJpgLogoAndIdentity = show) }
                        },
                        testTag = "setting_jpg_logo_switch"
                    )
                }

                // E. Reset ke Pengaturan Awal
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("setting_reset_defaults_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.display_reset_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.display_reset_dialog_title),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.display_reset_dialog_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetToDefaults()
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = resetDoneMessage,
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("setting_reset_confirm_button")
                ) {
                    Text(text = stringResource(R.string.display_reset_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("setting_reset_cancel_button")
                ) {
                    Text(text = stringResource(R.string.display_reset_dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun DisplaySettingsTopBar(onClose: () -> Unit) {
    val extras = SoundingThemeExtras.colors
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            extras.headerGradientStart,
            extras.headerGradientMid,
            extras.headerGradientEnd
        )
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = if (extras.isDark) 0.dp else 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("display_settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_display_settings_back),
                    tint = Color.White
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.display_settings_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.display_settings_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.headerSubtitleAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DisplayLivePreviewCard(settings: DisplaySettingsState) {
    val extras = SoundingThemeExtras.colors
    val density = settings.layoutDensity
    val heroStyle = MonoTypography.scaledStyle(
        base = MonoTypography.heroMetric.copy(fontSize = 18.sp, lineHeight = 23.sp),
        scale = settings.textScale.scaleFactor,
        emphasizeBold = settings.boldPrimaryNumbers,
        maxScale = 1.18f
    )
    val subStyle = MonoTypography.scaledStyle(
        base = MonoTypography.detailValue,
        scale = settings.textScale.scaleFactor,
        emphasizeBold = settings.boldPrimaryNumbers,
        maxScale = 1.18f
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("display_live_preview_card"),
        shape = RoundedCornerShape(20.dp),
        color = extras.resultSurface,
        border = BorderStroke(1.2.dp, extras.resultBorder),
        shadowElevation = if (extras.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(density.cardPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = extras.sagePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.display_preview_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.sageContainer
                ) {
                    Text(
                        text = "${stringResource(R.string.display_preview_live_badge)} • ${settings.textScale.percentLabel}",
                        style = MonoTypography.badge.copy(fontWeight = FontWeight.Bold),
                        color = extras.onSageContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Mini Sounding Result Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(density.cardPaddingDp.dp),
                    verticalArrangement = Arrangement.spacedBy(if (density == LayoutDensity.COMPACT) 6.dp else 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.display_preview_tank_sample),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (settings.showTankVisual) R.string.display_preview_tank_visual_on
                                else R.string.display_preview_tank_visual_off
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = extras.innerContainer,
                            border = BorderStroke(
                                width = if (settings.boldPrimaryNumbers) 1.4.dp else 1.dp,
                                color = if (settings.boldPrimaryNumbers) extras.sagePrimary.copy(alpha = 0.55f) else extras.cardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.metric_stock_kg),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "20.140 kg",
                                    style = heroStyle,
                                    color = if (settings.boldPrimaryNumbers) MaterialTheme.colorScheme.onSurface else extras.metricValueInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = extras.innerContainer,
                            border = BorderStroke(
                                width = if (settings.boldPrimaryNumbers) 1.4.dp else 1.dp,
                                color = if (settings.boldPrimaryNumbers) extras.sagePrimary.copy(alpha = 0.55f) else extras.cardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.diagram_label_corrected_vol),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "22.845,10 L",
                                    style = heroStyle,
                                    color = if (settings.boldPrimaryNumbers) MaterialTheme.colorScheme.onSurface else extras.metricValueInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "High Level: 452,40 cm",
                            style = subStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "20,14 MT",
                            style = subStyle,
                            color = extras.amberTextReadable
                        )
                    }

                    if (settings.showQuickTempChips) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("45°", "50°", "55°", "60°").forEachIndexed { idx, chip ->
                                val active = idx == 1
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) extras.amberAccent else extras.innerContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) extras.amberAccent else extras.cardBorder
                                    )
                                ) {
                                    Text(
                                        text = chip,
                                        style = MonoTypography.badge.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (active) extras.onAmberAccent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Mini Nav Pill Style Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.display_preview_nav_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .height(14.dp)
                        .width(76.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            if (settings.navGradientEnabled) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            extras.emeraldAccent,
                                            extras.tealAccent,
                                            extras.amberAccent,
                                            extras.headerSubtitleAccent
                                        )
                                    )
                                )
                            } else {
                                Modifier.background(extras.sagePrimary)
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val density = SoundingThemeExtras.display.layoutDensity

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extras.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (extras.isDark) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(density.cardPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extras.sageContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = extras.onSageContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingBlockHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = extras.innerContainer,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, (value, label) ->
                val isSelected = value == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.RadioButton) { onSelect(value) }
                        .testTag("${tagPrefix}_$idx"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) extras.sagePrimary else Color.Transparent
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) extras.onSagePrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentSchemeOptionCard(
    title: String,
    description: String,
    swatches: List<Color>,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) extras.sageContainer else extras.innerContainer,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) extras.sagePrimary else extras.cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                shape = CircleShape
                            )
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (selected) extras.onSageContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = extras.sagePrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun DensityOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) extras.sageContainer else extras.innerContainer,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) extras.sagePrimary else extras.cardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) extras.onSageContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val extras = SoundingThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = extras.onSagePrimary,
                checkedTrackColor = extras.sagePrimary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
