package com.example.data.model

import com.example.util.SoundingFormatters
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Data models and WhatsApp monospace report formatter for daily Preblend
 * Terima Oil (oil receipt) and Return Oil entries.
 */
data class OilReceiveEntry(
    val id: String = UUID.randomUUID().toString(),
    val oilType: String = "",
    val tankNo: String = "",
    val quantityKg: Long = 0L
)

data class OilReturnEntry(
    val id: String = UUID.randomUUID().toString(),
    val oilType: String = "",
    val sourceTankNo: String = "",
    val targetTankNo: String = "",
    val quantityKg: Long = 0L
)

data class OilMovementReportState(
    val receiveDateUtcMillis: Long = SoundingFormatters.todayLocalAsUtcMidnightMillis(),
    val returnDateUtcMillis: Long = SoundingFormatters.todayLocalAsUtcMidnightMillis(),
    val receiveEntries: List<OilReceiveEntry> = emptyList(),
    val returnEntries: List<OilReturnEntry> = emptyList()
) {
    val hasAnyEntries: Boolean
        get() = receiveEntries.isNotEmpty() || returnEntries.isNotEmpty()

    val totalReceiveKg: Long
        get() = receiveEntries.sumOf { it.quantityKg }

    val totalReturnKg: Long
        get() = returnEntries.sumOf { it.quantityKg }
}

object OilMovementCatalog {
    val RECEIVE_OIL_TYPES: List<String> = listOf(
        "RBDPO",
        "RBDPS",
        "RHKS",
        "RHKO",
        "RHKL"
    )

    val RETURN_OIL_TYPES: List<String> = listOf(
        "RBDPO",
        "RBDPS",
        "RHKS",
        "RHKO",
        "RHKL",
        "CBS flushing"
    )
}

object OilMovementFormatter {

    private const val MIN_LABEL_COLUMN_WIDTH = 22

    private val INDONESIAN_DAYS = arrayOf(
        "Minggu",
        "Senin",
        "Selasa",
        "Rabu",
        "Kamis",
        "Jumat",
        "Sabtu"
    )

    private val INDONESIAN_MONTHS_FULL = arrayOf(
        "Januari",
        "Februari",
        "Maret",
        "April",
        "Mei",
        "Juni",
        "Juli",
        "Agustus",
        "September",
        "Oktober",
        "November",
        "Desember"
    )

    /**
     * Formats UTC midnight epoch milliseconds to full Indonesian date style,
     * e.g. "Kamis, 03 Desember 2026".
     */
    fun formatFullIndonesianDate(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getTimeZone("UTC")
    ): String {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
        }
        val dayName = INDONESIAN_DAYS[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val dayOfMonth = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))
        val monthName = INDONESIAN_MONTHS_FULL[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        return "$dayName, $dayOfMonth $monthName $year"
    }

    /**
     * Normalizes tank number input:
     * - "145" -> "T.145"
     * - "t145" / "T 145" / "t.145" -> "T.145"
     * - "T.145" -> "T.145"
     * - Other alphanumeric names (e.g. "MT2") -> "MT2"
     */
    fun normalizeTankNo(raw: String): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""
        val digitsOnly = Regex("^\\d+[A-Za-z]?$")
        if (digitsOnly.matches(trimmed)) {
            return "T.${trimmed.uppercase(Locale.ROOT)}"
        }
        val tPrefixed = Regex("^[Tt]\\.?\\s*(\\d+[A-Za-z]?)$")
        val match = tPrefixed.matchEntire(trimmed)
        if (match != null) {
            return "T.${match.groupValues[1].uppercase(Locale.ROOT)}"
        }
        return trimmed.uppercase(Locale.ROOT)
    }

    /**
     * Parses a user-entered Kg string (supporting plain digits or Indonesian thousand separators)
     * into a positive whole-number Long, or null if empty/invalid.
     */
    fun parseQuantityKg(raw: String): Long? {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return digits.toLongOrNull()?.takeIf { it > 0L }
    }

    fun formatQuantityKg(quantityKg: Long): String {
        return "${SoundingFormatters.formatIndonesianInteger(quantityKg.coerceAtLeast(0L))} Kg"
    }

    private fun buildReceiveLeftLabel(entry: OilReceiveEntry): String {
        val oil = entry.oilType.trim().uppercase(Locale.ROOT)
        val tank = normalizeTankNo(entry.tankNo)
        return listOf(oil, tank).filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun buildReturnLeftLabel(entry: OilReturnEntry): String {
        val oil = entry.oilType.trim().uppercase(Locale.ROOT)
        val src = normalizeTankNo(entry.sourceTankNo)
        val dst = normalizeTankNo(entry.targetTankNo)
        val route = when {
            src.isNotEmpty() && dst.isNotEmpty() -> "$src -> $dst"
            src.isNotEmpty() -> src
            dst.isNotEmpty() -> dst
            else -> ""
        }
        return listOf(oil, route).filter { it.isNotEmpty() }.joinToString(" ")
    }

    /**
     * Generates the inner report body (without triple-backtick fences) with
     * strictly aligned vertical colons (:) across both Terima Oil and Return Oil sections.
     */
    fun formatReportBody(state: OilMovementReportState): String {
        if (!state.hasAnyEntries) return ""

        val receiveLabels = state.receiveEntries.map { buildReceiveLeftLabel(it) }
        val returnLabels = state.returnEntries.map { buildReturnLeftLabel(it) }
        val maxLabelWidth = maxOf(
            MIN_LABEL_COLUMN_WIDTH,
            (receiveLabels + returnLabels).maxOfOrNull { it.length } ?: MIN_LABEL_COLUMN_WIDTH
        )

        val sections = mutableListOf<String>()

        if (state.receiveEntries.isNotEmpty()) {
            val receiveDate = formatFullIndonesianDate(state.receiveDateUtcMillis)
            val lines = buildList {
                add("Data terima Oil $receiveDate")
                add("")
                state.receiveEntries.forEachIndexed { index, entry ->
                    val left = receiveLabels[index].padEnd(maxLabelWidth, ' ')
                    add("$left : ${formatQuantityKg(entry.quantityKg)}")
                }
            }
            sections.add(lines.joinToString("\n"))
        }

        if (state.returnEntries.isNotEmpty()) {
            val returnDate = formatFullIndonesianDate(state.returnDateUtcMillis)
            val lines = buildList {
                add("Data return Oil $returnDate")
                add("")
                state.returnEntries.forEachIndexed { index, entry ->
                    val left = returnLabels[index].padEnd(maxLabelWidth, ' ')
                    add("$left : ${formatQuantityKg(entry.quantityKg)}")
                }
            }
            sections.add(lines.joinToString("\n"))
        }

        return sections.joinToString("\n\n")
    }

    /**
     * Generates the WhatsApp monospace fenced report (```...```).
     * Returns empty string when there are no entries.
     */
    fun formatWhatsAppReport(state: OilMovementReportState): String {
        val body = formatReportBody(state)
        if (body.isEmpty()) return ""
        return "```\n$body\n```"
    }
}
