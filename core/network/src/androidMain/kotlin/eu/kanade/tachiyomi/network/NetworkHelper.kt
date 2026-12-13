package eu.kanade.tachiyomi.network

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import okhttp3.CompressionInterceptor
import okhttp3.Gzip
import okhttp3.OkHttpClient
import okhttp3.brotli.Brotli
import okhttp3.zstd.Zstd
import java.util.concurrent.TimeUnit
import eu.kanade.tachiyomi.network.interceptor.UncaughtExceptionInterceptor
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import eu.kanade.tachiyomi.network.interceptor.CloudflareInterceptor

/** Small, app-owned implementation of the network surface expected by Aniyomi extensions. */
class NetworkHelper(context: Context) {
    val cookieJar = AndroidCookieJar()

    val client: OkHttpClient = DohSettings.applyTo(OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .addInterceptor(UncaughtExceptionInterceptor())
        .addInterceptor(
            UserAgentInterceptor(::defaultUserAgentProvider),
        )
        .addInterceptor(
            CloudflareInterceptor(context.applicationContext, cookieJar) {
                defaultUserAgentProvider()
            },
        )
        .addInterceptor(CompressionInterceptor(Zstd, Brotli, Gzip))
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(2, TimeUnit.MINUTES), context.applicationContext)
        .build()

    companion object {
        /** Match the device's active WebView so extensions and browser challenges use one UA. */
        fun defaultUserAgentProvider(): String {
            val runtimeContext = ExtensionRuntimeContext.context
            return if (runtimeContext != null) {
                runCatching { WebSettings.getDefaultUserAgent(runtimeContext) }
                    .getOrDefault(FALLBACK_USER_AGENT)
            } else {
                FALLBACK_USER_AGENT
            }
        }

        private val FALLBACK_USER_AGENT =
            "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; ${Build.MODEL}) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36"
    }
}
