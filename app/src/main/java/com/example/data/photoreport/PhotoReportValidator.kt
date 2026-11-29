package com.example.data.photoreport

import java.util.Locale

/**
 * Lightweight, strictly non-destructive validation for extracted shift handover reports.
 * Never alters copied sheet text or numbers — only attaches warning flags for Periksa Cepat.
 */
object PhotoReportValidator {

    const val CODE_TIME_ORDER_INVALID = "TIME_ORDER_INVALID"
    const val CODE_EXTERNAL_TANK = "EXTERNAL_TANK"
    const val CODE_STOCK_AWAL_ONE_DIGIT_DIFF = "STOCK_AWAL_ONE_DIGIT_DIFF"

    val LOCAL_TANK_LABELS: List<String> = listOf(
        "T.101", "T.111", "T.102", "T.112", "T.121", "T.122",
        "T.171", "T.172", "T.173", "T.174", "T.176", "T.177", "T.50"
    )

    private val LOCAL_TANK_CODES: Set<String> = setOf(
        "101", "111", "102", "112", "121", "122",
        "171", "172", "173", "174", "176", "177", "50"
    )

    private val TIME_TOKEN_REGEX = Regex("""(\d{1,2})[:.](\d{2})""")
    private val NON_DIGIT_REGEX = Regex("""\D""")

    /**
     * Normalizes tank identifier ONLY for matching against local unit tank IDs or previous shift logs.
     * Never used to rewrite displayed verbatim text.
     */
    fun normalizeTankCodeForLookup(rawTank: String): String {
        val cleaned = rawTank.trim()
            .uppercase(Locale.US)
            .replace("[?]", "")
            .replace("TANGKI", "")
            .replace("TANK", "")
            .replace(" ", "")
            .replace(".", "")
            .replace("-", "")
            .replace("_", "")
        return if (cleaned.startsWith("T") && cleaned.length > 1 && cleaned[1].isDigit()) {
            cleaned.substring(1)
        } else {
            cleaned
        }
    }

    fun isLocalUnitTank(rawTank: String): Boolean {
        val code = normalizeTankCodeForLookup(rawTank)
        return code.isNotEmpty() && code in LOCAL_TANK_CODES
    }

    /**
     * Returns true when two numeric strings (digits only, >= 2 digits) have the exact same length
     * and differ in exactly 1 digit position (e.g., 18500 vs 18600 or 51825 vs 51325).
     */
    fun differsByExactlyOneDigit(currentRaw: String, previousRaw: String): Boolean {
        val curDigits = extractDigits(currentRaw)
        val prevDigits = extractDigits(previousRaw)
        if (curDigits.length < 2 || curDigits.length != prevDigits.length) return false
        var diffCount = 0
        for (i in curDigits.indices) {
            if (curDigits[i] != prevDigits[i]) {
                diffCount++
                if (diffCount > 1) return false
            }
        }
        return diffCount == 1
    }

    fun extractDigits(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains("[?]")) return ""
        return trimmed.replace(NON_DIGIT_REGEX, "")
    }

    /**
     * Parses a time token (HH:mm or HH.mm) into minutes since midnight [0..1440].
     * Accepts 24:00 / 24.00 as 1440 (common in shift reports like "24.00 - 05.35").
     */
    fun parseTimeMinutes(hourStr: String, minStr: String): Int? {
        val h = hourStr.toIntOrNull() ?: return null
        val m = minStr.toIntOrNull() ?: return null
        if (m !in 0..59) return null
        if (h == 24 && m == 0) return 24 * 60
        if (h !in 0..23) return null
        return h * 60 + m
    }

    private fun isOvernightShiftRollover(startMinutes: Int, endMinutes: Int): Boolean {
        // Legitimate overnight wrap: e.g., 22:00 -> 02:00, 23:30 -> 00:15, 24:00 -> 05:35
        return startMinutes >= 18 * 60 && endMinutes <= 8 * 60
    }

    /**
     * Runs non-destructive checks across Stock Awal, Log Aktivitas, and Stock Akhir.
     * @param previousShiftStockAkhirByCode map from normalized tank code (e.g. "101", "172") to previous shift's Stock Akhir verbatim text.
     */
    fun validateRecord(
        record: PhotoShiftReportRecord,
        previousShiftStockAkhirByCode: Map<String, String> = emptyMap()
    ): PhotoShiftReportRecord {
        val validatedAwal = record.stockAwalRows.map { row ->
            val tankCode = normalizeTankCodeForLookup(row.tankNumber)
            val isLocal = tankCode.isNotEmpty() && tankCode in LOCAL_TANK_CODES
            val flags = mutableListOf<PhotoValidationFlag>()

            if (row.tankNumber.isNotBlank() && !row.tankNumber.contains("[?]") && !isLocal) {
                flags.add(
                    PhotoValidationFlag(
                        code = CODE_EXTERNAL_TANK,
                        message = "Nomor tangki di luar 13 tangki unit lokal (tangki luar unit)"
                    )
                )
            }

            if (tankCode.isNotEmpty()) {
                val prevQty = previousShiftStockAkhirByCode[tankCode]
                if (!prevQty.isNullOrBlank() && differsByExactlyOneDigit(row.qtyOrLevel, prevQty)) {
                    flags.add(
                        PhotoValidationFlag(
                            code = CODE_STOCK_AWAL_ONE_DIGIT_DIFF,
                            message = "Stok Awal berbeda 1 digit dari Stok Akhir shift lalu ($prevQty)",
                            suggestedValue = prevQty
                        )
                    )
                }
            }

            row.copy(
                isLocalTank = isLocal,
                validationFlags = flags
            )
        }

        val validatedAkhir = record.stockAkhirRows.map { row ->
            val tankCode = normalizeTankCodeForLookup(row.tankNumber)
            val isLocal = tankCode.isNotEmpty() && tankCode in LOCAL_TANK_CODES
            val flags = mutableListOf<PhotoValidationFlag>()

            if (row.tankNumber.isNotBlank() && !row.tankNumber.contains("[?]") && !isLocal) {
                flags.add(
                    PhotoValidationFlag(
                        code = CODE_EXTERNAL_TANK,
                        message = "Nomor tangki di luar 13 tangki unit lokal (tangki luar unit)"
                    )
                )
            }

            row.copy(
                isLocalTank = isLocal,
                validationFlags = flags
            )
        }

        var prevStartMinutes: Int? = null
        val validatedActivities = record.activityRows.map { row ->
            val flags = mutableListOf<PhotoValidationFlag>()
            val matches = TIME_TOKEN_REGEX.findAll(row.timeText).toList()
            val parsedTimes = matches.mapNotNull { m ->
                parseTimeMinutes(m.groupValues[1], m.groupValues[2])
            }

            if (parsedTimes.size >= 2) {
                val startMin = parsedTimes[0]
                val endMin = parsedTimes[1]
                if (startMin > endMin && !isOvernightShiftRollover(startMin, endMin)) {
                    flags.add(
                        PhotoValidationFlag(
                            code = CODE_TIME_ORDER_INVALID,
                            message = "Jam mulai (${matches[0].value}) setelah jam selesai (${matches[1].value})"
                        )
                    )
                }
            }

            val currentStart = parsedTimes.firstOrNull()
            if (currentStart != null) {
                val prev = prevStartMinutes
                if (prev != null && currentStart < prev && !isOvernightShiftRollover(prev, currentStart)) {
                    flags.add(
                        PhotoValidationFlag(
                            code = CODE_TIME_ORDER_INVALID,
                            message = "Urutan jam (${matches.first().value}) mundur dari baris sebelumnya"
                        )
                    )
                }
                prevStartMinutes = currentStart
            }

            row.copy(validationFlags = flags)
        }

        return record.copy(
            stockAwalRows = validatedAwal,
            activityRows = validatedActivities,
            stockAkhirRows = validatedAkhir
        )
    }
}
