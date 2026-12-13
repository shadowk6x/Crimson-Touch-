package com.crimson.touch

import android.app.Service
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Network
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.app.NotificationManagerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Downloader
import eu.kanade.tachiyomi.network.await
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import eu.kanade.tachiyomi.network.DohSettings
import android.os.StatFs
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

@androidx.annotation.OptIn(UnstableApi::class)
class AndroidMediaDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeDownloaders = ConcurrentHashMap<String, Downloader>()
    private val activeCalls = ConcurrentHashMap<String, okhttp3.Call>()
    private val http by lazy {
        val dispatcher = Dispatcher().apply {
            // Keep OkHttp's host limit in sync with the chapter page setting (1–8).
            maxRequestsPerHost = 8
        }
        DohSettings.applyTo(OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .retryOnConnectionFailure(true), this).build()
    }
    private var runner: Job? = null
    private val database by lazy { AndroidDownloadDatabase(this) }
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val manager = connectivity ?: return
            val caps = manager.getNetworkCapabilities(network) ?: return
            val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            if (!wifi) return
            scope.launch {
                database.all().filter { it.status == MediaDownloadStatus.WAITING_FOR_WIFI }.forEach {
                    database.save(it.copy(status = MediaDownloadStatus.QUEUED, updatedAtEpochMillis = System.currentTimeMillis()))
                }
                if (database.all().any { it.status == MediaDownloadStatus.QUEUED }) {
                    if (runner?.isActive != true) runner = scope.launch { runQueue() }
                }
            }
        }
    }
    private var networkCallbackRegistered = false
    private var recoveredInterruptedDownloads = false

    override fun onCreate() {
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A foreground-service launch must be promoted before touching the database. Startup
        // recovery and queue reads can be slow when the download history is large.
        promoteToForeground(AndroidDownloadNotifications.starting(this))

        if (!recoveredInterruptedDownloads) {
            database.all().filter { it.status == MediaDownloadStatus.DOWNLOADING }.forEach {
                database.save(it.copy(status = MediaDownloadStatus.QUEUED, updatedAtEpochMillis = System.currentTimeMillis()))
            }
            recoveredInterruptedDownloads = true
        }

        when (intent?.action) {
            ACTION_PAUSE -> pauseTask(intent.getStringExtra(EXTRA_TASK_ID).orEmpty())
            ACTION_PAUSE_ALL -> database.all().filter { it.status == MediaDownloadStatus.DOWNLOADING || it.status == MediaDownloadStatus.QUEUED }
                .forEach { pauseTask(it.id) }
            ACTION_CANCEL -> cancelTask(intent.getStringExtra(EXTRA_TASK_ID).orEmpty())
            ACTION_REFRESH -> Unit
        }
        val records = database.all()
        val pending = records.any { it.status == MediaDownloadStatus.QUEUED || it.status == MediaDownloadStatus.DOWNLOADING }
        if (!pending && records.none { it.status == MediaDownloadStatus.WAITING_FOR_WIFI }) {
            stopForegroundCompat()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        promoteToForeground(AndroidDownloadNotifications.progress(this, records))
        if (runner?.isActive != true) runner = scope.launch { runQueue() }
        registerNetworkCallbackIfNeeded()
        return START_STICKY
    }

    private fun promoteToForeground(notification: android.app.Notification) {
        ServiceCompat.startForeground(
            this,
            AndroidDownloadNotifications.DOWNLOAD_NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= 29) android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
        )
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (networkCallbackRegistered) return
        runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback) }
            .onSuccess { networkCallbackRegistered = connectivity != null }
    }

    private suspend fun runQueue() {
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        try {
            while (true) {
                val records = database.all()
                val queued = records.filter { it.status == MediaDownloadStatus.QUEUED }
                val wifiAvailable = isOnWifi()
                val waitingForWifi = queued.filter { isWifiOnly(preferences, it.kind) && !wifiAvailable }
                if (waitingForWifi.isNotEmpty()) {
                    waitingForWifi.forEach {
                        database.save(it.copy(status = MediaDownloadStatus.WAITING_FOR_WIFI, updatedAtEpochMillis = System.currentTimeMillis()))
                    }
                    updateNotification()
                }
                val ready = queued - waitingForWifi.toSet()
                if (ready.isNotEmpty()) {
                    val legacyLimit = preferences.getInt("downloads_concurrent_limit", 2).coerceIn(1, 5)
                    val animeLimit = preferences.getInt("downloads_anime_concurrent_limit", legacyLimit).coerceIn(1, 5)
                    val mangaLimit = preferences.getInt("downloads_manga_concurrent_limit", legacyLimit).coerceIn(1, 5)
                    val activeKinds = activeJobs.keys.mapNotNull { database.find(it)?.kind }
                    val animeSlots = (animeLimit - activeKinds.count { it == MediaDownloadKind.VIDEO }).coerceAtLeast(0)
                    val mangaSlots = (mangaLimit - activeKinds.count { it == MediaDownloadKind.CHAPTER }).coerceAtLeast(0)
                    val batch = ready.filter { it.kind == MediaDownloadKind.VIDEO }.take(animeSlots) +
                        ready.filter { it.kind == MediaDownloadKind.CHAPTER }.take(mangaSlots)
                    batch.forEach { record ->
                        val job = scope.launch(start = CoroutineStart.LAZY) {
                            runCatching { download(record) }.onFailure { error ->
                                val latest = database.find(record.id)
                                if (latest?.status == MediaDownloadStatus.DOWNLOADING) {
                                    val safeMessage = error.message.orEmpty().replace(Regex("https?://\\S+"), "source request").take(180)
                                    val nextStatus = if (error is StorageReserveReached) MediaDownloadStatus.PAUSED else MediaDownloadStatus.FAILED
                                    database.save(latest.copy(status = nextStatus, error = safeMessage.ifBlank { "Download failed" }, updatedAtEpochMillis = System.currentTimeMillis()))
                                }
                            }
                        }
                        if (activeJobs.putIfAbsent(record.id, job) == null) {
                            job.invokeOnCompletion { activeJobs.remove(record.id, job) }
                            job.start()
                        } else {
                            job.cancel()
                        }
                    }
                    if (batch.isNotEmpty()) {
                        activeJobs.values.toList().joinAll()
                        continue
                    }
                    if (activeJobs.isNotEmpty()) {
                        activeJobs.values.toList().joinAll()
                        continue
                    }
                }
                val waiting = records.filter { it.status == MediaDownloadStatus.WAITING_FOR_WIFI }
                val canResume = waiting.filter { !isWifiOnly(preferences, it.kind) || wifiAvailable }
                if (canResume.isNotEmpty()) {
                    canResume.forEach { database.save(it.copy(status = MediaDownloadStatus.QUEUED, updatedAtEpochMillis = System.currentTimeMillis())) }
                    continue
                }
                if (queued.isNotEmpty() && waitingForWifi.size == queued.size) return
                break
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } finally {
            updateNotification()
            if (database.all().none { it.status in setOf(MediaDownloadStatus.QUEUED, MediaDownloadStatus.DOWNLOADING, MediaDownloadStatus.WAITING_FOR_WIFI) }) {
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private suspend fun download(record: MediaDownloadRecord) {
        val latest = database.find(record.id) ?: return
        if (latest.status != MediaDownloadStatus.QUEUED) return
        database.save(latest.copy(status = MediaDownloadStatus.DOWNLOADING, error = null, updatedAtEpochMillis = System.currentTimeMillis()))
        updateNotification()
        if (record.kind == MediaDownloadKind.VIDEO) downloadVideo(record) else downloadChapter(record)
    }

    private suspend fun downloadVideo(record: MediaDownloadRecord) = withContext(Dispatchers.IO) {
        val downloadDirectory = record.storagePath?.let(::File) ?: AndroidDownloadRuntime.legacyCacheDirectory(this@AndroidMediaDownloadService)
        checkFreeSpace(downloadDirectory)
        val downloadExecutor = Executors.newFixedThreadPool(record.videoSegmentConcurrency.coerceIn(1, 8)) { runnable ->
            Thread(runnable, "Crimson video segment downloader").apply { isDaemon = true }
        }
        try {
            val downloader = AndroidDownloadRuntime.downloader(this@AndroidMediaDownloadService, record, downloadExecutor)
            activeDownloaders[record.id] = downloader
            val progressLock = Any()
            try {
                downloader.download { contentLength, bytesDownloaded, percentDownloaded ->
                    if (availableBytes(downloadDirectory) < reservedFreeBytes()) {
                        downloader.cancel()
                        throw StorageReserveReached("Paused to preserve the free-space reserve.")
                    }
                    synchronized(progressLock) {
                        val now = System.currentTimeMillis()
                        val existing = database.find(record.id) ?: return@download
                        if (existing.status != MediaDownloadStatus.DOWNLOADING) return@download
                        database.save(existing.copy(
                            progress = percentDownloaded,
                            downloadedBytes = bytesDownloaded,
                            totalBytes = contentLength.takeIf { it > 0 },
                            updatedAtEpochMillis = now
                        ))
                    }
                    updateNotification()
                }
                database.find(record.id)?.takeIf { it.status == MediaDownloadStatus.DOWNLOADING }?.let {
                    database.save(it.copy(status = MediaDownloadStatus.COMPLETED, progress = 100f, updatedAtEpochMillis = System.currentTimeMillis()))
                }
            } finally {
                activeDownloaders.remove(record.id)
            }
        } finally {
            downloadExecutor.shutdownNow()
        }
    }

    private suspend fun downloadChapter(record: MediaDownloadRecord) = withContext(Dispatchers.IO) {
        val directory = AndroidMediaDownloadManager.chapterDirectory(this@AndroidMediaDownloadService, record)
        directory.mkdirs()
        checkFreeSpace(directory)
        val existingFiles = record.pages.map { page ->
            File(directory, page.fileName).takeIf { it.isFile && it.length() > 0L }
        }
        var completedPages = existingFiles.count { it != null }
        var completedBytes = existingFiles.filterNotNull().sumOf(File::length)
        val progressLock = Any()

        suspend fun downloadPage(index: Int, page: DownloadPage) {
            coroutineContext.ensureActive()
            val finalFile = File(directory, page.fileName)
            if (finalFile.isFile && finalFile.length() > 0L) return
            checkFreeSpace(directory)
            val request = Request.Builder().url(page.url).apply {
                (page.headers + record.headers).forEach { (name, value) -> header(name, value) }
            }.build()
            val call = http.newCall(request)
            val callKey = "${record.id}:$index"
            activeCalls[callKey] = call
            try {
                val response = call.await()
                try {
                    if (!response.isSuccessful) throw IllegalStateException("Page ${index + 1} failed with HTTP ${response.code}")
                    val body = response.body ?: throw IllegalStateException("Page ${index + 1} was empty")
                    val contentType = body.contentType()
                    if (contentType?.let { it.type.equals("text", ignoreCase = true) || it.subtype.contains("json", ignoreCase = true) } == true) {
                        throw IllegalStateException("Page ${index + 1} did not return an image")
                    }
                    val temp = File(directory, page.fileName + ".part")
                    try {
                        val pageBytes = body.byteStream().use { input -> FileOutputStream(temp).use { output -> input.copyTo(output) } }
                        if (pageBytes <= 0L) throw IllegalStateException("Page ${index + 1} was empty")
                        checkFreeSpace(directory)
                        coroutineContext.ensureActive()
                        if (!temp.renameTo(finalFile)) {
                            temp.copyTo(finalFile, overwrite = true)
                            temp.delete()
                        }
                    } catch (error: Throwable) {
                        temp.delete()
                        throw error
                    }
                    coroutineContext.ensureActive()
                    synchronized(progressLock) {
                        val current = database.find(record.id)
                        if (current?.status == MediaDownloadStatus.DOWNLOADING) {
                            completedPages++
                            completedBytes += finalFile.length()
                            database.save(current.copy(
                                progress = completedPages * 100f / record.pages.size,
                                downloadedBytes = completedBytes,
                                totalBytes = null,
                                localPath = directory.absolutePath,
                                updatedAtEpochMillis = System.currentTimeMillis()
                            ))
                        }
                    }
                    updateNotification()
                } finally {
                    response.close()
                }
            } catch (error: Throwable) {
                cancelCallsForTask(record.id)
                throw error
            } finally {
                activeCalls.remove(callKey, call)
            }
        }

        val pagesToDownload = record.pages.withIndex().filter { (index, _) -> existingFiles[index] == null }
        val pageSemaphore = Semaphore(record.pageConcurrency.coerceIn(1, 8))
        coroutineScope {
            pagesToDownload.map { (index, page) ->
                async { pageSemaphore.withPermit { downloadPage(index, page) } }
            }.awaitAll()
        }
        database.find(record.id)?.takeIf { it.status == MediaDownloadStatus.DOWNLOADING }?.let {
            database.save(it.copy(status = MediaDownloadStatus.COMPLETED, progress = 100f, localPath = directory.absolutePath, updatedAtEpochMillis = System.currentTimeMillis()))
        }
    }

    private fun cancelCallsForTask(id: String) {
        val prefix = "$id:"
        activeCalls.entries.filter { it.key == id || it.key.startsWith(prefix) }.forEach { (key, call) ->
            call.cancel()
            activeCalls.remove(key, call)
        }
    }

    private fun pauseTask(id: String) {
        database.find(id)?.let { record ->
            if (record.status !in setOf(MediaDownloadStatus.COMPLETED, MediaDownloadStatus.CANCELLED)) {
                database.save(record.copy(status = MediaDownloadStatus.PAUSED, updatedAtEpochMillis = System.currentTimeMillis()))
            }
        }
        activeDownloaders[id]?.cancel()
        cancelCallsForTask(id)
        activeJobs[id]?.cancel()
        updateNotification()
    }

    private fun cancelTask(id: String) {
        database.find(id)?.let { record ->
            if (record.status != MediaDownloadStatus.COMPLETED) database.save(record.copy(status = MediaDownloadStatus.CANCELLED, error = null, updatedAtEpochMillis = System.currentTimeMillis()))
        }
        activeDownloaders[id]?.cancel()
        cancelCallsForTask(id)
        activeJobs[id]?.cancel()
        updateNotification()
    }

    private fun isOnWifi(): Boolean {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun isWifiOnly(preferences: android.content.SharedPreferences, kind: MediaDownloadKind): Boolean = when (kind) {
        MediaDownloadKind.VIDEO -> preferences.getBoolean(
            "downloads_anime_wifi_only",
            preferences.getBoolean("downloads_wifi_only", true),
        )
        MediaDownloadKind.CHAPTER -> preferences.getBoolean(
            "downloads_manga_wifi_only",
            preferences.getBoolean("downloads_wifi_only", true),
        )
    }

    private fun reservedFreeBytes(): Long = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        .getInt("downloads_min_free_mb", 512).coerceIn(256, 2048).toLong() * 1024L * 1024L

    private fun availableBytes(directory: File): Long {
        directory.mkdirs()
        return StatFs(directory.absolutePath).availableBytes
    }

    private fun checkFreeSpace(directory: File) {
        if (availableBytes(directory) < reservedFreeBytes()) {
            throw StorageReserveReached("Paused to preserve the free-space reserve. Free space or lower the reserve to continue.")
        }
    }

    private fun updateNotification() {
        AndroidDownloadNotifications.post(this, AndroidDownloadNotifications.DOWNLOAD_NOTIFICATION_ID,
            AndroidDownloadNotifications.progress(this, database.all()))
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        NotificationManagerCompat.from(this).cancel(AndroidDownloadNotifications.DOWNLOAD_NOTIFICATION_ID)
    }

    override fun onDestroy() {
        runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
        activeDownloaders.values.forEach { runCatching { it.cancel() } }
        activeCalls.values.forEach { it.cancel() }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_PAUSE = "com.crimson.touch.download.PAUSE"
        const val ACTION_PAUSE_ALL = "com.crimson.touch.download.PAUSE_ALL"
        const val ACTION_CANCEL = "com.crimson.touch.download.CANCEL"
        const val ACTION_REFRESH = "com.crimson.touch.download.REFRESH"
        const val EXTRA_TASK_ID = "task_id"
    }
}

private class StorageReserveReached(message: String) : IllegalStateException(message)
