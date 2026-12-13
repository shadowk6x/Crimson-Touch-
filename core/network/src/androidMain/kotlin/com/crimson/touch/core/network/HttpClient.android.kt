package com.crimson.touch.core.network

import eu.kanade.tachiyomi.network.DohSettings
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRedirect
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json

actual fun createHttpClient(): HttpClient {
    val appContext = ExtensionRuntimeContext.context
    return HttpClient(OkHttp) {
        engine {
            if (appContext != null) {
                config {
                    DohSettings.applyTo(this, appContext)
                }
            }
        }
        install(HttpRedirect)
        install(ContentNegotiation) {
            json(jsonConfiguration)
        }
        defaultRequest {
            header(
                HttpHeaders.UserAgent,
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36 CrimsonTouch/1.0"
            )
        }
    }
}
