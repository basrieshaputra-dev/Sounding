package com.example.data.photoreport

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Compresses captured shift-handover sheet photos to <= 1600px width, JPEG quality 82%,
 * correcting EXIF orientation so Gemini Vision reads upright pages with minimal bandwidth.
 */
object PhotoImageCompressor {

    private const val TAG = "PhotoImageCompressor"
    const val MAX_WIDTH_PX = 1600
    const val JPEG_QUALITY = 82

    fun pagesDir(context: Context): File {
        return File(context.filesDir, "photo_reports/pages").apply { mkdirs() }
    }

    fun createTempCaptureFile(context: Context, pageIndex: Int): File {
        val dir = File(context.filesDir, "photo_reports/capture_tmp").apply { mkdirs() }
        return File(dir, "capture_p${pageIndex}_${System.currentTimeMillis()}.jpg")
    }

    fun compressFileToPage(
        context: Context,
        sourceFile: File,
        jobId: String,
        pageIndex: Int
    ): File? {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
        return runCatching {
            val orientation = runCatching {
                ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_WIDTH_PX * 2)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return null
            saveProcessedBitmap(context, rawBitmap, orientation, jobId, pageIndex)
        }.onFailure { err ->
            Log.e(TAG, "Failed compressing photo file ${sourceFile.name}", err)
        }.getOrNull()
    }

    fun compressUriToPage(
        context: Context,
        sourceUri: Uri,
        jobId: String,
        pageIndex: Int
    ): File? {
        return runCatching {
            val tempFile = createTempCaptureFile(context, pageIndex)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            val compressed = compressFileToPage(context, tempFile, jobId, pageIndex)
            runCatching { tempFile.delete() }
            compressed
        }.onFailure { err ->
            Log.e(TAG, "Failed compressing photo URI $sourceUri", err)
        }.getOrNull()
    }

    private fun saveProcessedBitmap(
        context: Context,
        rawBitmap: Bitmap,
        orientation: Int,
        jobId: String,
        pageIndex: Int
    ): File {
        val oriented = rotateIfNeeded(rawBitmap, orientation)
        if (oriented !== rawBitmap) {
            rawBitmap.recycle()
        }

        val scaled = if (oriented.width > MAX_WIDTH_PX) {
            val ratio = MAX_WIDTH_PX.toFloat() / oriented.width.toFloat()
            val targetH = (oriented.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, MAX_WIDTH_PX, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        val targetFile = File(pagesDir(context), "${jobId}_p${pageIndex}.jpg")
        try {
            FileOutputStream(targetFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
        } finally {
            scaled.recycle()
        }
        return targetFile
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var curW = width
        var curH = height
        while (curW > maxDim || curH > maxDim) {
            inSampleSize *= 2
            curW /= 2
            curH /= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun decodeSafePreviewBitmap(path: String, maxWidth: Int = 1080): Bitmap? {
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxWidth)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.onFailure { err ->
            Log.w(TAG, "Failed decoding preview bitmap $path", err)
        }.getOrNull()
    }
}
