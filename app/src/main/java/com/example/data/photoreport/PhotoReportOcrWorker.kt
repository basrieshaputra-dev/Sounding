package com.example.data.photoreport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.firebase.AppCheckInitializer
import com.example.data.firebase.FirebaseSafeProvider
import com.example.util.PhotoShiftReportJpgGenerator
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Background WorkManager worker that runs when network is connected:
 * verifies compressed report pages, invokes [PhotoReportOcrEngine],
 * runs lightweight non-destructive validation, renders watermarked 1080px JPG,
 * saves draft with sectionId, and posts "Laporan siap" notification.
 */
class PhotoReportOcrWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getString(KEY_JOB_ID).orEmpty()
        if (jobId.isBlank()) return Result.failure()

        val existing = PhotoReportStore.reloadFromDisk(applicationContext)
            .firstOrNull { it.id == jobId }
            ?: return Result.failure()

        if (existing.photoPaths.isEmpty()) {
            PhotoReportStore.upsertRecord(
                applicationContext,
                existing.copy(
                    status = PhotoReportJobStatus.FAILED.name,
                    errorMessage = "File foto laporan tidak ditemukan."
                )
            )
            return Result.failure()
        }

        // Ensure FirebaseApp (via FirebaseSafeProvider) & App Check are aligned in fresh background processes
        FirebaseSafeProvider.ensureInitialized(applicationContext)
        AppCheckInitializer.configureAppCheck(applicationContext, null)

        val processingRecord = PhotoReportStore.upsertRecord(
            applicationContext,
            existing.copy(
                status = PhotoReportJobStatus.PROCESSING.name,
                errorMessage = ""
            )
        )

        return try {
            val validFiles = processingRecord.photoPaths
                .map { File(it) }
                .filter { it.exists() && it.length() > 0L }
            if (validFiles.isEmpty()) {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        status = PhotoReportJobStatus.FAILED.name,
                        errorMessage = "Foto tidak dapat dibaca dari penyimpanan."
                    )
                )
                return Result.failure()
            }

            val prevStockMap = PhotoReportStore.loadPreviousShiftStockAkhirMap(
                context = applicationContext,
                excludeRecordId = processingRecord.id,
                sectionId = processingRecord.sectionId
            )

            val extraction = PhotoReportOcrEngine.defaultEngine().extractReport(
                context = applicationContext,
                photoFiles = validFiles,
                sectionId = processingRecord.sectionId,
                capturedAtEpochMs = processingRecord.createdAtEpochMs,
                previousShiftStockAkhirByTank = prevStockMap
            )

            val extractedRecord = processingRecord.copy(
                header = extraction.header,
                stockAwalRows = extraction.stockAwalRows,
                activityRows = extraction.activityRows,
                stockAkhirRows = extraction.stockAkhirRows,
                notes = extraction.notes,
                isVerified = false,
                isPlaceholderSample = extraction.isPlaceholderSample,
                status = PhotoReportJobStatus.READY_DRAFT.name,
                errorMessage = ""
            )

            val validatedRecord = PhotoReportValidator.validateRecord(
                record = extractedRecord,
                previousShiftStockAkhirByCode = prevStockMap
            )

            val draftJpgFile = PhotoShiftReportJpgGenerator.renderAndSave(
                context = applicationContext,
                record = validatedRecord,
                showDraftWatermark = true
            )

            val savedReady = PhotoReportStore.upsertRecord(
                applicationContext,
                validatedRecord.copy(
                    jpgPath = draftJpgFile.absolutePath,
                    status = PhotoReportJobStatus.READY_DRAFT.name
                )
            )

            PhotoReportNotifier.showReportReadyNotification(applicationContext, savedReady)
            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (ioe: IOException) {
            Log.w(TAG, "Transient network error processing photo report $jobId (attempt $runAttemptCount)", ioe)
            if (runAttemptCount < 3) {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        status = PhotoReportJobStatus.QUEUED_OFFLINE.name,
                        errorMessage = ""
                    )
                )
                Result.retry()
            } else {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        status = PhotoReportJobStatus.FAILED.name,
                        errorMessage = "Koneksi terputus saat membaca laporan. Ketuk Proses Ulang."
                    )
                )
                Result.failure()
            }
        } catch (err: Exception) {
            Log.e(TAG, "Failed processing photo report $jobId", err)
            if (AppCheckInitializer.isAppCheckError(err)) {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        isVerified = false,
                        status = PhotoReportJobStatus.FAILED.name,
                        errorMessage = AppCheckInitializer.buildAppCheckRecoveryMessage(applicationContext)
                    )
                )
                return Result.failure()
            }
            val isNetworkLike = err.message?.contains("network", ignoreCase = true) == true ||
                err.message?.contains("Unable to resolve host", ignoreCase = true) == true ||
                err.message?.contains("timeout", ignoreCase = true) == true
            if (isNetworkLike && runAttemptCount < 3) {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        isVerified = false,
                        status = PhotoReportJobStatus.QUEUED_OFFLINE.name,
                        errorMessage = ""
                    )
                )
                Result.retry()
            } else {
                PhotoReportStore.upsertRecord(
                    applicationContext,
                    processingRecord.copy(
                        isVerified = false,
                        status = PhotoReportJobStatus.FAILED.name,
                        errorMessage = err.localizedMessage?.take(220)
                            ?: "Gagal membaca foto laporan. Ketuk Proses Ulang."
                    )
                )
                Result.failure()
            }
        }
    }

    companion object {
        private const val TAG = "PhotoReportOcrWorker"
        const val KEY_JOB_ID = "photo_report_job_id"

        fun enqueue(context: Context, jobId: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<PhotoReportOcrWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_JOB_ID to jobId))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    "photo_report_ocr_$jobId",
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }
    }
}
