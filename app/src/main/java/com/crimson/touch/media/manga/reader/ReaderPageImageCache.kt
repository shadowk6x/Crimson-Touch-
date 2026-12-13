package com.crimson.touch.media.manga.reader

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.crimson.touch.BuildConfig
import com.crimson.touch.media.parsers.MangaImage
import eu.kanade.tachiyomi.network.NetworkHelper
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.io.IOException
import java.security.MessageDigest

internal object ReaderPageImageCache {
    data class CachedImage(val file: File, val width: Int, val height: Int)

    fun get(context: Context, image: MangaImage): CachedImage {
        val uri = Uri.parse(image.url)
        when (uri.scheme?.lowercase()) {
            "file" -> return inspect(File(requireNotNull(uri.path)))
            "http", "https" -> Unit
            "content", "android.resource" -> return cacheUri(context, uri, image)
            null -> if (image.url.startsWith("/")) return inspect(File(image.url))
            else -> throw IOException("Unsupported manga page URL")
        }

        val destination = cacheFile(context, image)
        inspectCached(destination)?.let { return it }
        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile, "${destination.name}.part")
        temporary.delete()

        try {
            val request = Request.Builder().url(image.url).apply {
                image.headers.orEmpty().forEach { (name, value) -> header(name, value) }
            }.build()
            Injekt.get<NetworkHelper>().client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Image request failed (${response.code})")
                val body = response.body ?: throw IOException("Image response was empty")
                body.byteStream().use { input ->
                    temporary.outputStream().buffered().use(input::copyTo)
                }
            }
            if (temporary.length() == 0L || !temporary.renameTo(destination)) {
                throw IOException("Image could not be cached")
            }
            return inspect(destination).also { logImage(image.url, it) }
        } catch (error: Throwable) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    private fun cacheUri(context: Context, uri: Uri, image: MangaImage): CachedImage {
        val destination = cacheFile(context, image)
        inspectCached(destination)?.let { return it }
        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile, "${destination.name}.part")
        temporary.delete()
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Manga page could not be opened")
            input.use { source -> temporary.outputStream().buffered().use(source::copyTo) }
            if (temporary.length() == 0L || !temporary.renameTo(destination)) {
                throw IOException("Manga page could not be cached")
            }
            return inspect(destination).also { logImage(image.url, it) }
        } catch (error: Throwable) {
            temporary.delete()
            destination.delete()
            throw error
        }
    }

    private fun cacheFile(context: Context, image: MangaImage): File {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(image.url.toByteArray(Charsets.UTF_8))
        image.headers.orEmpty().toSortedMap(String.CASE_INSENSITIVE_ORDER).forEach { (name, value) ->
            digest.update(name.toByteArray(Charsets.UTF_8))
            digest.update(0)
            digest.update(value.toByteArray(Charsets.UTF_8))
            digest.update(0)
        }
        val key = digest.digest().joinToString("") { "%02x".format(it) }
        return File(File(context.cacheDir, "manga-reader-pages"), "$key.img")
    }

    private fun inspectCached(file: File): CachedImage? {
        if (!file.isFile || file.length() == 0L) return null
        return runCatching { inspect(file) }.getOrNull()
    }

    private fun inspect(file: File): CachedImage {
        if (!file.isFile || file.length() == 0L) throw IOException("Manga page file is empty")
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw IOException("Manga page format could not be read")
        }
        return CachedImage(file, options.outWidth, options.outHeight)
    }

    private fun logImage(url: String, image: CachedImage) {
        if (!BuildConfig.DEBUG) return
        val host = runCatching { Uri.parse(url).host }.getOrNull().orEmpty()
        Log.d("ReaderPageImage", "Loaded ${image.width}x${image.height} ${image.file.length()} bytes from $host")
    }
}
