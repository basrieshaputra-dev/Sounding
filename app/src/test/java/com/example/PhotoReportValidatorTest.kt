package com.example

import com.example.data.photoreport.PhotoActivityRow
import com.example.data.photoreport.PhotoReportHeader
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoReportValidator
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.data.photoreport.PhotoStockRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoReportValidatorTest {

    @Test
    fun recognizesAll13LocalTanksWithoutMutatingText() {
        val localSamples = listOf(
            "T.101", "T.111", "T.102", "T.112", "T.121", "T.122",
            "T.171", "T.172", "T.173", "T.174", "T.176", "T.177", "T.50",
            "101", "t.172", "Tank 50"
        )
        localSamples.forEach { raw ->
            assertTrue("Expected $raw to be local unit tank", PhotoReportValidator.isLocalUnitTank(raw))
        }

        val externalSamples = listOf("185", "134", "147", "149", "145", "146", "T.185")
        externalSamples.forEach { raw ->
            assertFalse("Expected $raw to be external tank", PhotoReportValidator.isLocalUnitTank(raw))
        }

        val record = PhotoShiftReportRecord(
            id = "rec-1",
            status = PhotoReportJobStatus.READY_DRAFT.name,
            stockAwalRows = listOf(
                PhotoStockRow(id = "r1", tankNumber = "T.101", productAndNote = "RPO", qtyOrLevel = "18.500"),
                PhotoStockRow(id = "r2", tankNumber = "185", productAndNote = "TF RHKO", qtyOrLevel = "12.000")
            ),
            stockAkhirRows = listOf(
                PhotoStockRow(id = "r3", tankNumber = "147", productAndNote = "CBS", qtyOrLevel = "5.000")
            )
        )

        val validated = PhotoReportValidator.validateRecord(record)

        // Must never mutate verbatim tank strings
        assertEquals("T.101", validated.stockAwalRows[0].tankNumber)
        assertTrue(validated.stockAwalRows[0].isLocalTank)
        assertTrue(validated.stockAwalRows[0].validationFlags.isEmpty())

        assertEquals("185", validated.stockAwalRows[1].tankNumber)
        assertFalse(validated.stockAwalRows[1].isLocalTank)
        assertEquals(
            listOf(PhotoReportValidator.CODE_EXTERNAL_TANK),
            validated.stockAwalRows[1].validationFlags.map { it.code }
        )

        assertEquals("147", validated.stockAkhirRows[0].tankNumber)
        assertFalse(validated.stockAkhirRows[0].isLocalTank)
        assertEquals(
            listOf(PhotoReportValidator.CODE_EXTERNAL_TANK),
            validated.stockAkhirRows[0].validationFlags.map { it.code }
        )
    }

    @Test
    fun validatesTimeOrderIncludingOvernightShiftRollover() {
        val record = PhotoShiftReportRecord(
            id = "rec-time",
            status = PhotoReportJobStatus.READY_DRAFT.name,
            activityRows = listOf(
                PhotoActivityRow(id = "a1", timeText = "23:30 - 00:15", activityText = "TF RPO T.101", qtyText = "10 MT"),
                PhotoActivityRow(id = "a2", timeText = "00:30 - 02:00", activityText = "Sirkulasi RPS", qtyText = "-"),
                PhotoActivityRow(id = "a3", timeText = "24.00 - 05.35", activityText = "TF RHKO -> 185", qtyText = "25 MT")
            )
        )

        val validated = PhotoReportValidator.validateRecord(record)
        assertTrue(validated.activityRows[0].validationFlags.isEmpty())
        assertTrue(validated.activityRows[1].validationFlags.isEmpty())
        assertTrue(validated.activityRows[2].validationFlags.isEmpty())

        val invalidRecord = PhotoShiftReportRecord(
            id = "rec-time-bad",
            status = PhotoReportJobStatus.READY_DRAFT.name,
            activityRows = listOf(
                PhotoActivityRow(id = "b1", timeText = "08:00 - 09:30", activityText = "Start", qtyText = "-"),
                PhotoActivityRow(id = "b2", timeText = "14:30 - 13:00", activityText = "Start after end", qtyText = "-"),
                PhotoActivityRow(id = "b3", timeText = "11:00 - 12:00", activityText = "Backwards step", qtyText = "-")
            )
        )

        val validatedBad = PhotoReportValidator.validateRecord(invalidRecord)
        assertTrue(validatedBad.activityRows[0].validationFlags.isEmpty())
        assertTrue(
            validatedBad.activityRows[1].validationFlags.any { it.code == PhotoReportValidator.CODE_TIME_ORDER_INVALID }
        )
        assertTrue(
            validatedBad.activityRows[2].validationFlags.any { it.code == PhotoReportValidator.CODE_TIME_ORDER_INVALID }
        )
    }

    @Test
    fun detectsOneDigitStockAwalMismatchAgainstPreviousShift() {
        assertTrue(PhotoReportValidator.differsByExactlyOneDigit("18.600", "18.500"))
        assertTrue(PhotoReportValidator.differsByExactlyOneDigit("51825", "51325"))
        assertFalse(PhotoReportValidator.differsByExactlyOneDigit("18.500", "18.500"))
        assertFalse(PhotoReportValidator.differsByExactlyOneDigit("21.300", "18.500"))
        assertFalse(PhotoReportValidator.differsByExactlyOneDigit("18.[?]00", "18.500"))

        val prevShiftStockAkhir = mapOf(
            "101" to "18.500",
            "102" to "42.100",
            "111" to "15.000"
        )
        val record = PhotoShiftReportRecord(
            id = "rec-stock",
            status = PhotoReportJobStatus.READY_DRAFT.name,
            stockAwalRows = listOf(
                PhotoStockRow(id = "s1", tankNumber = "T.101", productAndNote = "RPO", qtyOrLevel = "18.600"),
                PhotoStockRow(id = "s2", tankNumber = "T.102", productAndNote = "RPS", qtyOrLevel = "42.100"),
                PhotoStockRow(id = "s3", tankNumber = "T.111", productAndNote = "RHKO", qtyOrLevel = "29.400")
            )
        )

        val validated = PhotoReportValidator.validateRecord(record, prevShiftStockAkhir)

        // T.101 differs by exactly 1 digit -> flagged with suggested value "18.500", original value untouched
        assertEquals("18.600", validated.stockAwalRows[0].qtyOrLevel)
        assertEquals(1, validated.stockAwalRows[0].validationFlags.size)
        assertEquals(
            PhotoReportValidator.CODE_STOCK_AWAL_ONE_DIGIT_DIFF,
            validated.stockAwalRows[0].validationFlags[0].code
        )
        assertEquals("18.500", validated.stockAwalRows[0].validationFlags[0].suggestedValue)

        // T.102 exact match -> no flag
        assertTrue(validated.stockAwalRows[1].validationFlags.isEmpty())

        // T.111 multi-digit difference -> no flag
        assertTrue(validated.stockAwalRows[2].validationFlags.isEmpty())
    }

    @Test
    fun quickCheckExtractsOnlyFlaggedItemsAndResolvesOnEdit() {
        val raw = PhotoShiftReportRecord(
            id = "rec-qc",
            status = PhotoReportJobStatus.READY_DRAFT.name,
            header = PhotoReportHeader(
                hari = "Rabu",
                tanggal = "29/11/2026",
                shift = "Shift 1",
                operatorName = "Basri",
                autoFilledFields = listOf("shift")
            ),
            stockAwalRows = listOf(
                PhotoStockRow(id = "clean", tankNumber = "T.101", productAndNote = "RPO", qtyOrLevel = "18.500"),
                PhotoStockRow(
                    id = "uncertain",
                    tankNumber = "T.102",
                    productAndNote = "RPS",
                    qtyOrLevel = "12.[?]50",
                    hasUncertain = true
                )
            ),
            activityRows = listOf(
                PhotoActivityRow(
                    id = "cleanAct",
                    timeText = "08:00 - 09:00",
                    activityText = "TF RPO T.101",
                    qtyText = "5 MT"
                ),
                PhotoActivityRow(
                    id = "struckAct",
                    timeText = "09:15 - 10:00",
                    activityText = "TF RHKO -> 185",
                    qtyText = "12 MT",
                    wasCorrected = true,
                    originalStruckText = "10 MT"
                )
            )
        )

        val items = raw.extractQuickCheckItems()
        // Should contain only: header shift (auto-filled), stock awal uncertain qty, activity struck qty
        assertEquals(3, items.size)
        assertTrue(items.none { it.rowId == "clean" || it.rowId == "cleanAct" })

        var updated = raw
        items.forEach { item ->
            val replacement = when (item.key) {
                "header_shift" -> "Shift 1"
                "awal_qty_uncertain" -> "12.450"
                "act_qty_struckAct" -> "12 MT"
                else -> item.currentValue
            }
            updated = updated.applyQuickCheckEdit(item, replacement)
        }

        assertTrue(updated.extractQuickCheckItems().isEmpty())
        assertEquals("12.450", updated.stockAwalRows[1].qtyOrLevel)
        assertTrue(updated.stockAwalRows[1].isResolved)
        assertEquals("12 MT", updated.activityRows[1].qtyText)
        assertTrue(updated.activityRows[1].isResolved)
    }
}
