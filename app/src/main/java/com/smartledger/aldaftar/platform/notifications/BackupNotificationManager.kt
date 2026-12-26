package com.smartledger.aldaftar.platform.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.PendingIntent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
<<<<<<< HEAD
import com.smartledger.aldaftar.MainActivity
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import com.smartledger.aldaftar.R

class BackupNotificationManager(private val context: Context) {
    companion object {
        private const val CHANNEL = "backup_daily"
        private const val ID = 70413
    }

    fun show(title: String, text: String, fileUri: Uri? = null) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
<<<<<<< HEAD
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.backup_notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.backup_notif_channel_desc)
=======
                NotificationChannel(CHANNEL, "النسخ الاحتياطي للدفتر الذكي", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "إشعارات النسخ الاحتياطي اليومي المحلي والسحابي"
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                    setShowBadge(true)
                }
            )
        }

<<<<<<< HEAD
        val viewIntent = fileUri?.let { uri ->
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.smartledger.backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.takeIf { it.resolveActivity(context.packageManager) != null }
        }
        val launchIntent = viewIntent ?: Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
=======
        val contentIntent = fileUri?.let { uri ->
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.smartledger.backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.let { intent ->
                PendingIntent.getActivity(
                    context, ID, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4

        manager.notify(
            ID,
            NotificationCompat.Builder(context, CHANNEL)
<<<<<<< HEAD
                .setSmallIcon(R.drawable.ic_notification_backup)
=======
                .setSmallIcon(R.drawable.ic_splash_logo)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
<<<<<<< HEAD
                .setContentIntent(contentIntent)
=======
                .apply { if (contentIntent != null) setContentIntent(contentIntent) }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        )
    }
}
