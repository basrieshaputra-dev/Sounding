package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OilMovementCatalog
import com.example.data.model.OilMovementFormatter
import com.example.data.model.OilMovementReportState
import com.example.data.model.OilReceiveEntry
import com.example.data.model.OilReturnEntry
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.SoundingFormatters

private enum class OilMovementMode {
    RECEIVE,
    RETURN
}

private enum class DatePickerTarget {
    RECEIVE,
    RETURN
}

private val OilCardShape = RoundedCornerShape(20.dp)
private val OilFieldShape = RoundedCornerShape(14.dp)
private val OilPillShape = RoundedCornerShape(999.dp)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OilMovementScreen(
    state: OilMovementReportState,
    onUpdateReceiveDate: (Long) -> Unit,
    onSaveReceiveEntry: (OilReceiveEntry) -> Unit,
    onDeleteReceiveEntry: (String) -> Unit,
    onUpdateReturnDate: (Long) -> Unit,
    onSaveReturnEntry: (OilReturnEntry) -> Unit,
    onDeleteReturnEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onAutoCopyWhatsApp: (String) -> Boolean,
    onCopyWhatsApp: (String) -> Unit,
    onShareWhatsApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val scrollState = rememberScrollState()

    var activeMode by rememberSaveable { mutableStateOf(OilMovementMode.RECEIVE) }
    var activeDatePicker by remember { mutableStateOf<DatePickerTarget?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    // Receive Oil form states
    var editingReceiveId by remember { mutableStateOf<String?>(null) }
    var selectedReceiveOil by rememberSaveable { mutableStateOf(OilMovementCatalog.RECEIVE_OIL_TYPES.first()) }
    var receiveTankInput by rememberSaveable { mutableStateOf("") }
    var receiveQtyInput by rememberSaveable { mutableStateOf("") }
    var receiveValidationError by remember { mutableStateOf<Int?>(null) }

    // Return Oil form states
    var editingReturnId by remember { mutableStateOf<String?>(null) }
    var selectedReturnOil by rememberSaveable { mutableStateOf(OilMovementCatalog.RETURN_OIL_TYPES.first()) }
    var returnSourceTankInput by rememberSaveable { mutableStateOf("") }
    var returnTargetTankInput by rememberSaveable { mutableStateOf("") }
    var returnQtyInput by rememberSaveable { mutableStateOf("") }
    var returnValidationError by remember { mutableStateOf<Int?>(null) }

    // Auto-copy tracking: only triggers when user performs a mutation (never on initial screen open)
    var mutationCounter by remember { mutableIntStateOf(0) }
    var isAutoCopied by remember { mutableStateOf(false) }

    val formattedWaReport = remember(state) {
        OilMovementFormatter.formatWhatsAppReport(state)
    }

    LaunchedEffect(mutationCounter, formattedWaReport) {
        if (mutationCounter > 0 && formattedWaReport.isNotEmpty()) {
            isAutoCopied = onAutoCopyWhatsApp(formattedWaReport)
        } else if (formattedWaReport.isEmpty()) {
            isAutoCopied = false
        }
    }

    val receiveDateFormatted = remember(state.receiveDateUtcMillis) {
        OilMovementFormatter.formatFullIndonesianDate(state.receiveDateUtcMillis)
    }
    val returnDateFormatted = remember(state.returnDateUtcMillis) {
        OilMovementFormatter.formatFullIndonesianDate(state.returnDateUtcMillis)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(scrollState)
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Summary Card + Mode Selector
            OilMovementHeaderCard(
                activeMode = activeMode,
                receiveCount = state.receiveEntries.size,
                receiveTotalKg = state.totalReceiveKg,
                returnCount = state.returnEntries.size,
                returnTotalKg = state.totalReturnKg,
                onSelectMode = { mode ->
                    activeMode = mode
                    receiveValidationError = null
                    returnValidationError = null
                }
            )

            // 2. Active Input Card (Terima Oil or Return Oil)
            if (activeMode == OilMovementMode.RECEIVE) {
                OilReceiveInputCard(
                    formattedDate = receiveDateFormatted,
                    selectedOil = selectedReceiveOil,
                    tankInput = receiveTankInput,
                    qtyInput = receiveQtyInput,
                    isEditing = editingReceiveId != null,
                    validationErrorRes = receiveValidationError,
                    entries = state.receiveEntries,
                    editingId = editingReceiveId,
                    onPickDate = { activeDatePicker = DatePickerTarget.RECEIVE },
                    onSelectOil = {
                        selectedReceiveOil = it
                        receiveValidationError = null
                    },
                    onTankChanged = {
                        receiveTankInput = it.take(18)
                        receiveValidationError = null
                    },
                    onQtyChanged = { raw ->
                        receiveQtyInput = raw.filter { it.isDigit() }.take(10)
                        receiveValidationError = null
                    },
                    onSubmit = {
                        val normalizedTank = OilMovementFormatter.normalizeTankNo(receiveTankInput)
                        val parsedKg = OilMovementFormatter.parseQuantityKg(receiveQtyInput)
                        when {
                            normalizedTank.isEmpty() -> {
                                receiveValidationError = R.string.oil_error_tank_empty
                            }
                            parsedKg == null -> {
                                receiveValidationError = R.string.oil_error_qty_invalid
                            }
                            else -> {
                                val entry = OilReceiveEntry(
                                    id = editingReceiveId ?: java.util.UUID.randomUUID().toString(),
                                    oilType = selectedReceiveOil,
                                    tankNo = normalizedTank,
                                    quantityKg = parsedKg
                                )
                                onSaveReceiveEntry(entry)
                                mutationCounter += 1
                                editingReceiveId = null
                                receiveTankInput = ""
                                receiveQtyInput = ""
                                receiveValidationError = null
                            }
                        }
                    },
                    onCancelEdit = {
                        editingReceiveId = null
                        receiveTankInput = ""
                        receiveQtyInput = ""
                        receiveValidationError = null
                    },
                    onEditEntry = { entry ->
                        editingReceiveId = entry.id
                        selectedReceiveOil = entry.oilType
                        receiveTankInput = entry.tankNo
                        receiveQtyInput = entry.quantityKg.toString()
                        receiveValidationError = null
                    },
                    onDeleteEntry = { id ->
                        if (editingReceiveId == id) {
                            editingReceiveId = null
                            receiveTankInput = ""
                            receiveQtyInput = ""
                        }
                        onDeleteReceiveEntry(id)
                        mutationCounter += 1
                    }
                )
            } else {
                OilReturnInputCard(
                    formattedDate = returnDateFormatted,
                    selectedOil = selectedReturnOil,
                    sourceTankInput = returnSourceTankInput,
                    targetTankInput = returnTargetTankInput,
                    qtyInput = returnQtyInput,
                    isEditing = editingReturnId != null,
                    validationErrorRes = returnValidationError,
                    entries = state.returnEntries,
                    editingId = editingReturnId,
                    onPickDate = { activeDatePicker = DatePickerTarget.RETURN },
                    onSelectOil = {
                        selectedReturnOil = it
                        returnValidationError = null
                    },
                    onSourceTankChanged = {
                        returnSourceTankInput = it.take(18)
                        returnValidationError = null
                    },
                    onTargetTankChanged = {
                        returnTargetTankInput = it.take(18)
                        returnValidationError = null
                    },
                    onQtyChanged = { raw ->
                        returnQtyInput = raw.filter { it.isDigit() }.take(10)
                        returnValidationError = null
                    },
                    onSubmit = {
                        val normalizedSource = OilMovementFormatter.normalizeTankNo(returnSourceTankInput)
                        val normalizedTarget = OilMovementFormatter.normalizeTankNo(returnTargetTankInput)
                        val parsedKg = OilMovementFormatter.parseQuantityKg(returnQtyInput)
                        when {
                            normalizedSource.isEmpty() -> {
                                returnValidationError = R.string.oil_error_source_tank_empty
                            }
                            normalizedTarget.isEmpty() -> {
                                returnValidationError = R.string.oil_error_target_tank_empty
                            }
                            parsedKg == null -> {
                                returnValidationError = R.string.oil_error_qty_invalid
                            }
                            else -> {
                                val entry = OilReturnEntry(
                                    id = editingReturnId ?: java.util.UUID.randomUUID().toString(),
                                    oilType = selectedReturnOil,
                                    sourceTankNo = normalizedSource,
                                    targetTankNo = normalizedTarget,
                                    quantityKg = parsedKg
                                )
                                onSaveReturnEntry(entry)
                                mutationCounter += 1
                                editingReturnId = null
                                returnSourceTankInput = ""
                                returnTargetTankInput = ""
                                returnQtyInput = ""
                                returnValidationError = null
                            }
                        }
                    },
                    onCancelEdit = {
                        editingReturnId = null
                        returnSourceTankInput = ""
                        returnTargetTankInput = ""
                        returnQtyInput = ""
                        returnValidationError = null
                    },
                    onEditEntry = { entry ->
                        editingReturnId = entry.id
                        selectedReturnOil = entry.oilType
                        returnSourceTankInput = entry.sourceTankNo
                        returnTargetTankInput = entry.targetTankNo
                        returnQtyInput = entry.quantityKg.toString()
                        returnValidationError = null
                    },
                    onDeleteEntry = { id ->
                        if (editingReturnId == id) {
                            editingReturnId = null
                            returnSourceTankInput = ""
                            returnTargetTankInput = ""
                            returnQtyInput = ""
                        }
                        onDeleteReturnEntry(id)
                        mutationCounter += 1
                    }
                )
            }

            // 3. Live WhatsApp Monospace Generator & Auto-Copy Card
            OilWhatsAppPreviewCard(
                formattedReport = formattedWaReport,
                hasEntries = state.hasAnyEntries,
                isAutoCopied = isAutoCopied,
                onCopy = {
                    if (formattedWaReport.isNotEmpty()) {
                        onCopyWhatsApp(formattedWaReport)
                        isAutoCopied = true
                    }
                },
                onShare = {
                    if (formattedWaReport.isNotEmpty()) {
                        onShareWhatsApp(formattedWaReport)
                    }
                },
                onRequestClearAll = { showClearDialog = true }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Material 3 DatePickerDialog for Tanggal Terima Oil / Tanggal Return Oil
    val pickerTarget = activeDatePicker
    if (pickerTarget != null) {
        val initialMillis = when (pickerTarget) {
            DatePickerTarget.RECEIVE -> state.receiveDateUtcMillis
            DatePickerTarget.RETURN -> state.returnDateUtcMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        if (selected != null) {
                            when (pickerTarget) {
                                DatePickerTarget.RECEIVE -> onUpdateReceiveDate(selected)
                                DatePickerTarget.RETURN -> onUpdateReturnDate(selected)
                            }
                            if (state.hasAnyEntries) {
                                mutationCounter += 1
                            }
                        }
                        activeDatePicker = null
                    },
                    modifier = Modifier.testTag("oil_date_picker_confirm")
                ) {
                    Text(
                        text = stringResource(R.string.draft_date_picker_confirm),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeDatePicker = null },
                    modifier = Modifier.testTag("oil_date_picker_cancel")
                ) {
                    Text(text = stringResource(R.string.dialog_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Confirmation Dialog for Resetting All Daily Oil Entries
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.oil_reset_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.oil_reset_dialog_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        editingReceiveId = null
                        editingReturnId = null
                        receiveTankInput = ""
                        receiveQtyInput = ""
                        returnSourceTankInput = ""
                        returnTargetTankInput = ""
                        returnQtyInput = ""
                        isAutoCopied = false
                        onClearAll()
                    },
                    modifier = Modifier.testTag("oil_reset_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.dialog_confirm_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    modifier = Modifier.testTag("oil_reset_cancel_button")
                ) {
                    Text(text = stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun OilMovementHeaderCard(
    activeMode: OilMovementMode,
    receiveCount: Int,
    receiveTotalKg: Long,
    returnCount: Int,
    returnTotalKg: Long,
    onSelectMode: (OilMovementMode) -> Unit
) {
    val extras = SoundingThemeExtras.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = OilCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(extras.leafContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = extras.leafAccentReadable,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.oil_screen_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.oil_screen_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Switch: Terima Oil vs Return Oil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(extras.innerContainer)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OilModeSegmentButton(
                    title = stringResource(R.string.oil_tab_receive),
                    subtitle = stringResource(
                        R.string.oil_mode_summary_format,
                        receiveCount,
                        SoundingFormatters.formatIndonesianInteger(receiveTotalKg)
                    ),
                    selected = activeMode == OilMovementMode.RECEIVE,
                    accentColor = extras.leafAccentReadable,
                    containerColor = extras.leafContainer,
                    icon = Icons.Filled.LocalShipping,
                    testTag = "oil_mode_receive_tab",
                    onClick = { onSelectMode(OilMovementMode.RECEIVE) },
                    modifier = Modifier.weight(1f)
                )
                OilModeSegmentButton(
                    title = stringResource(R.string.oil_tab_return),
                    subtitle = stringResource(
                        R.string.oil_mode_summary_format,
                        returnCount,
                        SoundingFormatters.formatIndonesianInteger(returnTotalKg)
                    ),
                    selected = activeMode == OilMovementMode.RETURN,
                    accentColor = extras.amberTextReadable,
                    containerColor = extras.amberContainer,
                    icon = Icons.Filled.SwapHoriz,
                    testTag = "oil_mode_return_tab",
                    onClick = { onSelectMode(OilMovementMode.RETURN) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OilModeSegmentButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) containerColor else Color.Transparent,
        border = if (selected) BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OilReceiveInputCard(
    formattedDate: String,
    selectedOil: String,
    tankInput: String,
    qtyInput: String,
    isEditing: Boolean,
    validationErrorRes: Int?,
    entries: List<OilReceiveEntry>,
    editingId: String?,
    onPickDate: () -> Unit,
    onSelectOil: (String) -> Unit,
    onTankChanged: (String) -> Unit,
    onQtyChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancelEdit: () -> Unit,
    onEditEntry: (OilReceiveEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val parsedQtyPreview = remember(qtyInput) { OilMovementFormatter.parseQuantityKg(qtyInput) }
    val normalizedTankPreview = remember(tankInput) { OilMovementFormatter.normalizeTankNo(tankInput) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = OilCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionBadgeHeader(
                stepNumber = "1",
                title = stringResource(R.string.oil_receive_section_title),
                accentBg = extras.leafContainer,
                accentInk = extras.leafAccentReadable
            )

            // Date Picker Field
            DateSelectorButton(
                label = stringResource(R.string.oil_label_receive_date),
                formattedDate = formattedDate,
                contentDesc = stringResource(R.string.cd_oil_pick_receive_date),
                testTag = "oil_receive_date_button",
                accentColor = extras.leafAccentReadable,
                onClick = onPickDate
            )

            // Oil Type Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.oil_label_type),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OilMovementCatalog.RECEIVE_OIL_TYPES.forEach { oil ->
                        OilTypeChip(
                            label = oil,
                            selected = selectedOil.equals(oil, ignoreCase = true),
                            accentColor = extras.leafAccentReadable,
                            selectedBg = extras.leafContainer,
                            testTag = "oil_receive_type_${oil.lowercase().replace(' ', '_')}",
                            onClick = { onSelectOil(oil) }
                        )
                    }
                }
            }

            // Tank No & Quantity Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = tankInput,
                    onValueChange = onTankChanged,
                    label = { Text(stringResource(R.string.oil_label_tank_no)) },
                    placeholder = { Text(stringResource(R.string.oil_placeholder_tank_no)) },
                    supportingText = if (normalizedTankPreview.isNotEmpty() && normalizedTankPreview != tankInput.trim()) {
                        { Text(text = "→ $normalizedTankPreview", style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    singleLine = true,
                    shape = OilFieldShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = extras.leafAccentReadable,
                        focusedLabelColor = extras.leafAccentReadable
                    ),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("oil_receive_tank_input")
                )

                OutlinedTextField(
                    value = qtyInput,
                    onValueChange = onQtyChanged,
                    label = { Text(stringResource(R.string.oil_label_qty_kg)) },
                    placeholder = { Text(stringResource(R.string.oil_placeholder_qty_kg)) },
                    supportingText = if (parsedQtyPreview != null) {
                        {
                            Text(
                                text = OilMovementFormatter.formatQuantityKg(parsedQtyPreview),
                                style = MaterialTheme.typography.labelSmall,
                                color = extras.leafAccentReadable
                            )
                        }
                    } else null,
                    singleLine = true,
                    shape = OilFieldShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = extras.leafAccentReadable,
                        focusedLabelColor = extras.leafAccentReadable
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .testTag("oil_receive_qty_input")
                )
            }

            AnimatedVisibility(visible = validationErrorRes != null) {
                if (validationErrorRes != null) {
                    Text(
                        text = stringResource(validationErrorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Submit / Cancel Edit Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEditing) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        shape = OilFieldShape,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("oil_receive_cancel_edit_button")
                    ) {
                        Text(text = stringResource(R.string.dialog_cancel))
                    }
                }
                Button(
                    onClick = onSubmit,
                    shape = OilFieldShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.executiveActionSurface,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("oil_receive_submit_button")
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Filled.CheckCircle else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.oil_action_update_entry else R.string.oil_action_add_receive
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Entered Terima Oil List
            HorizontalDivider(color = extras.cardBorder.copy(alpha = 0.7f))

            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.oil_receive_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.oil_receive_list_header, entries.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    entries.forEach { entry ->
                        OilEntryItemRow(
                            badgeText = entry.oilType.uppercase(),
                            routeText = entry.tankNo,
                            qtyText = OilMovementFormatter.formatQuantityKg(entry.quantityKg),
                            isEditing = entry.id == editingId,
                            badgeBg = extras.leafContainer,
                            badgeInk = extras.leafAccentReadable,
                            editTag = "oil_receive_edit_${entry.id}",
                            deleteTag = "oil_receive_delete_${entry.id}",
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OilReturnInputCard(
    formattedDate: String,
    selectedOil: String,
    sourceTankInput: String,
    targetTankInput: String,
    qtyInput: String,
    isEditing: Boolean,
    validationErrorRes: Int?,
    entries: List<OilReturnEntry>,
    editingId: String?,
    onPickDate: () -> Unit,
    onSelectOil: (String) -> Unit,
    onSourceTankChanged: (String) -> Unit,
    onTargetTankChanged: (String) -> Unit,
    onQtyChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancelEdit: () -> Unit,
    onEditEntry: (OilReturnEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val parsedQtyPreview = remember(qtyInput) { OilMovementFormatter.parseQuantityKg(qtyInput) }
    val normalizedSrcPreview = remember(sourceTankInput) { OilMovementFormatter.normalizeTankNo(sourceTankInput) }
    val normalizedDstPreview = remember(targetTankInput) { OilMovementFormatter.normalizeTankNo(targetTankInput) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = OilCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionBadgeHeader(
                stepNumber = "2",
                title = stringResource(R.string.oil_return_section_title),
                accentBg = extras.amberContainer,
                accentInk = extras.amberTextReadable
            )

            // Date Picker Field
            DateSelectorButton(
                label = stringResource(R.string.oil_label_return_date),
                formattedDate = formattedDate,
                contentDesc = stringResource(R.string.cd_oil_pick_return_date),
                testTag = "oil_return_date_button",
                accentColor = extras.amberTextReadable,
                onClick = onPickDate
            )

            // Oil Type Chips (includes CBS flushing)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.oil_label_type),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OilMovementCatalog.RETURN_OIL_TYPES.forEach { oil ->
                        OilTypeChip(
                            label = oil,
                            selected = selectedOil.equals(oil, ignoreCase = true),
                            accentColor = extras.amberTextReadable,
                            selectedBg = extras.amberContainer,
                            testTag = "oil_return_type_${oil.lowercase().replace(' ', '_')}",
                            onClick = { onSelectOil(oil) }
                        )
                    }
                }
            }

            // Source Tank -> Target Tank Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = sourceTankInput,
                    onValueChange = onSourceTankChanged,
                    label = { Text(stringResource(R.string.oil_label_source_tank)) },
                    placeholder = { Text(stringResource(R.string.oil_placeholder_source_tank)) },
                    supportingText = if (normalizedSrcPreview.isNotEmpty() && normalizedSrcPreview != sourceTankInput.trim()) {
                        { Text(text = "→ $normalizedSrcPreview", style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    singleLine = true,
                    shape = OilFieldShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = extras.amberTextReadable,
                        focusedLabelColor = extras.amberTextReadable
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("oil_return_source_tank_input")
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = extras.amberTextReadable,
                    modifier = Modifier.size(20.dp)
                )

                OutlinedTextField(
                    value = targetTankInput,
                    onValueChange = onTargetTankChanged,
                    label = { Text(stringResource(R.string.oil_label_target_tank)) },
                    placeholder = { Text(stringResource(R.string.oil_placeholder_target_tank)) },
                    supportingText = if (normalizedDstPreview.isNotEmpty() && normalizedDstPreview != targetTankInput.trim()) {
                        { Text(text = "→ $normalizedDstPreview", style = MaterialTheme.typography.labelSmall) }
                    } else null,
                    singleLine = true,
                    shape = OilFieldShape,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = extras.amberTextReadable,
                        focusedLabelColor = extras.amberTextReadable
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("oil_return_target_tank_input")
                )
            }

            // Quantity (Kg) Input
            OutlinedTextField(
                value = qtyInput,
                onValueChange = onQtyChanged,
                label = { Text(stringResource(R.string.oil_label_qty_kg)) },
                placeholder = { Text(stringResource(R.string.oil_placeholder_return_qty_kg)) },
                supportingText = if (parsedQtyPreview != null) {
                    {
                        Text(
                            text = OilMovementFormatter.formatQuantityKg(parsedQtyPreview),
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.amberTextReadable
                        )
                    }
                } else null,
                singleLine = true,
                shape = OilFieldShape,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = extras.amberTextReadable,
                    focusedLabelColor = extras.amberTextReadable
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("oil_return_qty_input")
            )

            AnimatedVisibility(visible = validationErrorRes != null) {
                if (validationErrorRes != null) {
                    Text(
                        text = stringResource(validationErrorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Submit / Cancel Edit Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isEditing) {
                    OutlinedButton(
                        onClick = onCancelEdit,
                        shape = OilFieldShape,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("oil_return_cancel_edit_button")
                    ) {
                        Text(text = stringResource(R.string.dialog_cancel))
                    }
                }
                Button(
                    onClick = onSubmit,
                    shape = OilFieldShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.amberAccent,
                        contentColor = extras.onAmberAccent
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("oil_return_submit_button")
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Filled.CheckCircle else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.oil_action_update_entry else R.string.oil_action_add_return
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Entered Return Oil List
            HorizontalDivider(color = extras.cardBorder.copy(alpha = 0.7f))

            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.oil_return_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.oil_return_list_header, entries.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    entries.forEach { entry ->
                        OilEntryItemRow(
                            badgeText = entry.oilType.uppercase(),
                            routeText = "${entry.sourceTankNo} -> ${entry.targetTankNo}",
                            qtyText = OilMovementFormatter.formatQuantityKg(entry.quantityKg),
                            isEditing = entry.id == editingId,
                            badgeBg = extras.amberContainer,
                            badgeInk = extras.amberTextReadable,
                            editTag = "oil_return_edit_${entry.id}",
                            deleteTag = "oil_return_delete_${entry.id}",
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OilWhatsAppPreviewCard(
    formattedReport: String,
    hasEntries: Boolean,
    isAutoCopied: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRequestClearAll: () -> Unit
) {
    val extras = SoundingThemeExtras.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = OilCardShape,
        color = extras.resultSurface,
        border = BorderStroke(1.2.dp, extras.resultBorder),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.oil_wa_preview_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.oil_wa_preview_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (hasEntries && isAutoCopied) {
                    Surface(
                        shape = OilPillShape,
                        color = extras.leafContainer,
                        border = BorderStroke(1.dp, extras.leafAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("oil_auto_copied_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = extras.leafAccentReadable,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.oil_badge_auto_copied),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extras.leafAccentReadable
                            )
                        }
                    }
                }
            }

            // Monospace Output Preview Box (horizontalScroll prevents line wrap from breaking colon alignment)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extras.cardBorder)
            ) {
                if (!hasEntries) {
                    Text(
                        text = stringResource(R.string.oil_wa_preview_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = formattedReport,
                            style = MonoTypography.detailValue.copy(
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("oil_wa_preview_text")
                        )
                    }
                }
            }

            // Actions: Salin WA, Kirim WA, Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCopy,
                    enabled = hasEntries,
                    shape = OilFieldShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.executiveActionSurface,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("oil_copy_wa_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_icon),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_copy_wa),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onShare,
                    enabled = hasEntries,
                    shape = OilFieldShape,
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("oil_share_wa_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.cd_share_icon),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.oil_action_send_wa),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onRequestClearAll,
                    enabled = hasEntries,
                    shape = OilFieldShape,
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("oil_reset_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = stringResource(R.string.cd_oil_reset_all),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionBadgeHeader(
    stepNumber: String,
    title: String,
    accentBg: Color,
    accentInk: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(accentBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accentInk
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DateSelectorButton(
    label: String,
    formattedDate: String,
    contentDesc: String,
    testTag: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(OilFieldShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = OilFieldShape,
        color = extras.innerContainer,
        border = BorderStroke(1.dp, extras.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = contentDesc,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = stringResource(R.string.oil_action_change_date),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun OilTypeChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    selectedBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(OilPillShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = OilPillShape,
        color = if (selected) selectedBg else extras.innerContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else extras.cardBorder
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun OilEntryItemRow(
    badgeText: String,
    routeText: String,
    qtyText: String,
    isEditing: Boolean,
    badgeBg: Color,
    badgeInk: Color,
    editTag: String,
    deleteTag: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isEditing) badgeBg.copy(alpha = 0.45f) else extras.innerContainer,
        border = BorderStroke(
            width = if (isEditing) 1.4.dp else 1.dp,
            color = if (isEditing) badgeInk else extras.cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeInk,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = routeText,
                        style = MonoTypography.fieldStock,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = qtyText,
                    style = MonoTypography.detailValue,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeInk
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag(editTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.cd_edit_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag(deleteTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_oil_delete_entry),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
