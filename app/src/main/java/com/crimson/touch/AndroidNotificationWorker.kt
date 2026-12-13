package com.crimson.touch

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.crimson.touch.core.model.MediaListStatus
import com.crimson.touch.core.model.MediaType
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.ExtensionCapability
import com.crimson.touch.core.network.extension.MediaExtension
import com.crimson.touch.core.repository.AniyomiAnimeMediaExtension
import com.crimson.touch.core.repository.ExtensionLoader
import com.crimson.touch.core.repository.LocalLibraryTitle
import com.crimson.touch.core.repository.TachiyomiMangaMediaExtension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import eu.kanade.tachiyomi.network.DohSettings
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AndroidNotificationWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val preferences = applicationContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
        var failed = false
        if (preferences.getBoolean("notifications_release_alerts", true)) runCatching { checkLibraryReleases() }.onFailure { failed = true }
        if (preferences.getBoolean("notifications_app_updates", true)) runCatching { checkAppUpdate() }.onFailure { failed = true }
        if (failed) Result.retry() else Result.success()
    }

    private suspend fun checkLibraryReleases() {
        val now = System.currentTimeMillis()
        val prefs = applicationContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
        val activeDays = prefs.getInt("notifications_release_active_days", 14).coerceIn(7, 60)
        val cutoff = now - TimeUnit.DAYS.toMillis(activeDays.toLong())
        val rows = AndroidLocalLibraryDatabase(applicationContext).getAll().filter { row ->
            row.status in setOf(MediaListStatus.CURRENT, MediaListStatus.REPEATING) &&
                row.lastConsumedAtEpochMillis?.let { it >= cutoff && it <= now } == true && !row.media.isAdult &&
                row.media.type in setOf(MediaType.ANIME, MediaType.MANGA)
        }
        if (rows.isEmpty()) return

        val loaded = ExtensionLoader.loadAllExtensions(applicationContext)
        val extensions: List<MediaExtension> = loaded.flatMap { installed ->
            buildList {
                addAll(installed.animeSources.map { AniyomiAnimeMediaExtension(it, installed.versionName) })
                addAll(installed.mangaSources.map { TachiyomiMangaMediaExtension(it, installed.versionName) })
            }
        }
        val mappings = AndroidManagementSettingsStore(applicationContext).readSettings().providerMediaMappings
        val messages = mutableListOf<String>()
        rows.forEach { row ->
            val providerId = row.extensionId ?: row.anilistId?.let { anilistId ->
                extensions.firstNotNullOfOrNull { extension ->
                    mappings["${extension.manifest.id}:$anilistId"]?.let { extension.manifest.id }
                }
            } ?: return@forEach
            val extension = extensions.firstOrNull { it.manifest.id == providerId } ?: return@forEach
            val sourceMediaId = row.extensionMediaId ?: row.anilistId?.let { mappings["$providerId:$it"] } ?: return@forEach
            val key = "${row.media.type.name.lowercase()}|${row.localId}|$providerId"
            when (row.media.type) {
                MediaType.ANIME -> {
                    if (ExtensionCapability.EPISODES !in extension.capabilities) return@forEach
                    val result = runCatching { extension.getEpisodes(sourceMediaId) }.getOrNull() as? ProviderResult.Success ?: return@forEach
                    val latest = result.value.maxOfOrNull { it.number } ?: return@forEach
                    val previous = prefs.getFloat("release_seen_$key", Float.NaN)
                    prefs.edit().putFloat("release_seen_$key", if (previous.isNaN()) latest else maxOf(previous, latest)).apply()
                    if (!previous.isNaN() && latest > previous && latest > row.progress) {
                        AndroidMediaReleaseHistory.record(
                            applicationContext,
                            AndroidMediaReleaseUpdate(
                                id = "$key|episode|${formatNumber(latest)}",
                                title = row.media.title.displayTitle,
                                mediaType = MediaType.ANIME,
                                releaseNumber = latest,
                                coverUrl = row.media.coverImage.extraLarge ?: row.media.coverImage.large ?: row.media.coverImage.medium,
                                anilistId = row.anilistId,
                                createdAtEpochMillis = now
                            )
                        )
                        messages += "${row.media.title.displayTitle} · episode ${formatNumber(latest)}"
                    }
                }
                MediaType.MANGA -> {
                    if (ExtensionCapability.CHAPTERS !in extension.capabilities) return@forEach
                    val result = runCatching { extension.getChapters(sourceMediaId) }.getOrNull() as? ProviderResult.Success ?: return@forEach
                    val latest = result.value.maxOfOrNull { it.number } ?: return@forEach
                    val previous = prefs.getFloat("release_seen_$key", Float.NaN)
                    prefs.edit().putFloat("release_seen_$key", if (previous.isNaN()) latest else maxOf(previous, latest)).apply()
                    if (!previous.isNaN() && latest > previous && latest > row.progress) {
                        AndroidMediaReleaseHistory.record(
                            applicationContext,
                            AndroidMediaReleaseUpdate(
                                id = "$key|chapter|${formatNumber(latest)}",
                                title = row.media.title.displayTitle,
                                mediaType = MediaType.MANGA,
                                releaseNumber = latest,
                                coverUrl = row.media.coverImage.extraLarge ?: row.media.coverImage.large ?: row.media.coverImage.medium,
                                anilistId = row.anilistId,
                                createdAtEpochMillis = now
                            )
                        )
                        messages += "${row.media.title.displayTitle} · chapter ${formatNumber(latest)}"
                    }
                }
                else -> Unit
            }
        }
        if (messages.isEmpty() || !canNotify()) return
        val preview = messages.take(5)
        val notification = NotificationCompat.Builder(applicationContext, AndroidDownloadNotifications.RELEASES_CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("New releases for your list")
            .setContentText(preview.first())
            .setStyle(NotificationCompat.InboxStyle().also { style -> preview.forEach(style::addLine) }.setSummaryText(if (messages.size > 5) "+${messages.size - 5} more" else null))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()
        AndroidDownloadNotifications.post(applicationContext, RELEASE_NOTIFICATION_ID, notification)
    }

    private suspend fun checkAppUpdate() {
        val request = Request.Builder()
            .url("https://api.github.com/repos/shadowk6x/Crimson-Touch-/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Crimson-Touch-Android")
            .build()
        val client = DohSettings.applyTo(OkHttpClient.Builder(), applicationContext).build()
        val response = client.newCall(request).execute()
        response.use {
            if (it.code == 404 || !it.isSuccessful) return
            val json = JSONObject(it.body?.string().orEmpty())
            val tag = json.optString("tag_name").trim()
            val url = json.optString("html_url").trim()
            if (tag.isBlank() || !isNewerVersion(tag, BuildConfig.VERSION_NAME)) return
            val prefs = applicationContext.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            if (prefs.getString("notifications_last_app_update", null) == tag) return
            prefs.edit().putString("notifications_last_app_update", tag).apply()
            if (!canNotify()) return
            val intent = PendingIntent.getActivity(
                applicationContext, UPDATE_NOTIFICATION_ID,
                Intent(Intent.ACTION_VIEW, Uri.parse(url.ifBlank { "https://github.com/shadowk6x/Crimson-Touch-/releases" })),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(applicationContext, AndroidDownloadNotifications.UPDATES_CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Crimson Touch update available")
                .setContentText("Version $tag is ready to view")
                .setAutoCancel(true)
                .setContentIntent(intent)
                .build()
            AndroidDownloadNotifications.post(applicationContext, UPDATE_NOTIFICATION_ID, notification)
        }
    }

    private fun canNotify(): Boolean {
        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) return false
        return android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        applicationContext, RELEASE_NOTIFICATION_ID,
        Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun formatNumber(number: Float): String = if (number % 1f == 0f) number.toInt().toString() else number.toString()

    private fun isNewerVersion(candidate: String, current: String): Boolean {
        fun components(value: String) = value.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val left = components(candidate)
        val right = components(current)
        for (index in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrElse(index) { 0 }
            val b = right.getOrElse(index) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    companion object {
        const val UNIQUE_WORK = "crimson_touch_notification_check"
        private const val RELEASE_NOTIFICATION_ID = 4820
        private const val UPDATE_NOTIFICATION_ID = 4830
        private fun formatNumber(number: Float): String = if (number % 1f == 0f) number.toInt().toString() else number.toString()
    }
}
