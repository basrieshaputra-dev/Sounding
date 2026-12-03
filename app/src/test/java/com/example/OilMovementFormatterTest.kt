package com.example

import com.example.data.model.OilMovementCatalog
import com.example.data.model.OilMovementFormatter
import com.example.data.model.OilMovementReportState
import com.example.data.model.OilReceiveEntry
import com.example.data.model.OilReturnEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class OilMovementFormatterTest {

    private fun utcMidnight(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, 0, 0, 0)
        }.timeInMillis
    }

    @Test
    fun formatFullIndonesianDate_matchesExpectedPattern() {
        val thursdayDec3 = utcMidnight(2026, Calendar.DECEMBER, 3)
        assertEquals(
            "Kamis, 03 Desember 2026",
            OilMovementFormatter.formatFullIndonesianDate(thursdayDec3)
        )
    }

    @Test
    fun normalizeTankNo_formatsDigitsAndVariantsConsistently() {
        assertEquals("T.145", OilMovementFormatter.normalizeTankNo("145"))
        assertEquals("T.145", OilMovementFormatter.normalizeTankNo("t.145"))
        assertEquals("T.145", OilMovementFormatter.normalizeTankNo("T145"))
        assertEquals("T.150", OilMovementFormatter.normalizeTankNo("  t 150  "))
        assertEquals("T.50", OilMovementFormatter.normalizeTankNo("T.50"))
        assertEquals("MT2", OilMovementFormatter.normalizeTankNo("mt2"))
        assertEquals("", OilMovementFormatter.normalizeTankNo("   "))
    }

    @Test
    fun parseAndFormatQuantityKg_handlesPlainAndDottedDigits() {
        assertEquals(24765L, OilMovementFormatter.parseQuantityKg("24765"))
        assertEquals(250567L, OilMovementFormatter.parseQuantityKg("250.567"))
        assertNull(OilMovementFormatter.parseQuantityKg("0"))
        assertNull(OilMovementFormatter.parseQuantityKg(""))
        assertEquals("24.765 Kg", OilMovementFormatter.formatQuantityKg(24765L))
        assertEquals("250.567 Kg", OilMovementFormatter.formatQuantityKg(250567L))
    }

    @Test
    fun catalogs_containAllRequiredOilTypes() {
        assertEquals(
            listOf("RBDPO", "RBDPS", "RHKS", "RHKO", "RHKL"),
            OilMovementCatalog.RECEIVE_OIL_TYPES
        )
        assertEquals(
            listOf("RBDPO", "RBDPS", "RHKS", "RHKO", "RHKL", "CBS flushing"),
            OilMovementCatalog.RETURN_OIL_TYPES
        )
    }

    @Test
    fun formatWhatsAppReport_alignsAllColonsVerticallyAcrossBothSections() {
        val dateMs = utcMidnight(2026, Calendar.DECEMBER, 3)
        val state = OilMovementReportState(
            receiveDateUtcMillis = dateMs,
            returnDateUtcMillis = dateMs,
            receiveEntries = listOf(
                OilReceiveEntry(id = "1", oilType = "RHKO", tankNo = "145", quantityKg = 24765L),
                OilReceiveEntry(id = "2", oilType = "RHKS", tankNo = "T.134", quantityKg = 76332L),
                OilReceiveEntry(id = "3", oilType = "RBDPO", tankNo = "T.185", quantityKg = 250567L)
            ),
            returnEntries = listOf(
                OilReturnEntry(id = "4", oilType = "RHKO", sourceTankNo = "111", targetTankNo = "150", quantityKg = 7611L),
                OilReturnEntry(id = "5", oilType = "RBDPO", sourceTankNo = "T.173", targetTankNo = "T.731", quantityKg = 67823L),
                OilReturnEntry(id = "6", oilType = "CBS flushing", sourceTankNo = "50", targetTankNo = "145", quantityKg = 45913L)
            )
        )

        val formatted = OilMovementFormatter.formatWhatsAppReport(state)
        assertTrue(formatted.startsWith("```\n"))
        assertTrue(formatted.endsWith("\n```"))

        val lines = formatted.lines()
        assertTrue(lines.contains("Data terima Oil Kamis, 03 Desember 2026"))
        assertTrue(lines.contains("Data return Oil Kamis, 03 Desember 2026"))

        val dataLines = lines.filter { it.contains(" : ") }
        assertEquals(6, dataLines.size)

        // Every single colon (:) across Terima Oil and Return Oil must align at the exact same column
        val colonPositions = dataLines.map { it.indexOf(':') }.distinct()
        assertEquals(1, colonPositions.size)
        assertEquals(27, colonPositions.first())

        assertTrue(dataLines.any { it.startsWith("RHKO T.145") && it.endsWith(": 24.765 Kg") })
        assertTrue(dataLines.any { it.startsWith("RHKS T.134") && it.endsWith(": 76.332 Kg") })
        assertTrue(dataLines.any { it.startsWith("RBDPO T.185") && it.endsWith(": 250.567 Kg") })
        assertTrue(dataLines.any { it.startsWith("RHKO T.111 -> T.150") && it.endsWith(": 7.611 Kg") })
        assertTrue(dataLines.any { it.startsWith("RBDPO T.173 -> T.731") && it.endsWith(": 67.823 Kg") })
        assertTrue(dataLines.any { it == "CBS FLUSHING T.50 -> T.145 : 45.913 Kg" })
    }

    @Test
    fun formatWhatsAppReport_handlesReceiveOnlyReturnOnlyAndEmpty() {
        val dateMs = utcMidnight(2026, Calendar.DECEMBER, 3)

        assertEquals(
            "",
            OilMovementFormatter.formatWhatsAppReport(
                OilMovementReportState(
                    receiveDateUtcMillis = dateMs,
                    returnDateUtcMillis = dateMs
                )
            )
        )

        val receiveOnly = OilMovementFormatter.formatWhatsAppReport(
            OilMovementReportState(
                receiveDateUtcMillis = dateMs,
                returnDateUtcMillis = dateMs,
                receiveEntries = listOf(
                    OilReceiveEntry(id = "1", oilType = "RHKO", tankNo = "T.145", quantityKg = 24765L)
                )
            )
        )
        assertTrue(receiveOnly.contains("Data terima Oil Kamis, 03 Desember 2026"))
        assertTrue(!receiveOnly.contains("Data return Oil"))
        assertTrue(receiveOnly.contains("RHKO T.145             : 24.765 Kg"))

        val returnOnly = OilMovementFormatter.formatWhatsAppReport(
            OilMovementReportState(
                receiveDateUtcMillis = dateMs,
                returnDateUtcMillis = dateMs,
                returnEntries = listOf(
                    OilReturnEntry(id = "2", oilType = "RHKO", sourceTankNo = "T.111", targetTankNo = "T.150", quantityKg = 7611L)
                )
            )
        )
        assertTrue(!returnOnly.contains("Data terima Oil"))
        assertTrue(returnOnly.contains("Data return Oil Kamis, 03 Desember 2026"))
        assertTrue(returnOnly.contains("RHKO T.111 -> T.150    : 7.611 Kg"))
    }
}
