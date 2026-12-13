package com.crimson.touch

import android.content.Context
import android.net.Uri
import androidx.media3.common.MimeTypes
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.ConcurrentHashMap

@UnstableApi
object AndroidDownloadRuntime {
    private val caches = ConcurrentHashMap<String, Cache>()

    @Synchronized
    fun cacheDirectory(context: Context): File {
        val app = context.applicationContext
        val externalDownloads = app.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
            ?: File(app.filesDir, "downloads")
        return when (app.getSharedPreferences("crimson_touch_ui", Context.MODE_PRIVATE)
            .getString("downloads_storage_target", "default")) {
            "internal" -> File(app.filesDir, "Crimson Touch/Anime")
            "external" -> File(externalDownloads, "Crimson Touch/Anime")
            else -> legacyCacheDirectory(app)
        }
    }

    fun legacyCacheDirectory(context: Context): File = File(context.applicationContext.filesDir, "offline_media3")

    @Synchronized
    fun cache(context: Context, directory: File = cacheDirectory(context)): Cache =
        caches.computeIfAbsent(directory.absolutePath) {
            SimpleCache(
                directory,
                NoOpCacheEvictor(),
                StandaloneDatabaseProvider(context.applicationContext),
            )
        }

    fun cacheDataSourceFactory(
        context: Context,
        headers: Map<String, String> = emptyMap(),
        offlineOnly: Boolean = false,
        directory: File = cacheDirectory(context),
    ): CacheDataSource.Factory {
        val upstream = if (offlineOnly) FileDataSource.Factory() else DefaultHttpDataSource.Factory()
            .setUserAgent(headers["User-Agent"] ?: "Crimson Touch Android")
            .setDefaultRequestProperties(headers)
        return CacheDataSource.Factory()
            .setCache(cache(context, directory))
            .setUpstreamDataSourceFactory(upstream)
    }

    fun downloader(
        context: Context,
        record: MediaDownloadRecord,
        executor: Executor = Executor { runnable -> runnable.run() },
    ): Downloader {
        val uri = requireNotNull(record.uri)
        val directory = record.storagePath?.let(::File) ?: legacyCacheDirectory(context)
        val request = DownloadRequest.Builder(record.id, Uri.parse(uri))
            .setMimeType(record.mimeType)
            .setCustomCacheKey((record.cacheKey ?: record.identityKey)
                .takeIf { record.mimeType !in setOf(MimeTypes.APPLICATION_M3U8, MimeTypes.APPLICATION_MPD) })
            .build()
        val factory = DefaultDownloaderFactory(
            cacheDataSourceFactory(context, record.headers, directory = directory),
            executor
        )
        return factory.createDownloader(request)
    }

    fun removeVideo(context: Context, record: MediaDownloadRecord) {
        runCatching { downloader(context, record).remove() }
    }
}
