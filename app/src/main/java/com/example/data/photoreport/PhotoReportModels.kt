package com.example.data.photoreport

import com.example.data.model.OperatorSection

enum class PhotoReportJobStatus {
    QUEUED_OFFLINE,
    PROCESSING,
    READY_DRAFT,
    VERIFIED,
    FAILED
}

enum class QuickCheckTargetType {
    HEADER_HARI,
    HEADER_TANGGAL,
    HEADER_SHIFT,
    HEADER_OPERATOR,
    STOCK_AWAL_TANK,
    STOCK_AWAL_QTY,
    STOCK_AWAL_PRODUCT,
    ACTIVITY_TIME,
    ACTIVITY_DESC,
    ACTIVITY_QTY,
    STOCK_AKHIR_TANK,
    STOCK_AKHIR_QTY,
    STOCK_AKHIR_PRODUCT,
    NOTE
}

data class PhotoValidationFlag(
    val code: String,
    val message: String,
    val suggestedValue: String = ""
)

data class PhotoReportHeader(
    val hari: String = "",
    val tanggal: String = "",
    val shift: String = "",
    val operatorName: String = "",
    val autoFilledFields: List<String> = emptyList(),
    val uncertainFields: List<String> = emptyList(),
    val resolvedFields: List<String> = emptyList()
)

data class PhotoStockRow(
    val id: String,
    val tankNumber: String = "",
    val isLocalTank: Boolean = true,
    val productAndNote: String = "",
    val qtyOrLevel: String = "",
    val hasUncertain: Boolean = false,
    val wasCorrected: Boolean = false,
    val originalStruckText: String = "",
    val validationFlags: List<PhotoValidationFlag> = emptyList(),
    val isResolved: Boolean = false
)

data class PhotoActivityRow(
    val id: String,
    val timeText: String = "",
    val activityText: String = "",
    val qtyText: String = "",
    val hasUncertain: Boolean = false,
    val wasCorrected: Boolean = false,
    val originalStruckText: String = "",
    val validationFlags: List<PhotoValidationFlag> = emptyList(),
    val isResolved: Boolean = false
)

data class PhotoNoteRow(
    val id: String,
    val text: String = "",
    val hasUncertain: Boolean = false,
    val wasCorrected: Boolean = false,
    val originalStruckText: String = "",
    val isResolved: Boolean = false
)

data class QuickCheckItem(
    val key: String,
    val targetType: QuickCheckTargetType,
    val rowId: String? = null,
    val sectionLabel: String,
    val fieldLabel: String,
    val currentValue: String,
    val contextSummary: String,
    val reasons: List<String>,
    val originalStruckText: String = "",
    val suggestedValue: String = "",
    val quickChoices: List<String> = emptyList()
)

data class PhotoShiftReportRecord(
    val id: String,
    val sectionId: String = OperatorSection.DEFAULT_SECTION_ID,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val status: String = PhotoReportJobStatus.QUEUED_OFFLINE.name,
    val photoPaths: List<String> = emptyList(),
    val header: PhotoReportHeader = PhotoReportHeader(),
    val stockAwalRows: List<PhotoStockRow> = emptyList(),
    val activityRows: List<PhotoActivityRow> = emptyList(),
    val stockAkhirRows: List<PhotoStockRow> = emptyList(),
    val notes: List<PhotoNoteRow> = emptyList(),
    val jpgPath: String = "",
    val isVerified: Boolean = false,
    val isPlaceholderSample: Boolean = false,
    val errorMessage: String = ""
) {
    val jobStatus: PhotoReportJobStatus
        get() = runCatching { PhotoReportJobStatus.valueOf(status) }
            .getOrDefault(PhotoReportJobStatus.QUEUED_OFFLINE)

    fun extractQuickCheckItems(): List<QuickCheckItem> {
        val items = mutableListOf<QuickCheckItem>()

        // 1. Header fields that were auto-filled or contain [?]
        fun checkHeaderField(
            fieldKey: String,
            target: QuickCheckTargetType,
            label: String,
            value: String,
            presets: List<String>
        ) {
            if (fieldKey in header.resolvedFields) return
            val isAuto = fieldKey in header.autoFilledFields
            val isUncertain = fieldKey in header.uncertainFields || value.contains("[?]") || value.isBlank()
            if (!isAuto && !isUncertain) return
            val reasons = buildList {
                if (isUncertain) add("Tulisan kepala laporan tidak jelas [?]")
                if (isAuto) add("Diisi otomatis dari jam HP / sesi login")
            }
            items.add(
                QuickCheckItem(
                    key = "header_$fieldKey",
                    targetType = target,
                    sectionLabel = "Kepala Laporan",
                    fieldLabel = label,
                    currentValue = value,
                    contextSummary = listOf(header.hari, header.tanggal, header.shift, header.operatorName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    reasons = reasons,
                    quickChoices = presets
                )
            )
        }

        checkHeaderField(
            fieldKey = "hari",
            target = QuickCheckTargetType.HEADER_HARI,
            label = "Hari",
            value = header.hari,
            presets = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        )
        checkHeaderField(
            fieldKey = "tanggal",
            target = QuickCheckTargetType.HEADER_TANGGAL,
            label = "Tanggal",
            value = header.tanggal,
            presets = emptyList()
        )
        checkHeaderField(
            fieldKey = "shift",
            target = QuickCheckTargetType.HEADER_SHIFT,
            label = "Shift",
            value = header.shift,
            presets = listOf("Shift 1", "Shift 2", "Shift 3", "Pagi", "Sore", "Malam")
        )
        checkHeaderField(
            fieldKey = "operatorName",
            target = QuickCheckTargetType.HEADER_OPERATOR,
            label = "Operator",
            value = header.operatorName,
            presets = emptyList()
        )

        // 2. Stock Awal rows needing review
        stockAwalRows.forEachIndexed { idx, row ->
            if (row.isResolved) return@forEachIndexed
            val tankUncertain = row.tankNumber.contains("[?]")
            val qtyUncertain = row.qtyOrLevel.contains("[?]")
            val prodUncertain = row.productAndNote.contains("[?]")
            val tankFlag = row.validationFlags.firstOrNull { it.code == PhotoReportValidator.CODE_EXTERNAL_TANK }
            val qtyFlag = row.validationFlags.firstOrNull { it.code == PhotoReportValidator.CODE_STOCK_AWAL_ONE_DIGIT_DIFF }
            val needsCheck = row.hasUncertain || row.wasCorrected || tankUncertain || qtyUncertain ||
                prodUncertain || row.validationFlags.isNotEmpty()
            if (!needsCheck) return@forEachIndexed

            val contextText = "Baris ${idx + 1}: ${row.tankNumber.ifBlank { "-" }} • ${row.productAndNote.ifBlank { "-" }} • ${row.qtyOrLevel.ifBlank { "-" }}"

            if (tankUncertain || tankFlag != null) {
                items.add(
                    QuickCheckItem(
                        key = "awal_tank_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AWAL_TANK,
                        rowId = row.id,
                        sectionLabel = "Stok Awal",
                        fieldLabel = "No. Tangki (${row.tankNumber.ifBlank { "?" }})",
                        currentValue = row.tankNumber,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (tankUncertain) add("Nomor tangki bertanda [?]")
                            if (tankFlag != null) add(tankFlag.message)
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = PhotoReportValidator.LOCAL_TANK_LABELS
                    )
                )
            }

            if (qtyUncertain || row.wasCorrected || qtyFlag != null || (row.hasUncertain && !tankUncertain && !prodUncertain)) {
                items.add(
                    QuickCheckItem(
                        key = "awal_qty_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AWAL_QTY,
                        rowId = row.id,
                        sectionLabel = "Stok Awal • ${row.tankNumber.ifBlank { "Baris ${idx + 1}" }}",
                        fieldLabel = "Qty / Level Stok Awal",
                        currentValue = row.qtyOrLevel,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (qtyUncertain || row.hasUncertain) add("Angka tidak terbaca jelas [?]")
                            if (row.wasCorrected) add("Ada coretan & penggantian di lembar")
                            if (qtyFlag != null) add(qtyFlag.message)
                        },
                        originalStruckText = row.originalStruckText,
                        suggestedValue = qtyFlag?.suggestedValue.orEmpty(),
                        quickChoices = listOf("Empty", "-")
                    )
                )
            }

            if (prodUncertain) {
                items.add(
                    QuickCheckItem(
                        key = "awal_prod_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AWAL_PRODUCT,
                        rowId = row.id,
                        sectionLabel = "Stok Awal • ${row.tankNumber.ifBlank { "Baris ${idx + 1}" }}",
                        fieldLabel = "Produk / Keterangan",
                        currentValue = row.productAndNote,
                        contextSummary = contextText,
                        reasons = listOf("Produk / catatan bertanda [?]"),
                        originalStruckText = row.originalStruckText,
                        quickChoices = COMMON_PRODUCT_CHOICES
                    )
                )
            }
        }

        // 3. Log Aktivitas rows needing review
        activityRows.forEachIndexed { idx, row ->
            if (row.isResolved) return@forEachIndexed
            val timeUncertain = row.timeText.contains("[?]")
            val descUncertain = row.activityText.contains("[?]")
            val qtyUncertain = row.qtyText.contains("[?]")
            val timeFlag = row.validationFlags.firstOrNull { it.code == PhotoReportValidator.CODE_TIME_ORDER_INVALID }
            val needsCheck = row.hasUncertain || row.wasCorrected || timeUncertain || descUncertain ||
                qtyUncertain || row.validationFlags.isNotEmpty()
            if (!needsCheck) return@forEachIndexed

            val contextText = "Aktivitas ${idx + 1}: ${row.timeText.ifBlank { "-" }} • ${row.activityText.ifBlank { "-" }} • ${row.qtyText.ifBlank { "-" }}"

            if (timeUncertain || timeFlag != null) {
                items.add(
                    QuickCheckItem(
                        key = "act_time_${row.id}",
                        targetType = QuickCheckTargetType.ACTIVITY_TIME,
                        rowId = row.id,
                        sectionLabel = "Log Aktivitas #${idx + 1}",
                        fieldLabel = "Jam Aktivitas",
                        currentValue = row.timeText,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (timeUncertain) add("Jam tidak terbaca jelas [?]")
                            if (timeFlag != null) add(timeFlag.message)
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = listOf("07:00", "08:00", "15:00", "23:00", "-")
                    )
                )
            }

            val addedQtyForCorrected = row.wasCorrected && row.qtyText.isNotBlank()
            if (qtyUncertain || addedQtyForCorrected) {
                items.add(
                    QuickCheckItem(
                        key = "act_qty_${row.id}",
                        targetType = QuickCheckTargetType.ACTIVITY_QTY,
                        rowId = row.id,
                        sectionLabel = "Log Aktivitas #${idx + 1}",
                        fieldLabel = "Qty Aktivitas",
                        currentValue = row.qtyText,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (qtyUncertain) add("Angka qty bertanda [?]")
                            if (row.wasCorrected) add("Ada coretan & penggantian di lembar")
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = listOf("-", "Empty")
                    )
                )
            }

            if (descUncertain || ((row.hasUncertain || row.wasCorrected) && !timeUncertain && !qtyUncertain && !addedQtyForCorrected && timeFlag == null)) {
                items.add(
                    QuickCheckItem(
                        key = "act_desc_${row.id}",
                        targetType = QuickCheckTargetType.ACTIVITY_DESC,
                        rowId = row.id,
                        sectionLabel = "Log Aktivitas #${idx + 1}",
                        fieldLabel = "Uraian Aktivitas",
                        currentValue = row.activityText,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (descUncertain || row.hasUncertain) add("Tulisan uraian bertanda [?]")
                            if (row.wasCorrected) add("Ada coretan & penggantian di lembar")
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = COMMON_ACTIVITY_TOKENS
                    )
                )
            }
        }

        // 4. Stock Akhir rows needing review
        stockAkhirRows.forEachIndexed { idx, row ->
            if (row.isResolved) return@forEachIndexed
            val tankUncertain = row.tankNumber.contains("[?]")
            val qtyUncertain = row.qtyOrLevel.contains("[?]")
            val prodUncertain = row.productAndNote.contains("[?]")
            val tankFlag = row.validationFlags.firstOrNull { it.code == PhotoReportValidator.CODE_EXTERNAL_TANK }
            val needsCheck = row.hasUncertain || row.wasCorrected || tankUncertain || qtyUncertain ||
                prodUncertain || row.validationFlags.isNotEmpty()
            if (!needsCheck) return@forEachIndexed

            val contextText = "Baris ${idx + 1}: ${row.tankNumber.ifBlank { "-" }} • ${row.productAndNote.ifBlank { "-" }} • ${row.qtyOrLevel.ifBlank { "-" }}"

            if (tankUncertain || tankFlag != null) {
                items.add(
                    QuickCheckItem(
                        key = "akhir_tank_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AKHIR_TANK,
                        rowId = row.id,
                        sectionLabel = "Stok Akhir",
                        fieldLabel = "No. Tangki (${row.tankNumber.ifBlank { "?" }})",
                        currentValue = row.tankNumber,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (tankUncertain) add("Nomor tangki bertanda [?]")
                            if (tankFlag != null) add(tankFlag.message)
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = PhotoReportValidator.LOCAL_TANK_LABELS
                    )
                )
            }

            if (qtyUncertain || row.wasCorrected || (row.hasUncertain && !tankUncertain && !prodUncertain)) {
                items.add(
                    QuickCheckItem(
                        key = "akhir_qty_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AKHIR_QTY,
                        rowId = row.id,
                        sectionLabel = "Stok Akhir • ${row.tankNumber.ifBlank { "Baris ${idx + 1}" }}",
                        fieldLabel = "Qty / Level Stok Akhir",
                        currentValue = row.qtyOrLevel,
                        contextSummary = contextText,
                        reasons = buildList {
                            if (qtyUncertain || row.hasUncertain) add("Angka tidak terbaca jelas [?]")
                            if (row.wasCorrected) add("Ada coretan & penggantian di lembar")
                        },
                        originalStruckText = row.originalStruckText,
                        quickChoices = listOf("Empty", "-")
                    )
                )
            }

            if (prodUncertain) {
                items.add(
                    QuickCheckItem(
                        key = "akhir_prod_${row.id}",
                        targetType = QuickCheckTargetType.STOCK_AKHIR_PRODUCT,
                        rowId = row.id,
                        sectionLabel = "Stok Akhir • ${row.tankNumber.ifBlank { "Baris ${idx + 1}" }}",
                        fieldLabel = "Produk / Keterangan",
                        currentValue = row.productAndNote,
                        contextSummary = contextText,
                        reasons = listOf("Produk / catatan bertanda [?]"),
                        originalStruckText = row.originalStruckText,
                        quickChoices = COMMON_PRODUCT_CHOICES
                    )
                )
            }
        }

        // 5. Notes needing review
        notes.forEachIndexed { idx, note ->
            if (note.isResolved) return@forEachIndexed
            if (note.hasUncertain || note.wasCorrected || note.text.contains("[?]")) {
                items.add(
                    QuickCheckItem(
                        key = "note_${note.id}",
                        targetType = QuickCheckTargetType.NOTE,
                        rowId = note.id,
                        sectionLabel = "Catatan #${idx + 1}",
                        fieldLabel = "Catatan / Nb.",
                        currentValue = note.text,
                        contextSummary = note.text,
                        reasons = buildList {
                            if (note.hasUncertain || note.text.contains("[?]")) add("Catatan bertanda [?]")
                            if (note.wasCorrected) add("Ada coretan & penggantian di lembar")
                        },
                        originalStruckText = note.originalStruckText,
                        quickChoices = COMMON_ACTIVITY_TOKENS
                    )
                )
            }
        }

        return items
    }

    fun applyQuickCheckEdit(item: QuickCheckItem, newValue: String): PhotoShiftReportRecord {
        val cleanedValue = newValue.trim()
        val stillUncertain = cleanedValue.contains("[?]")
        return when (item.targetType) {
            QuickCheckTargetType.HEADER_HARI -> copy(
                header = header.copy(
                    hari = cleanedValue,
                    autoFilledFields = header.autoFilledFields - "hari",
                    uncertainFields = header.uncertainFields - "hari",
                    resolvedFields = (header.resolvedFields + "hari").distinct()
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.HEADER_TANGGAL -> copy(
                header = header.copy(
                    tanggal = cleanedValue,
                    autoFilledFields = header.autoFilledFields - "tanggal",
                    uncertainFields = header.uncertainFields - "tanggal",
                    resolvedFields = (header.resolvedFields + "tanggal").distinct()
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.HEADER_SHIFT -> copy(
                header = header.copy(
                    shift = cleanedValue,
                    autoFilledFields = header.autoFilledFields - "shift",
                    uncertainFields = header.uncertainFields - "shift",
                    resolvedFields = (header.resolvedFields + "shift").distinct()
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.HEADER_OPERATOR -> copy(
                header = header.copy(
                    operatorName = cleanedValue,
                    autoFilledFields = header.autoFilledFields - "operatorName",
                    uncertainFields = header.uncertainFields - "operatorName",
                    resolvedFields = (header.resolvedFields + "operatorName").distinct()
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AWAL_TANK -> copy(
                stockAwalRows = stockAwalRows.map { row ->
                    if (row.id == item.rowId) {
                        val isLocal = PhotoReportValidator.isLocalUnitTank(cleanedValue)
                        val remainingFlags = row.validationFlags.filterNot { it.code == PhotoReportValidator.CODE_EXTERNAL_TANK }
                        val rowClean = !stillUncertain && !row.qtyOrLevel.contains("[?]") &&
                            !row.productAndNote.contains("[?]") && remainingFlags.isEmpty()
                        row.copy(
                            tankNumber = cleanedValue,
                            isLocalTank = isLocal,
                            hasUncertain = stillUncertain || row.qtyOrLevel.contains("[?]") || row.productAndNote.contains("[?]"),
                            validationFlags = remainingFlags,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AWAL_QTY -> copy(
                stockAwalRows = stockAwalRows.map { row ->
                    if (row.id == item.rowId) {
                        val remainingFlags = row.validationFlags.filterNot { it.code == PhotoReportValidator.CODE_STOCK_AWAL_ONE_DIGIT_DIFF }
                        val rowClean = !stillUncertain && !row.tankNumber.contains("[?]") &&
                            !row.productAndNote.contains("[?]") && remainingFlags.isEmpty()
                        row.copy(
                            qtyOrLevel = cleanedValue,
                            hasUncertain = stillUncertain || row.tankNumber.contains("[?]") || row.productAndNote.contains("[?]"),
                            wasCorrected = false,
                            validationFlags = remainingFlags,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AWAL_PRODUCT -> copy(
                stockAwalRows = stockAwalRows.map { row ->
                    if (row.id == item.rowId) {
                        val rowClean = !stillUncertain && !row.tankNumber.contains("[?]") &&
                            !row.qtyOrLevel.contains("[?]") && row.validationFlags.isEmpty()
                        row.copy(
                            productAndNote = cleanedValue,
                            hasUncertain = stillUncertain || row.tankNumber.contains("[?]") || row.qtyOrLevel.contains("[?]"),
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.ACTIVITY_TIME -> copy(
                activityRows = activityRows.map { row ->
                    if (row.id == item.rowId) {
                        val remainingFlags = row.validationFlags.filterNot { it.code == PhotoReportValidator.CODE_TIME_ORDER_INVALID }
                        val rowClean = !stillUncertain && !row.activityText.contains("[?]") &&
                            !row.qtyText.contains("[?]") && remainingFlags.isEmpty()
                        row.copy(
                            timeText = cleanedValue,
                            hasUncertain = stillUncertain || row.activityText.contains("[?]") || row.qtyText.contains("[?]"),
                            validationFlags = remainingFlags,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.ACTIVITY_DESC -> copy(
                activityRows = activityRows.map { row ->
                    if (row.id == item.rowId) {
                        val rowClean = !stillUncertain && !row.timeText.contains("[?]") &&
                            !row.qtyText.contains("[?]") && row.validationFlags.isEmpty()
                        row.copy(
                            activityText = cleanedValue,
                            hasUncertain = stillUncertain || row.timeText.contains("[?]") || row.qtyText.contains("[?]"),
                            wasCorrected = false,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.ACTIVITY_QTY -> copy(
                activityRows = activityRows.map { row ->
                    if (row.id == item.rowId) {
                        val rowClean = !stillUncertain && !row.timeText.contains("[?]") &&
                            !row.activityText.contains("[?]") && row.validationFlags.isEmpty()
                        row.copy(
                            qtyText = cleanedValue,
                            hasUncertain = stillUncertain || row.timeText.contains("[?]") || row.activityText.contains("[?]"),
                            wasCorrected = false,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AKHIR_TANK -> copy(
                stockAkhirRows = stockAkhirRows.map { row ->
                    if (row.id == item.rowId) {
                        val isLocal = PhotoReportValidator.isLocalUnitTank(cleanedValue)
                        val remainingFlags = row.validationFlags.filterNot { it.code == PhotoReportValidator.CODE_EXTERNAL_TANK }
                        val rowClean = !stillUncertain && !row.qtyOrLevel.contains("[?]") &&
                            !row.productAndNote.contains("[?]") && remainingFlags.isEmpty()
                        row.copy(
                            tankNumber = cleanedValue,
                            isLocalTank = isLocal,
                            hasUncertain = stillUncertain || row.qtyOrLevel.contains("[?]") || row.productAndNote.contains("[?]"),
                            validationFlags = remainingFlags,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AKHIR_QTY -> copy(
                stockAkhirRows = stockAkhirRows.map { row ->
                    if (row.id == item.rowId) {
                        val rowClean = !stillUncertain && !row.tankNumber.contains("[?]") &&
                            !row.productAndNote.contains("[?]") && row.validationFlags.isEmpty()
                        row.copy(
                            qtyOrLevel = cleanedValue,
                            hasUncertain = stillUncertain || row.tankNumber.contains("[?]") || row.productAndNote.contains("[?]"),
                            wasCorrected = false,
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.STOCK_AKHIR_PRODUCT -> copy(
                stockAkhirRows = stockAkhirRows.map { row ->
                    if (row.id == item.rowId) {
                        val rowClean = !stillUncertain && !row.tankNumber.contains("[?]") &&
                            !row.qtyOrLevel.contains("[?]") && row.validationFlags.isEmpty()
                        row.copy(
                            productAndNote = cleanedValue,
                            hasUncertain = stillUncertain || row.tankNumber.contains("[?]") || row.qtyOrLevel.contains("[?]"),
                            isResolved = rowClean
                        )
                    } else row
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
            QuickCheckTargetType.NOTE -> copy(
                notes = notes.map { note ->
                    if (note.id == item.rowId) {
                        note.copy(
                            text = cleanedValue,
                            hasUncertain = stillUncertain,
                            wasCorrected = false,
                            isResolved = !stillUncertain
                        )
                    } else note
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    companion object {
        val COMMON_PRODUCT_CHOICES = listOf(
            "RPO", "RPS", "RHKO", "RHKL", "RHKS", "CBS", "MP", "SH", "MT", "Fb", "ok", "Empty", "-"
        )
        val COMMON_ACTIVITY_TOKENS = listOf(
            "TF", "Return", "RPO", "RPS", "RHKO", "RHKL", "RHKS", "CBS", "MP", "SH", "MT", "Fb", "ok"
        )
    }
}
