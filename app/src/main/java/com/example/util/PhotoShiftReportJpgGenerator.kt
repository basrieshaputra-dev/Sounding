package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.DisplayPreferences
import com.example.data.model.OperatorSection
import com.example.data.photoreport.PhotoActivityRow
import com.example.data.photoreport.PhotoShiftReportRecord
import com.example.data.photoreport.PhotoStockRow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Renders a crisp 1080px portrait JPG for "Laporan Serah Terima Shift" (JPEG quality 90).
 * Reuses app bundled fonts (plus_jakarta_sans, jetbrains_mono), ic_company_logo,
 * and existing FileProvider cacheDir/reports/ path.
 */
object PhotoShiftReportJpgGenerator {

    const val IMAGE_WIDTH_PX = 1080
    const val JPEG_QUALITY = 90

    private const val COLOR_BG_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_INK_PRIMARY = 0xFF111827.toInt()
    private const val COLOR_INK_SECONDARY = 0xFF374151.toInt()
    private const val COLOR_ROW_ALT = 0xFFF3F4F6.toInt()
    private const val COLOR_TABLE_HEAD_BG = 0xFFE5E7EB.toInt()
    private const val COLOR_BRAND_NAVY = 0xFF123C35.toInt()
    private const val COLOR_BRAND_ACCENT = 0xFF167A60.toInt()
    private const val COLOR_BORDER = 0xFFD1D5DB.toInt()
    private const val COLOR_WATERMARK = 0x38B91C1C // Semi-transparent crimson red

    private const val WATERMARK_TEXT = "DRAF – belum diverifikasi"
    private const val FOOTER_CREDIT_TEXT = "Deployed by Basri Syaputra • ID 11536"

    fun renderAndSave(
        context: Context,
        record: PhotoShiftReportRecord,
        showDraftWatermark: Boolean = !record.isVerified
    ): File {
        val bitmap = renderBitmap(context, record, showDraftWatermark)
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val suffix = if (showDraftWatermark) "draft" else "final"
        val outFile = File(reportsDir, "laporan_serah_terima_${record.id}_${suffix}_${System.currentTimeMillis()}.jpg")
        try {
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
            }
        } finally {
            bitmap.recycle()
        }

        // Remove older cached JPG for this same record to avoid stale cache bloat
        if (record.jpgPath.isNotBlank() && record.jpgPath != outFile.absolutePath) {
            runCatching { File(record.jpgPath).delete() }
        }
        return outFile
    }

    fun renderBitmap(
        context: Context,
        record: PhotoShiftReportRecord,
        showDraftWatermark: Boolean = !record.isVerified
    ): Bitmap {
        val displayPrefs = DisplayPreferences.current(context)
        val bodyPx = displayPrefs.jpgFontSize.bodyPx
        val fontBoost = bodyPx - 28f
        val showLogoAndIdentity = displayPrefs.showJpgLogoAndIdentity

        val sansRegular = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val sansBold = Typeface.create(sansRegular, Typeface.BOLD)
        val monoRegular = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val monoBold = Typeface.create(monoRegular, Typeface.BOLD)

        val width = IMAGE_WIDTH_PX
        val margin = 44f
        val contentW = width - margin * 2f

        // Paints (>= 28px or 32px readable sans-serif & monospace on 1080px canvas)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BRAND_NAVY
            typeface = sansBold
            textSize = 40f + fontBoost
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BRAND_ACCENT
            typeface = sansBold
            textSize = bodyPx
        }
        val metaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_SECONDARY
            typeface = sansBold
            textSize = bodyPx
        }
        val metaValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            typeface = sansBold
            textSize = bodyPx + 1f
        }
        val sectionHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = sansBold
            textSize = bodyPx + 2f
        }
        val colHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            typeface = sansBold
            textSize = bodyPx
        }
        val bodySansPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            typeface = sansRegular
            textSize = bodyPx
        }
        val bodyMonoBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            typeface = monoBold
            textSize = bodyPx
        }
        val bodyMonoRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_PRIMARY
            typeface = monoBold
            textSize = bodyPx
            textAlign = Paint.Align.RIGHT
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK_SECONDARY
            typeface = sansBold
            textSize = bodyPx
            textAlign = Paint.Align.CENTER
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            strokeWidth = 1.5f
        }

        // Column widths for Stock tables (Tank | Produk / Catatan | Qty / Level)
        val stockColTankW = 190f
        val stockColQtyW = 280f
        val stockColProdW = contentW - stockColTankW - stockColQtyW

        // Column widths for Log Aktivitas (Jam | Uraian Aktivitas | Qty)
        val actColTimeW = 240f
        val actColQtyW = 210f
        val actColDescW = contentW - actColTimeW - actColQtyW

        val lineHeight = bodyPx + 10f
        val cellPadV = 18f
        val cellPadH = 16f

        data class MeasuredStockRow(
            val row: PhotoStockRow,
            val tankLines: List<String>,
            val prodLines: List<String>,
            val qtyLines: List<String>,
            val height: Float
        )

        data class MeasuredActivityRow(
            val row: PhotoActivityRow,
            val timeLines: List<String>,
            val descLines: List<String>,
            val qtyLines: List<String>,
            val height: Float
        )

        fun measureStockRows(rows: List<PhotoStockRow>): List<MeasuredStockRow> {
            return rows.map { r ->
                val tankDisplay = r.tankNumber.ifBlank { "-" }
                val prodDisplay = r.productAndNote.ifBlank { "-" }
                val qtyDisplay = r.qtyOrLevel.ifBlank { "-" }
                val tLines = wrapText(tankDisplay, bodyMonoBoldPaint, stockColTankW - cellPadH * 2)
                val pLines = wrapText(prodDisplay, bodySansPaint, stockColProdW - cellPadH * 2)
                val qLines = wrapText(qtyDisplay, bodyMonoBoldPaint, stockColQtyW - cellPadH * 2)
                val maxLines = maxOf(tLines.size, pLines.size, qLines.size, 1)
                MeasuredStockRow(r, tLines, pLines, qLines, maxLines * lineHeight + cellPadV * 2)
            }
        }

        fun measureActivityRows(rows: List<PhotoActivityRow>): List<MeasuredActivityRow> {
            return rows.map { r ->
                val timeDisplay = r.timeText.ifBlank { "-" }
                val descDisplay = r.activityText.ifBlank { "-" }
                val qtyDisplay = r.qtyText.ifBlank { "-" }
                val tLines = wrapText(timeDisplay, bodyMonoBoldPaint, actColTimeW - cellPadH * 2)
                val dLines = wrapText(descDisplay, bodySansPaint, actColDescW - cellPadH * 2)
                val qLines = wrapText(qtyDisplay, bodyMonoBoldPaint, actColQtyW - cellPadH * 2)
                val maxLines = maxOf(tLines.size, dLines.size, qLines.size, 1)
                MeasuredActivityRow(r, tLines, dLines, qLines, maxLines * lineHeight + cellPadV * 2)
            }
        }

        val measuredAwal = measureStockRows(record.stockAwalRows)
        val measuredAct = measureActivityRows(record.activityRows)
        val measuredAkhir = measureStockRows(record.stockAkhirRows)
        val measuredNotes = record.notes.map { note ->
            wrapText("• ${note.text}", bodySansPaint, contentW - cellPadH * 2)
        }

        val topBarH = 16f
        val headerBlockH = if (showLogoAndIdentity) 148f + fontBoost * 2f else 112f + fontBoost * 2f
        val metaBlockH = 168f + fontBoost * 3f
        val sectionBannerH = 60f + fontBoost
        val tableHeaderH = 56f + fontBoost
        val emptyRowH = 68f + fontBoost
        val sectionGap = 28f

        val awalTableH = sectionBannerH + tableHeaderH +
            (if (measuredAwal.isEmpty()) emptyRowH else measuredAwal.sumOf { it.height.toDouble() }.toFloat())
        val actTableH = sectionBannerH + tableHeaderH +
            (if (measuredAct.isEmpty()) emptyRowH else measuredAct.sumOf { it.height.toDouble() }.toFloat())
        val akhirTableH = sectionBannerH + tableHeaderH +
            (if (measuredAkhir.isEmpty()) emptyRowH else measuredAkhir.sumOf { it.height.toDouble() }.toFloat())
        val notesBlockH = if (measuredNotes.isEmpty()) 0f else {
            val linesTotal = measuredNotes.sumOf { max(it.size, 1) }
            sectionBannerH + linesTotal * lineHeight + cellPadV * 2 + sectionGap
        }
        val footerBlockH = if (showLogoAndIdentity) 88f + fontBoost else 24f

        val totalHeight = (
            topBarH + 28f + headerBlockH + 20f + metaBlockH + sectionGap +
                awalTableH + sectionGap +
                actTableH + sectionGap +
                akhirTableH + sectionGap +
                notesBlockH +
                footerBlockH + 24f
            ).toInt().coerceAtLeast(1200)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(COLOR_BG_WHITE)

        // Top solid brand bar
        canvas.drawRect(0f, 0f, width.toFloat(), topBarH, Paint().apply { color = COLOR_BRAND_NAVY })

        var y = topBarH + 28f

        // Header with optional company logo on right
        val logoSize = if (showLogoAndIdentity) 112f else 0f
        if (showLogoAndIdentity) {
            val logoRect = RectF(width - margin - logoSize, y + 6f, width - margin, y + 6f + logoSize)
            canvas.drawRoundRect(logoRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawRoundRect(logoRect, 18f, 18f, borderPaint)
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_company_logo)?.let { logoBmp ->
                val pad = 10f
                canvas.drawBitmap(
                    logoBmp,
                    null,
                    RectF(logoRect.left + pad, logoRect.top + pad, logoRect.right - pad, logoRect.bottom - pad),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                logoBmp.recycle()
            }
        }

        val sectionTitle = OperatorSection.fromId(record.sectionId).label
        val headerTextMaxW = contentW - (if (showLogoAndIdentity) logoSize + 24f else 0f)
        canvas.drawText(
            truncateSingleLine("Laporan Serah Terima Shift", titlePaint, headerTextMaxW),
            margin,
            y + 48f,
            titlePaint
        )
        if (showLogoAndIdentity) {
            canvas.drawText(
                truncateSingleLine("E - TXT  •  Bagian $sectionTitle", subtitlePaint, headerTextMaxW),
                margin,
                y + 92f + fontBoost,
                subtitlePaint
            )
        }
        val baseStatusTag = if (showDraftWatermark) "STATUS: DRAF (BELUM DIVERIFIKASI)" else "STATUS: TERVERIFIKASI"
        val statusTag = if (record.isPlaceholderSample) {
            "$baseStatusTag • CONTOH (OCR GEMINI BUTUH FIREBASE)"
        } else {
            baseStatusTag
        }
        val statusY = if (showLogoAndIdentity) y + 132f + fontBoost * 2f else y + 92f + fontBoost
        canvas.drawText(
            truncateSingleLine(
                statusTag,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = sansBold
                    textSize = 26f + fontBoost * 0.5f
                },
                headerTextMaxW
            ),
            margin,
            statusY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (showDraftWatermark) 0xFFB91C1C.toInt() else COLOR_BRAND_ACCENT
                typeface = sansBold
                textSize = 26f + fontBoost * 0.5f
            }
        )
        y += headerBlockH + 20f

        // Metadata box (Hari/Tanggal, Shift, Operator)
        val metaRect = RectF(margin, y, width - margin, y + metaBlockH)
        canvas.drawRoundRect(metaRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_ROW_ALT })
        canvas.drawRoundRect(metaRect, 14f, 14f, borderPaint)

        val hariTanggal = listOf(record.header.hari, record.header.tanggal)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "-" }
        val shiftDisplay = record.header.shift.ifBlank { "-" }
        val operatorDisplay = record.header.operatorName.ifBlank { "-" }

        val metaMidX = margin + contentW * 0.56f
        canvas.drawLine(metaMidX, y + 18f, metaMidX, y + metaBlockH - 18f, dividerPaint)

        canvas.drawText("Hari / Tanggal", margin + 20f, y + 42f, metaLabelPaint)
        canvas.drawText(
            truncateSingleLine(hariTanggal, metaValuePaint, metaMidX - margin - 36f),
            margin + 20f,
            y + 84f,
            metaValuePaint
        )
        canvas.drawText("Operator", margin + 20f, y + 126f, metaLabelPaint)
        canvas.drawText(
            truncateSingleLine(operatorDisplay, metaValuePaint, metaMidX - margin - 36f),
            margin + 170f,
            y + 126f,
            metaValuePaint
        )

        canvas.drawText("Shift", metaMidX + 22f, y + 42f, metaLabelPaint)
        canvas.drawText(
            truncateSingleLine(shiftDisplay, metaValuePaint, width - margin - metaMidX - 38f),
            metaMidX + 22f,
            y + 84f,
            metaValuePaint
        )
        canvas.drawText("Bagian", metaMidX + 22f, y + 126f, metaLabelPaint)
        canvas.drawText(
            truncateSingleLine(sectionTitle, metaValuePaint, width - margin - metaMidX - 150f),
            metaMidX + 140f,
            y + 126f,
            metaValuePaint
        )
        y += metaBlockH + sectionGap

        // Helper to draw Stock table (Stock Awal & Stock Akhir)
        fun drawStockTable(title: String, rows: List<MeasuredStockRow>, totalH: Float) {
            val tableRect = RectF(margin, y, width - margin, y + totalH)
            canvas.drawRoundRect(tableRect, 14f, 14f, Paint().apply { color = COLOR_BG_WHITE })

            // Section header banner
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BRAND_NAVY }
            canvas.drawRoundRect(RectF(margin, y, width - margin, y + sectionBannerH), 14f, 14f, bannerPaint)
            canvas.drawRect(margin, y + sectionBannerH - 14f, width - margin, y + sectionBannerH, bannerPaint)
            canvas.drawText(title, margin + 20f, y + 41f, sectionHeadPaint)

            var curY = y + sectionBannerH
            // Column headers
            canvas.drawRect(margin, curY, width - margin, curY + tableHeaderH, Paint().apply { color = COLOR_TABLE_HEAD_BG })
            canvas.drawText("Tangki", margin + cellPadH, curY + 38f, colHeadPaint)
            canvas.drawText("Produk / Keterangan", margin + stockColTankW + cellPadH, curY + 38f, colHeadPaint)
            val rightHeadPaint = Paint(colHeadPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("Qty / Level", width - margin - cellPadH, curY + 38f, rightHeadPaint)
            curY += tableHeaderH
            canvas.drawLine(margin, curY, width - margin, curY, dividerPaint)

            if (rows.isEmpty()) {
                canvas.drawText("- Tidak tercatat di lembar -", margin + cellPadH, curY + 44f, bodySansPaint)
                curY += emptyRowH
            } else {
                rows.forEachIndexed { idx, measured ->
                    if (idx % 2 == 1) {
                        canvas.drawRect(margin, curY, width - margin, curY + measured.height, Paint().apply { color = COLOR_ROW_ALT })
                    }
                    if (idx > 0) {
                        canvas.drawLine(margin, curY, width - margin, curY, dividerPaint)
                    }
                    val baseStart = curY + cellPadV + 26f
                    measured.tankLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, margin + cellPadH, baseStart + lIdx * lineHeight, bodyMonoBoldPaint)
                    }
                    measured.prodLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, margin + stockColTankW + cellPadH, baseStart + lIdx * lineHeight, bodySansPaint)
                    }
                    measured.qtyLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, width - margin - cellPadH, baseStart + lIdx * lineHeight, bodyMonoRightPaint)
                    }
                    curY += measured.height
                }
            }

            // Vertical column lines
            canvas.drawLine(margin + stockColTankW, y + sectionBannerH, margin + stockColTankW, y + totalH, dividerPaint)
            canvas.drawLine(width - margin - stockColQtyW, y + sectionBannerH, width - margin - stockColQtyW, y + totalH, dividerPaint)
            canvas.drawRoundRect(tableRect, 14f, 14f, borderPaint)
            y += totalH + sectionGap
        }

        // 1. STOCK AWAL
        drawStockTable("STOK AWAL PER TANGKI", measuredAwal, awalTableH)

        // 2. LOG AKTIVITAS
        run {
            val tableRect = RectF(margin, y, width - margin, y + actTableH)
            canvas.drawRoundRect(tableRect, 14f, 14f, Paint().apply { color = COLOR_BG_WHITE })

            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BRAND_ACCENT }
            canvas.drawRoundRect(RectF(margin, y, width - margin, y + sectionBannerH), 14f, 14f, bannerPaint)
            canvas.drawRect(margin, y + sectionBannerH - 14f, width - margin, y + sectionBannerH, bannerPaint)
            canvas.drawText("LOG AKTIVITAS", margin + 20f, y + 41f, sectionHeadPaint)

            var curY = y + sectionBannerH
            canvas.drawRect(margin, curY, width - margin, curY + tableHeaderH, Paint().apply { color = COLOR_TABLE_HEAD_BG })
            canvas.drawText("Jam", margin + cellPadH, curY + 38f, colHeadPaint)
            canvas.drawText("Aktivitas", margin + actColTimeW + cellPadH, curY + 38f, colHeadPaint)
            val rightHeadPaint = Paint(colHeadPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("Qty", width - margin - cellPadH, curY + 38f, rightHeadPaint)
            curY += tableHeaderH
            canvas.drawLine(margin, curY, width - margin, curY, dividerPaint)

            if (measuredAct.isEmpty()) {
                canvas.drawText("- Tidak ada catatan aktivitas -", margin + cellPadH, curY + 44f, bodySansPaint)
                curY += emptyRowH
            } else {
                measuredAct.forEachIndexed { idx, measured ->
                    if (idx % 2 == 1) {
                        canvas.drawRect(margin, curY, width - margin, curY + measured.height, Paint().apply { color = COLOR_ROW_ALT })
                    }
                    if (idx > 0) {
                        canvas.drawLine(margin, curY, width - margin, curY, dividerPaint)
                    }
                    val baseStart = curY + cellPadV + 26f
                    measured.timeLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, margin + cellPadH, baseStart + lIdx * lineHeight, bodyMonoBoldPaint)
                    }
                    measured.descLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, margin + actColTimeW + cellPadH, baseStart + lIdx * lineHeight, bodySansPaint)
                    }
                    measured.qtyLines.forEachIndexed { lIdx, line ->
                        canvas.drawText(line, width - margin - cellPadH, baseStart + lIdx * lineHeight, bodyMonoRightPaint)
                    }
                    curY += measured.height
                }
            }

            canvas.drawLine(margin + actColTimeW, y + sectionBannerH, margin + actColTimeW, y + actTableH, dividerPaint)
            canvas.drawLine(width - margin - actColQtyW, y + sectionBannerH, width - margin - actColQtyW, y + actTableH, dividerPaint)
            canvas.drawRoundRect(tableRect, 14f, 14f, borderPaint)
            y += actTableH + sectionGap
        }

        // 3. STOCK AKHIR
        drawStockTable("STOK AKHIR PER TANGKI", measuredAkhir, akhirTableH)

        // 4. Optional Notes
        if (measuredNotes.isNotEmpty()) {
            val blockH = notesBlockH - sectionGap
            val noteRect = RectF(margin, y, width - margin, y + blockH)
            canvas.drawRoundRect(noteRect, 14f, 14f, Paint().apply { color = COLOR_BG_WHITE })
            val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BRAND_NAVY }
            canvas.drawRoundRect(RectF(margin, y, width - margin, y + sectionBannerH), 14f, 14f, bannerPaint)
            canvas.drawRect(margin, y + sectionBannerH - 14f, width - margin, y + sectionBannerH, bannerPaint)
            canvas.drawText("CATATAN / NB.", margin + 20f, y + 41f, sectionHeadPaint)

            var lineY = y + sectionBannerH + cellPadV + 26f
            measuredNotes.forEach { lines ->
                lines.forEach { line ->
                    canvas.drawText(line, margin + cellPadH, lineY, bodySansPaint)
                    lineY += lineHeight
                }
            }
            canvas.drawRoundRect(noteRect, 14f, 14f, borderPaint)
            y += notesBlockH
        }

        // Footer (controlled by showJpgLogoAndIdentity preference)
        if (showLogoAndIdentity) {
            canvas.drawLine(margin, y + 8f, width - margin, y + 8f, dividerPaint)
            canvas.drawText(FOOTER_CREDIT_TEXT, width / 2f, y + 54f + fontBoost * 0.5f, footerPaint)
        }

        // Diagonal semi-transparent watermark until operator taps "Semua Benar"
        if (showDraftWatermark) {
            drawDraftWatermark(canvas, width.toFloat(), totalHeight.toFloat(), sansBold)
        }

        return bitmap
    }

    private fun drawDraftWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        sansBold: Typeface
    ) {
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WATERMARK
            typeface = sansBold
            textSize = 62f
            textAlign = Paint.Align.CENTER
        }
        val stepY = 520f
        var cy = 320f
        while (cy < height) {
            canvas.save()
            canvas.rotate(-28f, width / 2f, cy)
            canvas.drawText(WATERMARK_TEXT, width / 2f, cy, wmPaint)
            canvas.restore()
            cy += stepY
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("-")
        val result = mutableListOf<String>()
        for (paragraph in text.lines()) {
            if (paragraph.isBlank()) continue
            val words = paragraph.split(" ")
            val current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current.clear()
                    current.append(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                    if (paint.measureText(word) <= maxWidth) {
                        current.append(word)
                    } else {
                        // Break long token safely without clipping
                        var chunk = StringBuilder()
                        for (ch in word) {
                            if (paint.measureText(chunk.toString() + ch) > maxWidth && chunk.isNotEmpty()) {
                                result.add(chunk.toString())
                                chunk = StringBuilder()
                            }
                            chunk.append(ch)
                        }
                        if (chunk.isNotEmpty()) current.append(chunk)
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result.ifEmpty { listOf("-") }
    }

    private fun truncateSingleLine(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
