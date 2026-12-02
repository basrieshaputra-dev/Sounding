package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.data.CalibrationEngine
import com.example.data.model.SoundingCalculation
import com.example.ui.SoundingUiState
import com.example.ui.components.ProductPickerBottomSheet
import com.example.ui.components.QuickProductShortcutRow
import com.example.ui.components.QuickTankShortcutGrid
import com.example.ui.components.TankPickerBottomSheet
import com.example.ui.components.VerticalCylinderTankDiagram
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.SoundingFormatters
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    uiState: SoundingUiState,
    onSelectTank: (Int) -> Unit,
    onSelectProduct: (String) -> Unit,
    onToggleFavoriteProduct: (String) -> Unit,
    onSoundingChanged: (String) -> Unit,
    onBottomSoundingChanged: (String) -> Unit = {},
    onTempChanged: (String) -> Unit,
    onDiagramStockKgChanged: (String) -> Unit,
    onDiagramStockKgEditDone: () -> Unit,
    onManualKgChanged: (String) -> Unit,
    onManualNoteChanged: (String) -> Unit,
    onResetInput: () -> Unit,
    onSaveHistory: () -> Unit,
    onCopyWhatsApp: (SoundingCalculation) -> Unit,
    onShareWhatsApp: (SoundingCalculation) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTankPicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val extras = SoundingThemeExtras.colors
    val display = SoundingThemeExtras.display
    val density = display.layoutDensity

    var contentRootTopInRoot by remember { mutableFloatStateOf(0f) }
    var diagramTopInRoot by remember { mutableFloatStateOf(Float.NaN) }
    var resultSectionTopInRoot by remember { mutableFloatStateOf(Float.NaN) }
    var isSoundingFieldFocused by remember { mutableStateOf(false) }
    var isBottomFieldFocused by remember { mutableStateOf(false) }
    var isTempFieldFocused by remember { mutableStateOf(false) }
    var isBelowTableStockFocused by remember { mutableStateOf(false) }
    var wasBelowTableStockFocused by remember { mutableStateOf(false) }
    var pendingAutoScroll by remember { mutableStateOf(false) }
    var autoScrollRequestId by remember { mutableIntStateOf(0) }

    val isCalibratedResultReady = uiState.calculation != null && !uiState.calculation.isManualKg
    LaunchedEffect(uiState.calculation == null) {
        if (uiState.calculation == null) {
            isBelowTableStockFocused = false
            wasBelowTableStockFocused = false
        }
    }
    var wasCalibratedResultReady by remember { mutableStateOf(isCalibratedResultReady) }

    // Trigger one-shot auto-scroll only when calculation status transitions from incomplete -> ready
    LaunchedEffect(isCalibratedResultReady) {
        if (isCalibratedResultReady && !wasCalibratedResultReady) {
            pendingAutoScroll = true
        } else if (!isCalibratedResultReady) {
            pendingAutoScroll = false
            diagramTopInRoot = Float.NaN
            resultSectionTopInRoot = Float.NaN
        }
        wasCalibratedResultReady = isCalibratedResultReady
    }

    // Never fight manual user scrolling
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress && pendingAutoScroll) {
            pendingAutoScroll = false
        }
    }

    // Dispatch immediately on chip/picker completion, or after a short typing pause if text field stays focused
    LaunchedEffect(
        pendingAutoScroll,
        isTempFieldFocused,
        isSoundingFieldFocused,
        isBottomFieldFocused,
        uiState.tempInput,
        uiState.soundingInput,
        uiState.bottomSoundingInput
    ) {
        if (!pendingAutoScroll) return@LaunchedEffect
        if (isTempFieldFocused || isSoundingFieldFocused || isBottomFieldFocused) {
            delay(950L)
        }
        if (pendingAutoScroll && !scrollState.isScrollInProgress) {
            pendingAutoScroll = false
            autoScrollRequestId += 1
        }
    }

    // Dismiss keyboard and smoothly scroll to Diagram Tangki Silinder
    LaunchedEffect(autoScrollRequestId) {
        if (autoScrollRequestId == 0) return@LaunchedEffect
        focusManager.clearFocus(force = true)
        keyboardController?.hide()

        delay(140L)
        var lastMax = -1
        var stableTicks = 0
        for (tick in 0 until 14) {
            if (scrollState.isScrollInProgress) return@LaunchedEffect
            val anchorY = if (!diagramTopInRoot.isNaN()) diagramTopInRoot else resultSectionTopInRoot
            val targetY = if (!anchorY.isNaN()) {
                (anchorY - contentRootTopInRoot).roundToInt().coerceAtLeast(0)
            } else {
                -1
            }
            val currentMax = scrollState.maxValue
            if (targetY >= 0 && currentMax >= targetY) {
                break
            }
            if (targetY >= 0 && currentMax == lastMax) {
                stableTicks += 1
                if (stableTicks >= 3) break
            } else {
                stableTicks = 0
                lastMax = currentMax
            }
            delay(30L)
        }

        if (scrollState.isScrollInProgress) return@LaunchedEffect
        val finalAnchorY = if (!diagramTopInRoot.isNaN()) diagramTopInRoot else resultSectionTopInRoot
        if (!finalAnchorY.isNaN()) {
            val targetScrollPx = (finalAnchorY - contentRootTopInRoot)
                .roundToInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(
                value = targetScrollPx,
                animationSpec = tween(durationMillis = 420)
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val outerTopPadding = 4.dp
        val outerBottomPadding = 4.dp
        val outerHorizontalPadding = (density.screenHorizontalPaddingDp - 4).coerceAtLeast(10).dp
        val usableViewportHeight = (viewportHeight - outerTopPadding - outerBottomPadding).coerceAtLeast(360.dp)

        val blockGap = when {
            viewportHeight < 540.dp -> 6.dp
            viewportHeight < 640.dp -> 8.dp
            else -> 10.dp
        }
        val tankMetaGap = 4.dp
        val productGap = 4.dp
        val soundingGap = 6.dp

        val productChipHeight = when {
            viewportHeight < 540.dp -> 42.dp
            viewportHeight < 620.dp -> 45.dp
            else -> 48.dp
        }
        val productSelectorHeight = when {
            viewportHeight < 540.dp -> 44.dp
            viewportHeight < 620.dp -> 46.dp
            else -> 48.dp
        }
        val bottomZeroHeight = when {
            viewportHeight < 540.dp -> 44.dp
            viewportHeight < 620.dp -> 46.dp
            else -> 48.dp
        }
        val tempChipHeight = when {
            viewportHeight < 540.dp -> 38.dp
            viewportHeight < 620.dp -> 40.dp
            else -> 42.dp
        }
        val tankRowGap = when {
            viewportHeight < 540.dp -> 4.dp
            viewportHeight < 640.dp -> 5.dp
            else -> 6.dp
        }

        val targetCardMinHeight = usableViewportHeight.coerceAtMost(740.dp)
        val hasBottomRow = uiState.supportsBottomZeroMode || display.showQuickTempChips
        val bottomRowEstimatedDp = when {
            uiState.supportsBottomZeroMode -> bottomZeroHeight.value
            display.showQuickTempChips -> tempChipHeight.value
            else -> 0f
        }
        val bottomRowWithGapDp = if (hasBottomRow) soundingGap.value + bottomRowEstimatedDp else 0f
        val fontScaleExtraDp = ((display.textScale.scaleFactor - 1f).coerceAtLeast(0f)) * 28f

        val estimatedFixedContentDp = 16f + // card top (8) + bottom (8) padding
            (22f + tankMetaGap.value) + // slim tank meta line + gap
            (blockGap.value * 2f) + // gaps between Tank, Product, and Sounding/Temp blocks
            (16f + productGap.value * 2f + productChipHeight.value + productSelectorHeight.value) +
            (64f + bottomRowWithGapDp) +
            (tankRowGap.value * 5f + 2f) +
            fontScaleExtraDp

        val minTankChipHeight = if (viewportHeight < 540.dp) 36f else 40f
        val tankChipHeight = ((targetCardMinHeight.value - estimatedFixedContentDp) / 6f)
            .coerceIn(minTankChipHeight, 62f).dp
        val sectionGap = (density.sectionSpacingDp - 4).coerceAtLeast(8).dp
        val remainingEmptyCardMinHeight = (usableViewportHeight - targetCardMinHeight - sectionGap)
            .coerceAtLeast(160.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                start = outerHorizontalPadding,
                end = outerHorizontalPadding,
                top = outerTopPadding,
                bottom = outerBottomPadding
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .heightIn(min = usableViewportHeight)
                .onGloballyPositioned { coords ->
                    contentRootTopInRoot = coords.positionInRoot().y
                },
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // Input Parameters Card (Warm Off-White / Charcoal surface with soft depth)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!uiState.isManualTankSelected) {
                            Modifier.heightIn(min = targetCardMinHeight)
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extras.cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = if (extras.isDark) 0.dp else 2.dp)
            ) {
                val cardHorizontalPadding = (density.cardPaddingDp - 2).coerceAtLeast(10).dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!uiState.isManualTankSelected) {
                                Modifier.heightIn(min = targetCardMinHeight)
                            } else {
                                Modifier
                            }
                        )
                        .padding(
                            start = cardHorizontalPadding,
                            end = cardHorizontalPadding,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(blockGap)
                ) {
                    val parsedCurrentTemp = remember(uiState.tempInput) {
                        CalibrationEngine.parseDecimalInput(uiState.tempInput)
                    }
                    val tank = uiState.selectedTank

                    // Single slim active tank meta line (Meja, Ref, Kap) + optional Reset chip directly above 12-tank grid
                    Column(verticalArrangement = Arrangement.spacedBy(tankMetaGap)) {
                        val isTempModified = !uiState.isManualTankSelected &&
                            uiState.tempInput.isNotEmpty()
                        val hasAnyInput = uiState.soundingInput.isNotEmpty() ||
                            uiState.bottomSoundingInput.isNotEmpty() ||
                            uiState.manualKgInput.isNotEmpty() ||
                            uiState.manualNoteInput.isNotEmpty() ||
                            isTempModified

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tankMetaText = if (tank != null) {
                                if (tank.isManualKg) {
                                    "${tank.id} • ${stringResource(R.string.tank_manual_meta)}"
                                } else {
                                    "${tank.id} • " + stringResource(
                                        R.string.tank_meta_format,
                                        SoundingFormatters.formatCompact(tank.tableLevel),
                                        SoundingFormatters.formatCompact(tank.tRef),
                                        tank.capacityTon
                                    )
                                }
                            } else {
                                "-"
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { showTankPicker = true }
                                    .padding(vertical = 2.dp)
                                    .testTag("tank_selector_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = tankMetaText,
                                    style = MonoTypography.badge.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (tank?.isManualKg == true) {
                                        extras.leafAccentReadable
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_dropdown),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (hasAnyInput) {
                                val resetCd = stringResource(R.string.cd_reset_input)
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(role = Role.Button) {
                                            focusManager.clearFocus()
                                            onResetInput()
                                        }
                                        .semantics { contentDescription = resetCd }
                                        .testTag("reset_input_button"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = extras.interactiveAccent.copy(alpha = 0.11f),
                                    border = BorderStroke(
                                        1.dp,
                                        extras.interactiveAccent.copy(alpha = 0.28f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.reset_input),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = extras.interactiveAccent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Quick-select 12 tank code shortcuts (101–122 & 171–177)
                        QuickTankShortcutGrid(
                            tanks = uiState.tanks,
                            selectedTankId = tank?.id,
                            onSelectTank = { idx ->
                                focusManager.clearFocus()
                                onSelectTank(idx)
                            },
                            chipHeightOverride = tankChipHeight,
                            rowGapOverride = tankRowGap
                        )
                    }

                    // Product Picker Trigger with 5 quick-select product shortcuts above selector
                    Column(verticalArrangement = Arrangement.spacedBy(productGap)) {
                        Text(
                            text = stringResource(R.string.label_product),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        QuickProductShortcutRow(
                            availableProducts = uiState.products,
                            selectedProduct = uiState.selectedProduct,
                            onSelectProduct = { product ->
                                focusManager.clearFocus()
                                onSelectProduct(product)
                            },
                            chipHeightOverride = productChipHeight
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = productSelectorHeight)
                                .clickable { showProductPicker = true }
                                .testTag("product_selector_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = extras.innerContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WaterDrop,
                                    contentDescription = null,
                                    tint = extras.leafAccentReadable,
                                    modifier = Modifier.size(20.dp)
                                )
                                val hasProduct = uiState.selectedProduct.isNotEmpty()
                                Text(
                                    text = if (hasProduct) {
                                        uiState.selectedProduct
                                    } else {
                                        stringResource(R.string.placeholder_select_product)
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (hasProduct) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (hasProduct) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_dropdown),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = extras.emeraldAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = extras.emeraldAccent,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = extras.emeraldAccent,
                        focusedContainerColor = extras.innerContainer,
                        unfocusedContainerColor = extras.innerContainer
                    )

                    if (uiState.isManualTankSelected) {
                        // Manual Stock (kg) input for non-calibrated tank (T.50)
                        OutlinedTextField(
                            value = uiState.manualKgInput,
                            onValueChange = onManualKgChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_kg_input"),
                            colors = fieldColors,
                            label = {
                                Text(
                                    text = stringResource(R.string.label_manual_kg),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.placeholder_manual_kg),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            suffix = {
                                Text(
                                    text = "kg",
                                    style = MonoTypography.badge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = if (uiState.manualKgInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { onManualKgChanged("") },
                                        modifier = Modifier.testTag("clear_manual_kg_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            textStyle = MonoTypography.subMetric,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            shape = MaterialTheme.shapes.medium
                        )

                        OutlinedTextField(
                            value = uiState.manualNoteInput,
                            onValueChange = onManualNoteChanged,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_note_input"),
                            colors = fieldColors,
                            label = {
                                Text(
                                    text = stringResource(R.string.label_manual_note),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.placeholder_manual_note),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = if (uiState.manualNoteInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { onManualNoteChanged("") },
                                        modifier = Modifier.testTag("clear_manual_note_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            shape = MaterialTheme.shapes.medium
                        )
                    } else {
                        // Sounding Level & Temp side-by-side inputs + Quick-Select Temp Chips
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(soundingGap)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = uiState.soundingInput,
                                    onValueChange = onSoundingChanged,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .onFocusChanged { isSoundingFieldFocused = it.isFocused }
                                        .testTag("sounding_input"),
                                    colors = fieldColors,
                                    label = {
                                        Text(
                                            text = stringResource(R.string.label_sounding),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.placeholder_sounding),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    suffix = {
                                        Text(
                                            text = "cm",
                                            style = MonoTypography.badge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = if (uiState.soundingInput.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = { onSoundingChanged("") },
                                                modifier = Modifier.testTag("clear_sounding_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(R.string.cd_clear_search),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    } else null,
                                    textStyle = MonoTypography.subMetric,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = if (uiState.tempInput.isNotEmpty()) ImeAction.Done else ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    shape = MaterialTheme.shapes.medium
                                )

                                OutlinedTextField(
                                    value = uiState.tempInput,
                                    onValueChange = onTempChanged,
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { isTempFieldFocused = it.isFocused }
                                        .testTag("temp_input"),
                                    colors = fieldColors,
                                    label = {
                                        Text(
                                            text = stringResource(R.string.label_temp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    placeholder = { Text(stringResource(R.string.placeholder_temp)) },
                                    suffix = {
                                        Text(
                                            text = "°C",
                                            style = MonoTypography.badge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    textStyle = MonoTypography.subMetric,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    shape = MaterialTheme.shapes.medium
                                )
                            }

                            // Bottom + 0 cm (T.171..T.177) aligned directly below Sounding Level (cm), beside temp presets
                            if (uiState.supportsBottomZeroMode || display.showQuickTempChips) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (uiState.supportsBottomZeroMode) {
                                        val isBottomActive = uiState.bottomSoundingInput.isNotBlank()
                                        val bottomBorderColor = when {
                                            isBottomFieldFocused -> extras.emeraldAccent
                                            isBottomActive -> extras.amberAccent
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                        val bottomContainerColor = if (isBottomActive) {
                                            extras.towertankCardSurface
                                        } else {
                                            extras.innerContainer
                                        }
                                        val bottomInputCd = stringResource(R.string.cd_bottom_zero_input)

                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = bottomZeroHeight)
                                                .testTag("bottom_zero_input_box"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = bottomContainerColor,
                                            border = BorderStroke(
                                                width = if (isBottomFieldFocused || isBottomActive) 1.5.dp else 1.dp,
                                                color = bottomBorderColor
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.label_bottom_zero),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isBottomFieldFocused || isBottomActive) {
                                                        extras.amberTextReadable
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        if (uiState.bottomSoundingInput.isEmpty()) {
                                                            Text(
                                                                text = stringResource(R.string.placeholder_bottom_zero),
                                                                style = MonoTypography.subMetric.copy(fontSize = 14.5.sp),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                                maxLines = 1
                                                            )
                                                        }
                                                        BasicTextField(
                                                            value = uiState.bottomSoundingInput,
                                                            onValueChange = onBottomSoundingChanged,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .onFocusChanged { isBottomFieldFocused = it.isFocused }
                                                                .semantics { contentDescription = bottomInputCd }
                                                                .testTag("bottom_zero_input"),
                                                            singleLine = true,
                                                            textStyle = MonoTypography.subMetric.copy(
                                                                fontSize = 14.5.sp,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            ),
                                                            cursorBrush = SolidColor(extras.emeraldAccent),
                                                            keyboardOptions = KeyboardOptions(
                                                                keyboardType = KeyboardType.Decimal,
                                                                imeAction = if (uiState.tempInput.isNotEmpty()) ImeAction.Done else ImeAction.Next
                                                            ),
                                                            keyboardActions = KeyboardActions(
                                                                onDone = {
                                                                    focusManager.clearFocus()
                                                                    keyboardController?.hide()
                                                                }
                                                            )
                                                        )
                                                    }
                                                    Text(
                                                        text = "cm",
                                                        style = MonoTypography.badge.copy(fontSize = 11.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (uiState.bottomSoundingInput.isNotEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .clickable(role = Role.Button) {
                                                                    onBottomSoundingChanged("")
                                                                }
                                                                .testTag("clear_bottom_zero_button"),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = stringResource(R.string.cd_clear_bottom_zero),
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    // Quick-select temperature preset chips (45°, 50°, 55°, 60°) aligned to the right
                                    if (display.showQuickTempChips) {
                                        val compactTempChips = uiState.supportsBottomZeroMode
                                        Row(
                                            modifier = Modifier.testTag("temp_presets_row"),
                                            horizontalArrangement = Arrangement.spacedBy(
                                                if (compactTempChips) 5.dp else 6.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val tempPresets = listOf(45, 50, 55, 60)
                                            tempPresets.forEach { preset ->
                                                val isSelected = parsedCurrentTemp != null &&
                                                    abs(parsedCurrentTemp - preset.toDouble()) < 0.001
                                                val presetDescription = stringResource(R.string.cd_temp_preset_format, preset)
                                                Surface(
                                                    modifier = Modifier
                                                        .widthIn(min = if (compactTempChips) 40.dp else 50.dp)
                                                        .heightIn(min = tempChipHeight)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            focusManager.clearFocus()
                                                            keyboardController?.hide()
                                                            onTempChanged(preset.toString())
                                                        }
                                                        .semantics { contentDescription = presetDescription }
                                                        .testTag("temp_preset_$preset"),
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isSelected) {
                                                        extras.amberAccent
                                                    } else if (extras.isDark) {
                                                        extras.innerContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) {
                                                            extras.amberAccent
                                                        } else {
                                                            MaterialTheme.colorScheme.outline
                                                        }
                                                    )
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(
                                                            horizontal = if (compactTempChips) 9.dp else 12.dp,
                                                            vertical = 8.dp
                                                        ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "$preset°",
                                                            style = MonoTypography.badge.copy(
                                                                fontSize = if (compactTempChips) 12.sp else 12.5.sp,
                                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                            ),
                                                            color = if (isSelected) {
                                                                extras.onAmberAccent
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            maxLines = 1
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
                }
            }

            // Calibration / Temperature Warning Banner (+ manual Total Stock adjustment when below min table range)
            val calc = uiState.calculation
            val showBelowTableManualField = calc != null && (calc.isBelowTableMin || isBelowTableStockFocused)
            val showWarningBanner = calc != null && (calc.warnings.isNotEmpty() || showBelowTableManualField)
            AnimatedVisibility(
                visible = showWarningBanner,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (calc != null && (calc.warnings.isNotEmpty() || showBelowTableManualField)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warning_banner"),
                        shape = MaterialTheme.shapes.medium,
                        color = extras.warningSurface,
                        border = BorderStroke(1.dp, extras.warningBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (calc.warnings.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = stringResource(R.string.cd_warning_icon),
                                        tint = extras.warningText,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(20.dp)
                                    )
                                    Text(
                                        text = calc.warnings.joinToString(" "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extras.warningText
                                    )
                                }
                            }

                            if (showBelowTableManualField) {
                                OutlinedTextField(
                                    value = uiState.diagramStockKgInput ?: calc.stockKg.toString(),
                                    onValueChange = onDiagramStockKgChanged,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            isBelowTableStockFocused = focusState.isFocused
                                            if (focusState.isFocused) {
                                                wasBelowTableStockFocused = true
                                            } else if (wasBelowTableStockFocused) {
                                                wasBelowTableStockFocused = false
                                                onDiagramStockKgEditDone()
                                            }
                                        }
                                        .testTag("below_table_manual_stock_input"),
                                    singleLine = true,
                                    textStyle = MonoTypography.subMetric,
                                    label = {
                                        Text(
                                            text = stringResource(R.string.label_below_table_manual_kg),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.placeholder_below_table_manual_kg),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    suffix = {
                                        Text(
                                            text = "kg",
                                            style = MonoTypography.badge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            isBelowTableStockFocused = false
                                            wasBelowTableStockFocused = false
                                            onDiagramStockKgEditDone()
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedBorderColor = extras.warningBorder,
                                        unfocusedBorderColor = extras.warningBorder.copy(alpha = 0.65f),
                                        focusedLabelColor = extras.warningText,
                                        unfocusedLabelColor = extras.warningText,
                                        cursorColor = extras.warningBorder,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    shape = MaterialTheme.shapes.medium
                                )
                            }
                        }
                    }
                }
            }

            // Live Upright Cylinder Tank Diagram + Result Card + Actions OR Empty Hint
            AnimatedVisibility(
                visible = calc != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (calc != null) {
                    Column(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            resultSectionTopInRoot = coords.positionInRoot().y
                        },
                        verticalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp)
                    ) {
                        if (!calc.isManualKg && display.showTankVisual) {
                            VerticalCylinderTankDiagram(
                                calc = calc,
                                stockKgEditInput = uiState.diagramStockKgInput,
                                onStockKgChanged = onDiagramStockKgChanged,
                                onStockKgEditDone = onDiagramStockKgEditDone,
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    diagramTopInRoot = coords.positionInRoot().y
                                }
                            )
                        }

                        CalculationResultCard(calc = calc)

                        val ctaShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSaveHistory()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("save_history_button"),
                                shape = ctaShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extras.sagePrimary,
                                    contentColor = extras.onSagePrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = if (extras.isDark) 0.dp else 2.dp,
                                    pressedElevation = 0.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkAdd,
                                    contentDescription = stringResource(R.string.cd_save_icon),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_save_history),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onCopyWhatsApp(calc) },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("copy_wa_button"),
                                shape = ctaShape,
                                border = BorderStroke(1.dp, extras.sagePrimary.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = extras.sagePrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_icon),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_copy_wa),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { onShareWhatsApp(calc) },
                                shape = ctaShape,
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("share_wa_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.cd_share_icon)
                                )
                            }
                        }
                    }
                }
            }

            if (calc == null) {
                val hasProduct = uiState.selectedProduct.isNotEmpty()
                val hasValidSounding = CalibrationEngine.parseDecimalInput(uiState.soundingInput) != null ||
                    (uiState.supportsBottomZeroMode && CalibrationEngine.parseDecimalInput(uiState.bottomSoundingInput) != null)
                val hasValidTemp = CalibrationEngine.parseDecimalInput(uiState.tempInput) != null
                EmptyCalculationCard(
                    isManualMode = uiState.isManualTankSelected,
                    needsProductOnly = !uiState.isManualTankSelected &&
                        !hasProduct && hasValidSounding && hasValidTemp,
                    needsSoundingOnly = !uiState.isManualTankSelected &&
                        hasProduct && !hasValidSounding && hasValidTemp,
                    needsTempOnly = !uiState.isManualTankSelected &&
                        hasProduct && hasValidSounding && !hasValidTemp,
                    modifier = Modifier.heightIn(min = remainingEmptyCardMinHeight)
                )
            }
        }
    }
    }

    if (showTankPicker) {
        TankPickerBottomSheet(
            tanks = uiState.tanks,
            selectedTankId = uiState.selectedTank?.id,
            onSelect = onSelectTank,
            onDismiss = { showTankPicker = false },
            currentTankStocks = uiState.currentTankStocks
        )
    }

    if (showProductPicker) {
        ProductPickerBottomSheet(
            products = uiState.products,
            favoriteProducts = uiState.favoriteProducts,
            selectedProduct = uiState.selectedProduct,
            onSelect = onSelectProduct,
            onToggleFavorite = onToggleFavoriteProduct,
            onDismiss = { showProductPicker = false }
        )
    }
}

@Composable
private fun CalculationResultCard(calc: SoundingCalculation) {
    val extras = SoundingThemeExtras.colors
    val display = SoundingThemeExtras.display
    val density = display.layoutDensity

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_card"),
        shape = RoundedCornerShape(20.dp),
        color = extras.resultSurface,
        border = BorderStroke(1.dp, extras.resultBorder),
        shadowElevation = if (extras.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(density.cardPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(density.itemSpacingDp.dp)
        ) {
            Text(
                text = stringResource(R.string.result_card_title).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = extras.metricValueInk,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            // Primary Hero Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (calc.isManualKg) {
                    MetricBox(
                        label = stringResource(R.string.metric_stock_kg),
                        value = "${SoundingFormatters.formatIndonesianInteger(calc.stockKg)} kg",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_stock_kg")
                    )
                    MetricBox(
                        label = stringResource(R.string.metric_stock_ton),
                        value = "${SoundingFormatters.formatTon(calc.stockTon)} Ton",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_stock_ton")
                    )
                } else {
                    MetricBox(
                        label = stringResource(
                            R.string.metric_correction_factor,
                            SoundingFormatters.formatCompact(calc.tRef)
                        ),
                        value = SoundingFormatters.formatVcf(calc.vcf),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_correction_factor")
                    )
                    MetricBox(
                        label = stringResource(R.string.metric_stock_kg),
                        value = "${SoundingFormatters.formatIndonesianInteger(calc.stockKg)} kg",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_stock_kg")
                    )
                }
            }

            HorizontalDivider(color = extras.metricCardBorder, thickness = 1.dp)

            // Technical Breakdown Rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (calc.isManualKg) {
                    DetailRow(
                        label = stringResource(R.string.detail_input_mode),
                        value = stringResource(R.string.detail_input_mode_manual),
                        emphasize = true
                    )
                    DetailRow(
                        label = stringResource(R.string.detail_product_label),
                        value = calc.product.ifBlank { "-" }
                    )
                    if (calc.note.isNotBlank()) {
                        DetailRow(
                            label = stringResource(R.string.detail_note_label),
                            value = calc.note
                        )
                    }
                } else {
                    if (calc.isBottomZeroMode) {
                        DetailRow(
                            label = stringResource(R.string.detail_bottom_zero_mode),
                            value = stringResource(R.string.detail_bottom_zero_value),
                            emphasize = true
                        )
                    }
                    val soundingStr = SoundingFormatters.formatCompact(calc.sounding)
                    val tableStr = SoundingFormatters.formatCompact(calc.tableLevel)
                    val highFormula = if (calc.tableLevel < 0) {
                        "$soundingStr - ${SoundingFormatters.formatCompact(-calc.tableLevel)}"
                    } else {
                        "$soundingStr + $tableStr"
                    }

                    DetailRow(
                        label = stringResource(R.string.detail_high_level),
                        value = "${SoundingFormatters.formatFixed(calc.highLevel, 2)} cm ($highFormula)",
                        isPrimaryNumeric = true
                    )
                    DetailRow(
                        label = stringResource(R.string.detail_table_vol, calc.baseHeight),
                        value = "${SoundingFormatters.formatIndonesianNumber(calc.baseVol)} L"
                    )
                    DetailRow(
                        label = stringResource(
                            R.string.detail_fraction,
                            SoundingFormatters.formatFixed(calc.fractionCm, 2),
                            SoundingFormatters.formatCompact(calc.diffPerCm)
                        ),
                        value = "+${SoundingFormatters.formatFixed(calc.fractionVol, 2)} L"
                    )
                    DetailRow(
                        label = stringResource(R.string.detail_total_vol),
                        value = "${SoundingFormatters.formatFixed(calc.totalVol, 2)} L",
                        emphasize = true,
                        isPrimaryNumeric = true
                    )
                    DetailRow(
                        label = stringResource(R.string.detail_corrected_vol),
                        value = "${SoundingFormatters.formatIndonesianFixed(calc.correctedVol, 2)} L",
                        emphasize = true,
                        isPrimaryNumeric = true
                    )
                    DetailRow(
                        label = stringResource(
                            R.string.detail_density,
                            SoundingFormatters.formatCompact(calc.temp)
                        ),
                        value = SoundingFormatters.formatFixed(calc.density, 4)
                    )
                    DetailRow(
                        label = stringResource(R.string.metric_stock_ton),
                        value = "${SoundingFormatters.formatTon(calc.stockTon)} Ton",
                        isPrimaryNumeric = true
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val display = SoundingThemeExtras.display
    val baseHero = when {
        value.length >= 13 -> MonoTypography.heroMetric.copy(fontSize = 16.sp, lineHeight = 22.sp)
        value.length >= 11 -> MonoTypography.heroMetric.copy(fontSize = 18.sp, lineHeight = 24.sp)
        else -> MonoTypography.heroMetric
    }
    val metricTextStyle = MonoTypography.scaledStyle(
        base = baseHero,
        scale = display.textScale.scaleFactor,
        emphasizeBold = display.boldPrimaryNumbers,
        maxScale = 1.18f
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = extras.metricCardSurface,
        border = BorderStroke(
            width = if (display.boldPrimaryNumbers) 1.5.dp else 1.dp,
            color = if (display.boldPrimaryNumbers) extras.sagePrimary.copy(alpha = 0.55f) else extras.metricCardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 10.dp,
                    vertical = if (display.layoutDensity == com.example.data.local.LayoutDensity.COMPACT) 8.dp else 12.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val labelStyle = if (label.length > 18) {
                MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.sp
                )
            } else {
                MaterialTheme.typography.labelSmall
            }
            Text(
                text = label,
                style = labelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = metricTextStyle,
                color = if (display.boldPrimaryNumbers) MaterialTheme.colorScheme.onSurface else extras.metricValueInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
    isPrimaryNumeric: Boolean = false
) {
    val display = SoundingThemeExtras.display
    val boostNumber = display.boldPrimaryNumbers && isPrimaryNumeric
    val valueStyle = MonoTypography.scaledStyle(
        base = MonoTypography.detailValue,
        scale = display.textScale.scaleFactor,
        emphasizeBold = boostNumber,
        maxScale = 1.22f
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasize || boostNumber) {
                MaterialTheme.typography.labelMedium
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (emphasize || boostNumber) 1f else 0.82f),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = valueStyle,
            color = if (boostNumber) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun EmptyCalculationCard(
    isManualMode: Boolean = false,
    needsProductOnly: Boolean = false,
    needsSoundingOnly: Boolean = false,
    needsTempOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_calculation_hint"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extras.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (extras.isDark) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = extras.leafContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Straighten,
                    contentDescription = null,
                    tint = extras.leafAccentReadable,
                    modifier = Modifier.padding(13.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_calc_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    when {
                        isManualMode -> R.string.empty_manual_hint
                        needsProductOnly -> R.string.empty_calc_need_product
                        needsTempOnly -> R.string.empty_calc_need_temp
                        needsSoundingOnly -> R.string.empty_calc_need_sounding
                        else -> R.string.empty_calc_hint
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
