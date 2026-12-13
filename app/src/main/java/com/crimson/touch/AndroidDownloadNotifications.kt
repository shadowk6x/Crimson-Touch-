package com.crimson.touch

import android.app.NotificationChannel
import android.app.NotificationManager
import android.Manifest
import android.content.Context
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object AndroidDownloadNotifications {
    const val DOWNLOADS_CHANNEL = "download_progress"
    const val RELEASES_CHANNEL = "release_alerts"
    const val UPDATES_CHANNEL = "app_updates"
    const val DOWNLOAD_NOTIFICATION_ID = 4810

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(DOWNLOADS_CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Live progress for anime episodes and manga chapters"
            setShowBadge(false)
        })
        manager.createNotificationChannel(NotificationChannel(RELEASES_CHANNEL, "New episodes and chapters", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "New releases for anime and manga you have recently watched or read"
        })
        manager.createNotificationChannel(NotificationChannel(UPDATES_CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "New Crimson Touch releases"
        })
    }

    fun progress(context: Context, records: List<MediaDownloadRecord>): android.app.Notification {
        val active = records.filter { it.status == MediaDownloadStatus.DOWNLOADING }
        val waiting = records.count { it.status == MediaDownloadStatus.WAITING_FOR_WIFI }
        val current = active.firstOrNull()
        val title = current?.let { "Downloading ${it.itemTitle}" } ?: "Downloads waiting for Wi-Fi"
        val percent = current?.progress?.takeIf { it >= 0 }?.toInt()?.coerceIn(0, 100) ?: -1
        val detail = current?.let { "${it.mediaTitle} · ${active.size} active" }
            ?: "$waiting item${if (waiting == 1) "" else "s"} waiting for Wi-Fi"
        return NotificationCompat.Builder(context, DOWNLOADS_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(detail)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(100, percent.coerceAtLeast(0), percent < 0)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun starting(context: Context): android.app.Notification = NotificationCompat.Builder(context, DOWNLOADS_CHANNEL)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle("Preparing downloads")
        .setContentText("Checking the download queue")
        .setOnlyAlertOnce(true)
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setProgress(100, 0, true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()

    fun post(context: Context, notificationId: Int, notification: android.app.Notification) {
        createChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }

    fun dismiss(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
