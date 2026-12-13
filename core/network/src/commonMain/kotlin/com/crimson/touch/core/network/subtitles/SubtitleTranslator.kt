package com.crimson.touch.core.network.subtitles

import com.crimson.touch.core.model.SubtitleCue
import com.crimson.touch.core.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

class SubtitleTranslator(
    private val client: HttpClient = createHttpClient()
) {
    private val translationCache = mutableMapOf<String, String>()
    private var cachedTargetLang: String = ""

    fun clearCache() {
        translationCache.clear()
        cachedTargetLang = ""
    }

    fun lookup(text: String): String? {
        val key = text.trim()
        return translationCache[key]
    }

    fun manualAdd(original: String, translated: String) {
        val key = original.trim()
        if (key.isNotEmpty() && translated.isNotEmpty()) {
            translationCache[key] = translated
        }
    }

    suspend fun translateSingle(text: String, targetLang: String): String = withContext(Dispatchers.Default) {
        if (text.isBlank() || targetLang.isBlank() || targetLang.equals("none", ignoreCase = true)) {
            return@withContext text
        }
        val key = text.trim()
        lookup(key)?.let { return@withContext it }

        val translated = performGoogleTranslate(key, targetLang)
        if (translated.isNotBlank()) {
            translationCache[key] = translated
            return@withContext translated
        }
        text
    }

    suspend fun preTranslateCues(
        cues: List<SubtitleCue>,
        targetLang: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): Boolean = withContext(Dispatchers.Default) {
        if (cues.isEmpty() || targetLang.isBlank() || targetLang.equals("none", ignoreCase = true)) {
            return@withContext false
        }

        if (cachedTargetLang != targetLang) {
            clearCache()
            cachedTargetLang = targetLang
        }

        val uniqueTexts = cues.map { it.text.trim() }.filter { it.isNotEmpty() }.distinct()
        val total = uniqueTexts.size
        var done = 0

        val batchSize = 30
        val concurrency = 5

        for (i in uniqueTexts.indices step batchSize) {
            val batch = uniqueTexts.subList(i, (i + batchSize).coerceAtMost(total))
            for (j in batch.indices step concurrency) {
                val slice = batch.subList(j, (j + concurrency).coerceAtMost(batch.size))
                slice.map { text ->
                    async {
                        if (!translationCache.containsKey(text)) {
                            val res = performGoogleTranslate(text, targetLang)
                            if (res.isNotBlank()) {
                                translationCache[text] = res
                            }
                        }
                    }
                }.awaitAll()
            }
            done = (i + batch.size).coerceAtMost(total)
            onProgress(done, total)
        }
        true
    }

    private suspend fun performGoogleTranslate(text: String, targetLang: String): String {
        return try {
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=${encodeUriComponent(text)}"
            val resp = client.get(url)
            if (!resp.status.isSuccess()) return ""
            val jsonArray = resp.body<JsonArray>()
            if (jsonArray.isEmpty()) return ""
            val firstArray = jsonArray[0] as? JsonArray ?: return ""

            val builder = StringBuilder()
            for (element in firstArray) {
                val partArray = element as? JsonArray ?: continue
                if (partArray.isNotEmpty()) {
                    val translatedChunk = (partArray[0] as? JsonPrimitive)?.content.orEmpty()
                    builder.append(translatedChunk)
                }
            }
            builder.toString().trim()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            ""
        }
    }

    private fun encodeUriComponent(str: String): String {
        return str.replace("%", "%25")
            .replace(" ", "%20")
            .replace("\n", "%0A")
            .replace("&", "%26")
            .replace("?", "%3F")
            .replace("#", "%23")
    }
}
