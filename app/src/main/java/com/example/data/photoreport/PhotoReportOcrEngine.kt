package com.example.data.photoreport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.R
import com.example.data.firebase.AppCheckInitializer
import com.example.data.firebase.FirebaseSafeProvider
import com.example.data.local.OperatorPreferences
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PhotoReportExtractionOutput(
    val header: PhotoReportHeader,
    val stockAwalRows: List<PhotoStockRow>,
    val activityRows: List<PhotoActivityRow>,
    val stockAkhirRows: List<PhotoStockRow>,
    val notes: List<PhotoNoteRow> = emptyList(),
    val isPlaceholderSample: Boolean = false
)

/**
 * Multimodal OCR boundary for reading handwritten shift handover report photos (1-2 pages).
 * Backed by [GeminiPhotoReportOcrEngine] using Firebase AI Logic (Gemini 3.8 Flash).
 */
interface PhotoReportOcrEngine {
    suspend fun extractReport(
        context: Context,
        photoFiles: List<File>,
        sectionId: String,
        capturedAtEpochMs: Long = System.currentTimeMillis(),
        previousShiftStockAkhirByTank: Map<String, String> = emptyMap()
    ): PhotoReportExtractionOutput

    companion object {
        fun defaultEngine(): PhotoReportOcrEngine = GeminiPhotoReportOcrEngine
    }
}

/**
 * Real multimodal OCR engine powered by Firebase AI Logic (Gemini 3.8 Flash).
 * Enforces strict verbatim transcription of handwritten shift handover sheets
 * and structured JSON output via Schema.obj(...) + responseMimeType = "application/json".
 */
object GeminiPhotoReportOcrEngine : PhotoReportOcrEngine {

    private const val TAG = "GeminiPhotoReportOcr"
    private const val MODEL_NAME = "gemini-3.8-flash"
    private const val INFERENCE_TIMEOUT_MS = 60_000L

    private val stockRowSchema: Schema = Schema.obj(
        properties = mapOf(
            "tankNumber" to Schema.string(description = "Exact tank identifier as written on the sheet, e.g. T.101, T.50, 185, 147. Mark unreadable digits with [?]."),
            "productAndNote" to Schema.string(description = "Exact product shorthand and note verbatim as written, e.g. RPO, RPS, RHKO, RHKL, RHKS, CBS, MP, SH, MT, Fb, ok. Do NOT expand or translate."),
            "qtyOrLevel" to Schema.string(description = "Exact quantity/level/stock string as written without altering numbers or formatting. Mark unclear digits with [?]."),
            "hasUncertain" to Schema.boolean(description = "True if any text/number in this row is uncertain or contains [?]."),
            "wasCorrected" to Schema.boolean(description = "True if any value in this row was crossed out and replaced on the sheet."),
            "originalStruckText" to Schema.string(description = "Crossed-out original text if readable, otherwise empty string.")
        ),
        optionalProperties = listOf("originalStruckText")
    )

    private val activityRowSchema: Schema = Schema.obj(
        properties = mapOf(
            "timeText" to Schema.string(description = "Exact time or time range as written, e.g. 08:15 - 09:40 or 24.00 - 05.35. Mark unclear digits with [?]."),
            "activityText" to Schema.string(description = "Exact activity text verbatim, keeping all shorthand (TF, RPO, RPS, RHKO, RHKL, RHKS, MP, SH, MT, CBS, Fb) and external tank numbers (185, 134, 147, 149, 145, 146) untouched."),
            "qtyText" to Schema.string(description = "Exact quantity text if written, otherwise empty string or -."),
            "hasUncertain" to Schema.boolean(description = "True if any part of this activity row is uncertain or contains [?]."),
            "wasCorrected" to Schema.boolean(description = "True if text/number in this row was crossed out and replaced."),
            "originalStruckText" to Schema.string(description = "Crossed-out original text if readable, otherwise empty string.")
        ),
        optionalProperties = listOf("qtyText", "originalStruckText")
    )

    private val noteRowSchema: Schema = Schema.obj(
        properties = mapOf(
            "text" to Schema.string(description = "Exact note / Nb. line verbatim as written."),
            "hasUncertain" to Schema.boolean(description = "True if any part of this note is uncertain or contains [?]."),
            "wasCorrected" to Schema.boolean(description = "True if text was crossed out and replaced."),
            "originalStruckText" to Schema.string(description = "Crossed-out original text if readable, otherwise empty string.")
        ),
        optionalProperties = listOf("originalStruckText")
    )

    private val reportResponseSchema: Schema = Schema.obj(
        properties = mapOf(
            "header" to Schema.obj(
                properties = mapOf(
                    "hari" to Schema.string(description = "Day name as written on the sheet, or empty string if missing/unreadable."),
                    "tanggal" to Schema.string(description = "Date as written on the sheet, or empty string if missing/unreadable."),
                    "shift" to Schema.string(description = "Shift as written on the sheet, or empty string if missing/unreadable."),
                    "operatorName" to Schema.string(description = "Operator name as written on the sheet, or empty string if missing/unreadable."),
                    "uncertainFields" to Schema.array(
                        items = Schema.string(),
                        description = "List of header field keys among hari, tanggal, shift, operatorName that were unreadable or uncertain."
                    )
                ),
                optionalProperties = listOf("uncertainFields")
            ),
            "stockAwalRows" to Schema.array(
                items = stockRowSchema,
                description = "Stock Awal block rows in exact sheet order from Page 1 to Page 2."
            ),
            "activityRows" to Schema.array(
                items = activityRowSchema,
                description = "Activity log rows (jam, teks kegiatan, qty) in exact sheet order from Page 1 to Page 2."
            ),
            "stockAkhirRows" to Schema.array(
                items = stockRowSchema,
                description = "Stock Akhir block rows with notes in exact sheet order from Page 1 to Page 2."
            ),
            "notes" to Schema.array(
                items = noteRowSchema,
                description = "Additional handwritten notes / Nb. at the bottom of the sheet in exact order."
            )
        ),
        optionalProperties = listOf("notes")
    )

    @Volatile
    private var cachedModelAppName: String? = null

    @Volatile
    private var cachedModel: GenerativeModel? = null

    private fun resolveModel(context: Context): GenerativeModel {
        val appContext = context.applicationContext
        val app: FirebaseApp = FirebaseSafeProvider.getApp(appContext)
            ?: throw IllegalStateException(
                appContext.getString(R.string.photo_report_error_firebase_unavailable)
            )
        AppCheckInitializer.configureAppCheck(appContext, null)

        val existing = cachedModel
        if (existing != null && cachedModelAppName == app.name) {
            return existing
        }

        return synchronized(this) {
            val rechecked = cachedModel
            if (rechecked != null && cachedModelAppName == app.name) {
                rechecked
            } else {
                Firebase.ai(app = app).generativeModel(
                    modelName = MODEL_NAME,
                    generationConfig = generationConfig {
                        temperature = 0.0f
                        responseMimeType = "application/json"
                        responseSchema = reportResponseSchema
                    }
                ).also { created ->
                    cachedModel = created
                    cachedModelAppName = app.name
                }
            }
        }
    }

    private const val STRICT_VERBATIM_PROMPT = """
Kamu adalah sistem OCR presisi tinggi untuk lembar Laporan Serah Terima Shift pabrik minyak sawit/refinery.
Baca semua halaman foto secara berurutan (Halaman 1 lalu Halaman 2 jika ada) dan keluarkan JSON sesuai skema.

ATURAN KETAT PEMBACAAN (WAJIB DIPATUHI):
1. SALIN APA ADANYA (STRICT VERBATIM): Jangan menerjemahkan, memperluas, merapikan ejaan, atau mengoreksi singkatan dan istilah lapangan. Contoh: TF, RPO, RPS, RHKO, RHKL, RHKS, MP, SH, MT, CBS, Fb, ok, Empty, dsb. HARUS tetap persis seperti tertulis di lembar.
2. JANGAN MENGUBAH ANGKA, JAM, ATAU NOMOR TANGKI: Salin angka persis sebagaimana tertulis (termasuk titik/koma, format jam 24.00 - 05.35 atau 08:15 - 09:30). Jangan menghitung ulang atau memperbaiki angka yang tampak salah.
3. TULISAN TIDAK TERBACA JELAS: Beri tanda [?] tepat pada bagian/digit yang ragu atau tidak terbaca jelas, dan set hasUncertain = true.
4. TEKS DICORET: Abaikan teks yang dicoret dan gunakan nilai penggantinya sebagai nilai utama, tetapi WAJIB set wasCorrected = true dan isi originalStruckText jika teks coretannya masih bisa dibaca.
5. URUTAN & SUSUNAN BARIS: Pertahankan urutan baris persis dari atas ke bawah sesuai lembar asli (lanjutkan dari Halaman 1 ke Halaman 2 tanpa mengacak atau menggabung).
6. TANGKI LOKAL VS TANGKI PLANT LAIN:
   - Tangki lokal unit yang dikenal: T.101, T.111, T.102, T.112, T.121, T.122, T.171, T.172, T.173, T.174, T.176, T.177, T.50.
   - Nomor tangki lain (misalnya 185, 134, 147, 149, 145, 146) adalah tangki di plant lain — tulis persis apa adanya tanpa mengubah atau menambah awalan T. jika tidak tertulis.
7. KEPALA LAPORAN (hari, tanggal, shift, operatorName): Salin persis dari lembar. Jika kosong atau tidak terbaca sama sekali, kosongkan stringnya (atau beri tanda [?]) dan masukkan nama field ke uncertainFields agar aplikasi mengisi otomatis dari jam HP dan sesi login.
"""

    override suspend fun extractReport(
        context: Context,
        photoFiles: List<File>,
        sectionId: String,
        capturedAtEpochMs: Long,
        previousShiftStockAkhirByTank: Map<String, String>
    ): PhotoReportExtractionOutput {
        val bitmaps = mutableListOf<Bitmap>()
        return try {
            for (file in photoFiles) {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp != null) bitmaps.add(bmp)
            }
            require(bitmaps.isNotEmpty()) { "Minimal 1 foto halaman diperlukan untuk OCR." }

            val inputContent = content {
                text(STRICT_VERBATIM_PROMPT)
                bitmaps.forEachIndexed { idx, bitmap ->
                    text("Halaman ${idx + 1} dari ${bitmaps.size}:")
                    image(bitmap)
                }
            }

            val activeModel = resolveModel(context)
            val responseText = try {
                val response = withTimeout(INFERENCE_TIMEOUT_MS) {
                    activeModel.generateContent(inputContent)
                }
                response.text?.trim()
                    ?: throw IllegalStateException("Respons Gemini kosong saat membaca foto laporan.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini OCR timed out after ${INFERENCE_TIMEOUT_MS}ms", e)
                throw IllegalStateException("Pembacaan foto melebihi batas waktu 60 detik. Coba proses ulang.", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini OCR request failed", e)
                throw e
            }

            parseAndApplyHeaderAutoFill(
                context = context,
                rawJson = responseText,
                capturedAtEpochMs = capturedAtEpochMs
            )
        } finally {
            bitmaps.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun parseAndApplyHeaderAutoFill(
        context: Context,
        rawJson: String,
        capturedAtEpochMs: Long
    ): PhotoReportExtractionOutput {
        val root = JSONObject(rawJson)
        val headerObj = root.optJSONObject("header") ?: JSONObject()

        val rawHari = headerObj.optString("hari", "").trim()
        val rawTanggal = headerObj.optString("tanggal", "").trim()
        val rawShift = headerObj.optString("shift", "").trim()
        val rawOperator = headerObj.optString("operatorName", "").trim()

        val uncertainSet = linkedSetOf<String>()
        val rawUncertain = headerObj.optJSONArray("uncertainFields")
        if (rawUncertain != null) {
            for (i in 0 until rawUncertain.length()) {
                val key = rawUncertain.optString(i, "").trim()
                if (key.isNotEmpty()) uncertainSet.add(key)
            }
        }

        val capturedDate = Date(capturedAtEpochMs)
        val localeId = Locale("in", "ID")
        val fallbackHari = SimpleDateFormat("EEEE", localeId).format(capturedDate)
            .replaceFirstChar { it.titlecase(localeId) }
        val fallbackTanggal = SimpleDateFormat("dd/MM/yyyy", localeId).format(capturedDate)
        val cal = Calendar.getInstance().apply { timeInMillis = capturedAtEpochMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val fallbackShift = when (hour) {
            in 7..14 -> "Shift 1"
            in 15..22 -> "Shift 2"
            else -> "Shift 3"
        }
        val session = OperatorPreferences(context.applicationContext).loadSession()
        val fallbackOperator = session.activeAccountName.ifBlank { "Operator" }

        val autoFilled = mutableListOf<String>()

        fun resolveHeaderValue(key: String, raw: String, fallback: String): String {
            val unreadable = raw.isBlank() || raw == "[?]" || raw.equals("null", ignoreCase = true)
            return if (unreadable) {
                autoFilled.add(key)
                fallback
            } else {
                if (raw.contains("[?]")) uncertainSet.add(key)
                raw
            }
        }

        val finalHari = resolveHeaderValue("hari", rawHari, fallbackHari)
        val finalTanggal = resolveHeaderValue("tanggal", rawTanggal, fallbackTanggal)
        val finalShift = resolveHeaderValue("shift", rawShift, fallbackShift)
        val finalOperator = resolveHeaderValue("operatorName", rawOperator, fallbackOperator)

        val header = PhotoReportHeader(
            hari = finalHari,
            tanggal = finalTanggal,
            shift = finalShift,
            operatorName = finalOperator,
            autoFilledFields = autoFilled.distinct(),
            uncertainFields = uncertainSet.toList(),
            resolvedFields = emptyList()
        )

        val stockAwalRows = parseStockRows(root.optJSONArray("stockAwalRows"), prefix = "awal")
        val activityRows = parseActivityRows(root.optJSONArray("activityRows"))
        val stockAkhirRows = parseStockRows(root.optJSONArray("stockAkhirRows"), prefix = "akhir")
        val notes = parseNotes(root.optJSONArray("notes"))

        return PhotoReportExtractionOutput(
            header = header,
            stockAwalRows = stockAwalRows,
            activityRows = activityRows,
            stockAkhirRows = stockAkhirRows,
            notes = notes,
            isPlaceholderSample = false
        )
    }

    private fun parseStockRows(array: JSONArray?, prefix: String): List<PhotoStockRow> {
        if (array == null) return emptyList()
        val rows = mutableListOf<PhotoStockRow>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val tankNumber = obj.optString("tankNumber", "").trim()
            val productAndNote = obj.optString("productAndNote", "").trim()
            val qtyOrLevel = obj.optString("qtyOrLevel", "").trim()
            if (tankNumber.isEmpty() && productAndNote.isEmpty() && qtyOrLevel.isEmpty()) continue
            val hasUncertain = obj.optBoolean("hasUncertain", false) ||
                tankNumber.contains("[?]") ||
                productAndNote.contains("[?]") ||
                qtyOrLevel.contains("[?]")
            val wasCorrected = obj.optBoolean("wasCorrected", false)
            val originalStruck = obj.optString("originalStruckText", "").trim()
            rows.add(
                PhotoStockRow(
                    id = "${prefix}_${i + 1}",
                    tankNumber = tankNumber,
                    isLocalTank = PhotoReportValidator.isLocalUnitTank(tankNumber),
                    productAndNote = productAndNote,
                    qtyOrLevel = qtyOrLevel,
                    hasUncertain = hasUncertain,
                    wasCorrected = wasCorrected,
                    originalStruckText = originalStruck
                )
            )
        }
        return rows
    }

    private fun parseActivityRows(array: JSONArray?): List<PhotoActivityRow> {
        if (array == null) return emptyList()
        val rows = mutableListOf<PhotoActivityRow>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val timeText = obj.optString("timeText", "").trim()
            val activityText = obj.optString("activityText", "").trim()
            val qtyText = obj.optString("qtyText", "").trim()
            if (timeText.isEmpty() && activityText.isEmpty() && qtyText.isEmpty()) continue
            val hasUncertain = obj.optBoolean("hasUncertain", false) ||
                timeText.contains("[?]") ||
                activityText.contains("[?]") ||
                qtyText.contains("[?]")
            val wasCorrected = obj.optBoolean("wasCorrected", false)
            val originalStruck = obj.optString("originalStruckText", "").trim()
            rows.add(
                PhotoActivityRow(
                    id = "act_${i + 1}",
                    timeText = timeText,
                    activityText = activityText,
                    qtyText = qtyText,
                    hasUncertain = hasUncertain,
                    wasCorrected = wasCorrected,
                    originalStruckText = originalStruck
                )
            )
        }
        return rows
    }

    private fun parseNotes(array: JSONArray?): List<PhotoNoteRow> {
        if (array == null) return emptyList()
        val rows = mutableListOf<PhotoNoteRow>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val text = obj.optString("text", "").trim()
            if (text.isEmpty()) continue
            val hasUncertain = obj.optBoolean("hasUncertain", false) || text.contains("[?]")
            val wasCorrected = obj.optBoolean("wasCorrected", false)
            val originalStruck = obj.optString("originalStruckText", "").trim()
            rows.add(
                PhotoNoteRow(
                    id = "note_${i + 1}",
                    text = text,
                    hasUncertain = hasUncertain,
                    wasCorrected = wasCorrected,
                    originalStruckText = originalStruck
                )
            )
        }
        return rows
    }
}
