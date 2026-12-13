package com.crimson.touch.media.anime

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.OkHttpClient
import eu.kanade.tachiyomi.network.DohSettings

@UnstableApi
object MediaDataSourceFactory {

    fun resolveHttpFactory(
        context: Context,
        headers: Map<String, String>,
        okHttpClient: OkHttpClient = DohSettings.applyTo(OkHttpClient.Builder(), context).build(),
        isLocalhost: Boolean = false,
    ): HttpDataSource.Factory {
        val userAgent = headers["User-Agent"] ?: "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36"
        return OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(userAgent)
            .setDefaultRequestProperties(headers)
    }
}
