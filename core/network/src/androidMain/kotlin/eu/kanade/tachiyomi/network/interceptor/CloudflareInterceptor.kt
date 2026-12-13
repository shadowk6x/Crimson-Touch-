package eu.kanade.tachiyomi.network.interceptor

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import eu.kanade.tachiyomi.network.AndroidCookieJar
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Retries a Cloudflare challenge through WebView and the shared WebView cookie store. */
class CloudflareInterceptor(
    private val context: Context,
    private val cookieJar: AndroidCookieJar,
    private val defaultUserAgentProvider: () -> String,
) : Interceptor {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        if (!isChallenge(response) || !request.method.equals("GET", ignoreCase = true)) return response

        val previousClearance = cookieJar.read(request.url)
            .firstOrNull { it.name == CLEARANCE_COOKIE }
            ?.value
        response.close()
        cookieJar.remove(request.url, CLEARANCE_COOKIE)

        if (Looper.myLooper() == Looper.getMainLooper() || !solveChallenge(request, previousClearance)) {
            throw IOException("Cloudflare challenge could not be completed")
        }

        return chain.proceed(request)
    }

    private fun isChallenge(response: Response): Boolean {
        val hasCloudflareHeaders = response.header("cf-ray") != null ||
            response.header("cf-mitigated") != null ||
            response.header("server")?.contains("cloudflare", ignoreCase = true) == true
        if (!hasCloudflareHeaders) return false

        val body = runCatching { response.peekBody(MAX_CHALLENGE_BODY_BYTES).string() }
            .getOrDefault("")
            .lowercase()
        val challengeBody = CHALLENGE_MARKERS.any(body::contains)
        val explicitChallenge = response.header("cf-mitigated")?.contains("challenge", ignoreCase = true) == true
        return explicitChallenge || (response.code in CHALLENGE_STATUS_CODES && challengeBody)
    }

    private fun solveChallenge(request: Request, previousClearance: String?): Boolean {
        val latch = CountDownLatch(1)
        val completed = AtomicBoolean(false)
        val webViewRef = AtomicReference<WebView?>()
        val startAt = SystemClock.elapsedRealtime()

        val pollForClearance = object : Runnable {
            override fun run() {
                val clearance = cookieJar.read(request.url)
                    .firstOrNull { it.name == CLEARANCE_COOKIE }
                    ?.value
                if (!clearance.isNullOrBlank() && clearance != previousClearance) {
                    completed.set(true)
                    latch.countDown()
                } else if (SystemClock.elapsedRealtime() - startAt >= CHALLENGE_TIMEOUT_MS) {
                    latch.countDown()
                } else {
                    mainHandler.postDelayed(this, COOKIE_POLL_INTERVAL_MS)
                }
            }
        }

        mainHandler.post {
            runCatching {
                WebView(context).apply {
                    webViewRef.set(this)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = request.header("User-Agent") ?: defaultUserAgentProvider()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            mainHandler.removeCallbacks(pollForClearance)
                            mainHandler.post(pollForClearance)
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: android.webkit.WebResourceRequest,
                            error: android.webkit.WebResourceError,
                        ) {
                            if (request.isForMainFrame) latch.countDown()
                        }
                    }
                    loadUrl(request.url.toString(), request.toWebViewHeaders())
                }
            }.onFailure { error ->
                Log.w(TAG, "Could not start the Cloudflare WebView", error)
                latch.countDown()
            }
        }

        val completedInTime = runCatching {
            latch.await(CHALLENGE_TIMEOUT_MS + 1_000L, TimeUnit.MILLISECONDS)
        }.getOrDefault(false)
        mainHandler.post {
            mainHandler.removeCallbacks(pollForClearance)
            webViewRef.getAndSet(null)?.let { webView ->
                runCatching {
                    webView.stopLoading()
                    webView.destroy()
                }
            }
        }
        return completedInTime && completed.get()
    }

    private fun Request.toWebViewHeaders(): Map<String, String> = buildMap {
        for (index in 0 until headers.size) {
            val name = headers.name(index)
            if (name.lowercase() !in WEBVIEW_OMITTED_HEADERS) {
                put(name, headers.value(index))
            }
        }
    }

    private companion object {
        const val TAG = "CrimsonCloudflare"
        const val CLEARANCE_COOKIE = "cf_clearance"
        const val MAX_CHALLENGE_BODY_BYTES = 32_768L
        const val CHALLENGE_TIMEOUT_MS = 30_000L
        const val COOKIE_POLL_INTERVAL_MS = 350L
        val CHALLENGE_STATUS_CODES = setOf(403, 503)
        val CHALLENGE_MARKERS = listOf(
            "just a moment",
            "window._cf_chl_opt",
            "challenge-running",
            "challenge-error-title",
            "cf-turnstile",
            "cf-browser-verification",
            "attention required! | cloudflare",
        )
        val WEBVIEW_OMITTED_HEADERS = setOf(
            "host",
            "content-length",
            "connection",
            "cookie",
            "cookie2",
            "accept-encoding",
            "transfer-encoding",
            "upgrade",
        )
    }
}
