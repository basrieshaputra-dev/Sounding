package com.example.data.model

import com.example.data.CalibrationEngine
import com.example.data.local.SoundingLogEntity
import com.example.util.SoundingFormatters
import java.util.Calendar
import java.util.TimeZone

enum class DraftSubTab {
    SUMMARY_TF,
    DETAIL_TABLE
}

enum class TankGroup(val label: String) {
    PREBLEND("PREBLEND"),
    TOWERTANK("TOWERTANK & T.50")
}

enum class DraftShiftOption(
    val id: String,
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val durationHours: Int,
    val startDayOffset: Int = 0
) {
    PAGI(id = "PAGI", label = "Pagi", startHour = 8, startMinute = 0, durationHours = 8, startDayOffset = 0),
    SORE(id = "SORE", label = "Sore", startHour = 16, startMinute = 0, durationHours = 8, startDayOffset = 0),
    MALAM(id = "MALAM", label = "Malam", startHour = 0, startMinute = 0, durationHours = 8, startDayOffset = 1),
    D(id = "D", label = "D", startHour = 8, startMinute = 0, durationHours = 12, startDayOffset = 0),
    N(id = "N", label = "N", startHour = 20, startMinute = 0, durationHours = 12, startDayOffset = 0);

    val endHour: Int
        get() = (startHour + durationHours) % 24

    val endsNextDay: Boolean
        get() = startDayOffset > 0 || (startHour + durationHours) >= 24

    val formattedStartTime: String
        get() = String.format(java.util.Locale.US, "%02d:%02d", startHour, startMinute)

    val formattedEndTime: String
        get() = String.format(java.util.Locale.US, "%02d:%02d", endHour, startMinute)

    val formattedTimeRange: String
        get() = if (endsNextDay) {
            "$formattedStartTime – $formattedEndTime (H+1)"
        } else {
            "$formattedStartTime – $formattedEndTime"
        }

    companion object {
        fun fromRaw(raw: String?): DraftShiftOption? {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return null
            return entries.firstOrNull {
                it.id.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            }
        }
    }
}

data class SoundingPointDraft(
    val soundingCm: String = "",
    val tableLevelCm: String = "",
    val highLevelCm: String = "",
    val volumeL: String = "",
    val vcf: String = "",
    val density: String = "",
    val tempC: String = "",
    val quantityKg: String = "",
    val timestampLabel: String = "",
    val sourceLogId: Long? = null,
    val oilType: String = ""
) {
    val isEmptyOrDash: Boolean
        get() {
            val trimmed = quantityKg.trim()
            return trimmed.isEmpty() || trimmed == "-" || trimmed.equals("empty", ignoreCase = true)
        }
}

data class OilStockTotal(
    val oilType: String,
    val totalKg: Long
) {
    val totalTon: Double
        get() = totalKg / 1000.0
}

data class TankShiftDraftRow(
    val tankId: String,
    val group: TankGroup,
    val oilType: String = "",
    val sAwal: SoundingPointDraft = SoundingPointDraft(),
    val sAkhir: SoundingPointDraft = SoundingPointDraft(),
    val summaryNote: String = "",
    val detailNote: String = "",
    val isManuallyEdited: Boolean = false
)

data class ShiftReportDraft(
    val dateLabel: String = "",
    val timeLabel: String = "",
    val operatorName: String = "",
    val shiftName: String = "",
    val shiftStartEpochMs: Long = 0L,
    val editDeadlineEpochMs: Long = 0L,
    val nbNote: String = "",
    val transfers: List<TransferLogItem> = emptyList(),
    val tankRows: List<TankShiftDraftRow> = emptyList()
)

object ShiftDraftEngine {

    private const val MILLIS_PER_HOUR = 3_600_000L

    val PREBLEND_TANKS = listOf("T.101", "T.111", "T.102", "T.112", "T.121", "T.122")
    val TOWERTANK_TANKS = listOf("T.171", "T.172", "T.173", "T.174", "T.176", "T.177", "T.50")
    val ALL_STANDARD_TANKS = PREBLEND_TANKS + TOWERTANK_TANKS

    fun computeShiftWindow(
        dateLabel: String,
        shiftName: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val shift = DraftShiftOption.fromRaw(shiftName) ?: return 0L to 0L
        val dateUtcMillis = SoundingFormatters.parseReportDateToUtcMillis(dateLabel)
            ?: return 0L to 0L
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = dateUtcMillis
        }
        val localStart = Calendar.getInstance(timeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                shift.startHour,
                shift.startMinute,
                0
            )
            set(Calendar.MILLISECOND, 0)
            if (shift.startDayOffset != 0) {
                add(Calendar.DAY_OF_MONTH, shift.startDayOffset)
            }
        }
        val startMs = localStart.timeInMillis
        val localEnd = (localStart.clone() as Calendar).apply {
            add(Calendar.HOUR_OF_DAY, shift.durationHours)
        }
        val deadlineMs = localEnd.timeInMillis
        return startMs to deadlineMs
    }

    fun resolveEditDeadlineEpochMs(
        draft: ShiftReportDraft,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val (_, computedDeadline) = computeShiftWindow(draft.dateLabel, draft.shiftName, timeZone)
        if (computedDeadline > 0L) return computedDeadline
        return draft.editDeadlineEpochMs.coerceAtLeast(0L)
    }

    fun isDraftEditLocked(
        draft: ShiftReportDraft,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val deadlineMs = resolveEditDeadlineEpochMs(draft, timeZone)
        return deadlineMs > 0L && nowEpochMs > deadlineMs
    }

    fun createInitialDraft(
        logs: List<SoundingLogEntity>,
        defaultOperator: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ShiftReportDraft {
        val refEpoch = logs.firstOrNull()?.createdAtEpochMs?.takeIf { it > 0L } ?: nowEpochMs
        val initialRows = ALL_STANDARD_TANKS.map { tankId ->
            val group = if (tankId in PREBLEND_TANKS) TankGroup.PREBLEND else TankGroup.TOWERTANK
            buildTankRowFromLogs(tankId = tankId, group = group, tankLogsNewestFirst = logs.filter { it.tankId == tankId })
        }
        return ShiftReportDraft(
            dateLabel = "",
            timeLabel = SoundingFormatters.formatLocalTime(refEpoch),
            operatorName = "",
            shiftName = "",
            shiftStartEpochMs = 0L,
            editDeadlineEpochMs = 0L,
            nbNote = "",
            transfers = emptyList(),
            tankRows = initialRows
        )
    }

    /**
     * Merges the latest History logs into an existing draft.
     * - If [forceOverwriteManual] is false, rows with `isManuallyEdited == true` are preserved.
     * - Always ensures all 13 standard tanks exist in canonical logbook order.
     */
    fun syncDraftWithHistory(
        current: ShiftReportDraft,
        logs: List<SoundingLogEntity>,
        defaultOperator: String = "",
        forceOverwriteManual: Boolean = false
    ): ShiftReportDraft {
        val existingByTank = current.tankRows.associateBy { it.tankId }
        val logsByTank = logs.groupBy { it.tankId }

        val updatedRows = ALL_STANDARD_TANKS.map { tankId ->
            val group = if (tankId in PREBLEND_TANKS) TankGroup.PREBLEND else TankGroup.TOWERTANK
            val existing = existingByTank[tankId]
            val tankLogs = logsByTank[tankId].orEmpty()

            if (existing != null && existing.isManuallyEdited && !forceOverwriteManual) {
                existing.copy(group = group)
            } else {
                buildTankRowFromLogs(tankId = tankId, group = group, tankLogsNewestFirst = tankLogs)
            }
        }

        val refEpoch = logs.firstOrNull()?.createdAtEpochMs?.takeIf { it > 0L } ?: System.currentTimeMillis()
        val resolvedTime = current.timeLabel.ifBlank { SoundingFormatters.formatLocalTime(refEpoch) }

        return current.copy(
            dateLabel = current.dateLabel,
            timeLabel = resolvedTime,
            operatorName = current.operatorName,
            tankRows = updatedRows
        )
    }

    fun buildTankRowFromLogs(
        tankId: String,
        group: TankGroup,
        tankLogsNewestFirst: List<SoundingLogEntity>
    ): TankShiftDraftRow {
        if (tankLogsNewestFirst.isEmpty()) {
            return TankShiftDraftRow(
                tankId = tankId,
                group = group,
                oilType = "",
                sAwal = SoundingPointDraft(quantityKg = "-"),
                sAkhir = SoundingPointDraft(quantityKg = "-"),
                summaryNote = "",
                detailNote = "",
                isManuallyEdited = false
            )
        }

        // Chronological order: earliest log is S Awal, latest log is S Akhir
        val chronological = tankLogsNewestFirst.sortedWith(
            compareBy<SoundingLogEntity> { it.createdAtEpochMs }.thenBy { it.id }
        )
        val earliest = chronological.first()
        val latest = chronological.last()

        val sAwalPoint = toSoundingPoint(earliest)
        val sAkhirPoint = toSoundingPoint(latest)

        val resolvedOil = CalibrationEngine.normalizeProductName(
            latest.product.ifBlank { earliest.product }
        )
        val resolvedSummaryNote = latest.note.trim().ifBlank { earliest.note.trim() }
        val resolvedDetailNote = when {
            chronological.size == 1 -> "Tidak ada pergerakan"
            earliest.stockKg == latest.stockKg -> "Tidak ada pergerakan"
            else -> ""
        }

        return TankShiftDraftRow(
            tankId = tankId,
            group = group,
            oilType = resolvedOil,
            sAwal = sAwalPoint,
            sAkhir = sAkhirPoint,
            summaryNote = resolvedSummaryNote,
            detailNote = resolvedDetailNote,
            isManuallyEdited = false
        )
    }

    fun toSoundingPoint(log: SoundingLogEntity): SoundingPointDraft {
        val timeText = if (log.createdAtEpochMs > 0L) {
            SoundingFormatters.formatLocalTime(log.createdAtEpochMs)
        } else {
            ""
        }
        val qtyFormatted = SoundingFormatters.formatIndonesianInteger(log.stockKg)
        val normalizedOil = CalibrationEngine.normalizeProductName(log.product)
        if (log.isManualKg) {
            return SoundingPointDraft(
                soundingCm = "-",
                tableLevelCm = "-",
                highLevelCm = "-",
                volumeL = "-",
                vcf = "-",
                density = "-",
                tempC = "-",
                quantityKg = qtyFormatted,
                timestampLabel = timeText,
                sourceLogId = log.id,
                oilType = normalizedOil
            )
        }
        return SoundingPointDraft(
            soundingCm = SoundingFormatters.formatCompact(log.sounding),
            tableLevelCm = SoundingFormatters.formatCompact(log.tableLevel),
            highLevelCm = SoundingFormatters.formatCompact(log.highLevel),
            volumeL = SoundingFormatters.formatIndonesianNumber(log.totalVol),
            vcf = SoundingFormatters.formatFixed(log.vcf, 6).trimEnd('0').trimEnd('.'),
            density = SoundingFormatters.formatFixed(log.density, 4),
            tempC = SoundingFormatters.formatCompact(log.temp),
            quantityKg = qtyFormatted,
            timestampLabel = timeText,
            sourceLogId = log.id,
            oilType = normalizedOil
        )
    }

    /**
     * Parses Indonesian-formatted or plain numeric kg strings (e.g. "63.974", "63974", "19.840")
     * while returning 0L for "-", "Empty", or blank values.
     */
    fun parseQuantityKg(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "-" || trimmed.equals("empty", ignoreCase = true)) {
            return 0L
        }
        val cleaned = trimmed
            .replace("kg", "", ignoreCase = true)
            .replace(" ", "")
        val dotParts = cleaned.split('.')
        val normalized = if (dotParts.size >= 2 && dotParts.drop(1).all { it.length == 3 && it.all(Char::isDigit) }) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned.replace(",", ".")
        }
        return normalized.toDoubleOrNull()?.let { kotlin.math.round(it).toLong() }?.coerceAtLeast(0L) ?: 0L
    }

    fun formatQuantityDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "-"
        if (trimmed == "-") return "-"
        if (trimmed.equals("empty", ignoreCase = true)) return "Empty"
        val parsed = parseQuantityKg(trimmed)
        return if (parsed > 0L || trimmed == "0") {
            SoundingFormatters.formatIndonesianInteger(parsed)
        } else {
            trimmed
        }
    }

    fun resolveInitialOilType(row: TankShiftDraftRow): String {
        val pointOil = CalibrationEngine.normalizeProductName(row.sAwal.oilType)
        if (pointOil.isNotEmpty()) return pointOil
        return CalibrationEngine.normalizeProductName(row.oilType)
    }

    fun resolveFinalOilType(row: TankShiftDraftRow): String {
        val pointOil = CalibrationEngine.normalizeProductName(row.sAkhir.oilType)
        if (pointOil.isNotEmpty()) return pointOil
        return CalibrationEngine.normalizeProductName(row.oilType)
    }

    /**
     * Groups initial stock (Stok Awal) quantities by Jenis Oil for filled tanks only (quantity > 0 kg).
     * Grouping is case-insensitive while preserving the first encountered canonical label.
     */
    fun summarizeInitialOilTotals(
        rows: List<TankShiftDraftRow>,
        group: TankGroup? = TankGroup.PREBLEND
    ): List<OilStockTotal> {
        val orderedTotals = LinkedHashMap<String, Pair<String, Long>>()
        rows
            .filter { group == null || it.group == group }
            .forEach { row ->
                val qtyKg = parseQuantityKg(row.sAwal.quantityKg)
                if (qtyKg <= 0L) return@forEach
                val oilLabel = resolveInitialOilType(row).trim()
                if (oilLabel.isEmpty()) return@forEach
                val key = oilLabel.uppercase(java.util.Locale.ROOT)
                val existing = orderedTotals[key]
                if (existing == null) {
                    orderedTotals[key] = oilLabel to qtyKg
                } else {
                    orderedTotals[key] = existing.first to (existing.second + qtyKg)
                }
            }
        return orderedTotals.values.map { (label, kg) ->
            OilStockTotal(oilType = label, totalKg = kg)
        }
    }

    fun totalInitialKg(rows: List<TankShiftDraftRow>, group: TankGroup? = null): Long {
        return rows
            .filter { group == null || it.group == group }
            .sumOf { parseQuantityKg(it.sAwal.quantityKg) }
    }

    fun totalFinalKg(rows: List<TankShiftDraftRow>, group: TankGroup? = null): Long {
        return rows
            .filter { group == null || it.group == group }
            .sumOf { parseQuantityKg(it.sAkhir.quantityKg) }
    }

    fun computeRowDeltaKg(row: TankShiftDraftRow): Long? {
        val startBlank = row.sAwal.isEmptyOrDash
        val endBlank = row.sAkhir.isEmptyOrDash
        if (startBlank && endBlank) return null
        val startKg = parseQuantityKg(row.sAwal.quantityKg)
        val endKg = parseQuantityKg(row.sAkhir.quantityKg)
        val diff = endKg - startKg
        return if (diff == 0L) null else diff
    }
}
