package com.example.data.photoreport

import android.content.Context
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.ShiftDraftPreferences
import com.example.data.model.OperatorSection
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Thread-safe local persistence & offline queue store for Foto Laporan Serah Terima Shift records.
 * Keeps AppDatabase v4 completely untouched while tagging every draft with sectionId.
 */
object PhotoReportStore {

    private const val TAG = "PhotoReportStore"
    private const val STORE_FILE_NAME = "photo_shift_reports_v1.json"
    private const val MAX_STORED_RECORDS = 40

    private val lock = Any()
    private val _records = MutableStateFlow<List<PhotoShiftReportRecord>>(emptyList())
    val records: StateFlow<List<PhotoShiftReportRecord>> = _records.asStateFlow()

    @Volatile
    private var loadedFromDisk = false

    private val moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val listAdapter by lazy {
        val type = Types.newParameterizedType(List::class.java, PhotoShiftReportRecord::class.java)
        moshi.adapter<List<PhotoShiftReportRecord>>(type)
    }

    private fun storeFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, "photo_reports").apply { mkdirs() }
        return File(dir, STORE_FILE_NAME)
    }

    fun ensureLoaded(context: Context): List<PhotoShiftReportRecord> {
        synchronized(lock) {
            if (loadedFromDisk) return _records.value
            val loaded = readFromDiskLocked(context)
            _records.value = loaded
            loadedFromDisk = true
            return loaded
        }
    }

    fun reloadFromDisk(context: Context): List<PhotoShiftReportRecord> {
        synchronized(lock) {
            val loaded = readFromDiskLocked(context)
            _records.value = loaded
            loadedFromDisk = true
            return loaded
        }
    }

    fun getRecordById(context: Context, id: String): PhotoShiftReportRecord? {
        val list = ensureLoaded(context)
        return list.firstOrNull { it.id == id }
    }

    fun upsertRecord(context: Context, record: PhotoShiftReportRecord): PhotoShiftReportRecord {
        val normalized = record.copy(
            sectionId = OperatorSection.normalizeId(record.sectionId),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        synchronized(lock) {
            val current = if (loadedFromDisk) _records.value else readFromDiskLocked(context)
            val updated = buildList {
                add(normalized)
                current.forEach { existing ->
                    if (existing.id != normalized.id) add(existing)
                }
            }.sortedByDescending { it.createdAtEpochMs }.take(MAX_STORED_RECORDS)
            writeToDiskLocked(context, updated)
            _records.value = updated
            loadedFromDisk = true
        }
        return normalized
    }

    fun deleteRecord(context: Context, recordId: String) {
        synchronized(lock) {
            val current = if (loadedFromDisk) _records.value else readFromDiskLocked(context)
            val target = current.firstOrNull { it.id == recordId }
            val updated = current.filterNot { it.id == recordId }
            writeToDiskLocked(context, updated)
            _records.value = updated
            loadedFromDisk = true

            target?.photoPaths?.forEach { path ->
                runCatching { File(path).delete() }
            }
            if (!target?.jpgPath.isNullOrBlank()) {
                runCatching { File(target!!.jpgPath).delete() }
            }
        }
    }

    /**
     * Collects the most recent Stock Akhir per normalized tank code (e.g. "101", "172")
     * from earlier photo shift reports, ShiftDraftPreferences, and Room sounding logs
     * so PhotoReportValidator can flag 1-digit mismatches in Stock Awal.
     */
    suspend fun loadPreviousShiftStockAkhirMap(
        context: Context,
        excludeRecordId: String,
        sectionId: String
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        val normalizedSection = OperatorSection.normalizeId(sectionId)

        val previousPhotoReport = ensureLoaded(context)
            .filter {
                it.id != excludeRecordId &&
                    it.sectionId.equals(normalizedSection, ignoreCase = true) &&
                    it.stockAkhirRows.isNotEmpty()
            }
            .maxByOrNull { it.createdAtEpochMs }

        previousPhotoReport?.stockAkhirRows?.forEach { row ->
            val code = PhotoReportValidator.normalizeTankCodeForLookup(row.tankNumber)
            if (code.isNotEmpty() && row.qtyOrLevel.isNotBlank() && !row.qtyOrLevel.contains("[?]")) {
                result[code] = row.qtyOrLevel.trim()
            }
        }

        runCatching {
            val draft = ShiftDraftPreferences(context.applicationContext).loadDraft()
            draft?.tankRows?.forEach { tankRow ->
                val code = PhotoReportValidator.normalizeTankCodeForLookup(tankRow.tankId)
                val qty = tankRow.sAkhir.quantityKg.trim()
                if (code.isNotEmpty() && qty.isNotEmpty() && !result.containsKey(code)) {
                    result[code] = qty
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to read ShiftDraftPreferences for previous stock lookup", err)
        }

        runCatching {
            val db = AppDatabase.getInstance(context.applicationContext)
            val logs = db.soundingLogDao().observeLogsBySection(normalizedSection).first()
            for (log in logs) {
                val code = PhotoReportValidator.normalizeTankCodeForLookup(log.tankId)
                if (code.isNotEmpty() && !result.containsKey(code) && log.stockKg > 0L) {
                    result[code] = log.stockKg.toString()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to read AppDatabase logs for previous stock lookup", err)
        }

        return result
    }

    private fun readFromDiskLocked(context: Context): List<PhotoShiftReportRecord> {
        val file = storeFile(context)
        if (!file.exists() || file.length() <= 0L) return emptyList()
        return runCatching {
            val rawJson = file.readText(Charsets.UTF_8)
            if (rawJson.isBlank()) return emptyList()
            listAdapter.fromJson(rawJson).orEmpty()
                .sortedByDescending { it.createdAtEpochMs }
        }.onFailure { err ->
            Log.e(TAG, "Failed reading photo shift report store; starting empty", err)
        }.getOrDefault(emptyList())
    }

    private fun writeToDiskLocked(context: Context, list: List<PhotoShiftReportRecord>) {
        runCatching {
            val target = storeFile(context)
            val tmp = File(target.parentFile, "${STORE_FILE_NAME}.tmp")
            val json = listAdapter.toJson(list)
            tmp.writeText(json, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed writing photo shift report store", err)
        }
    }
}
