package com.example.data.photoreport

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object PhotoReportNotifier {

    private const val TAG = "PhotoReportNotifier"
    const val CHANNEL_ID = "photo_report_ready_channel"
    const val EXTRA_OPEN_PHOTO_REPORT_ID = "com.example.extra.OPEN_PHOTO_REPORT_ID"
    const val ACTION_PHOTO_REPORT_CAMERA = "com.example.action.PHOTO_REPORT_CAMERA"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.photo_report_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.photo_report_notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }.onFailure { err ->
            Log.w(TAG, "Unable to create photo report notification channel", err)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReportReadyNotification(
        context: Context,
        record: PhotoShiftReportRecord
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val pendingCount = record.extractQuickCheckItems().size
        val summaryMeta = listOf(record.header.shift, record.header.tanggal)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { record.sectionId }

        val bodyText = if (pendingCount > 0) {
            context.getString(R.string.photo_report_notif_body_needs_check, pendingCount, summaryMeta)
        } else {
            context.getString(R.string.photo_report_notif_body_clean, summaryMeta)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PHOTO_REPORT_ID, record.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            record.id.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shortcut_photo_report)
            .setContentTitle(context.getString(R.string.photo_report_notif_title))
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(record.id.hashCode(), notification)
        }.onFailure { err ->
            Log.w(TAG, "Unable to post photo report ready notification", err)
        }
    }
}
