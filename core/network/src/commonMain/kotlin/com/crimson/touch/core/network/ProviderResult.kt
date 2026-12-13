package com.crimson.touch.core.network

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Result for provider operations where an empty value can be a successful response. */
sealed interface ProviderResult<out T> {
    data class Success<T>(val value: T) : ProviderResult<T>
    data class Failure(val error: ProviderError) : ProviderResult<Nothing>
}

sealed interface ProviderError {
    data class ApiError(
        val provider: String,
        val httpStatus: Int,
        val message: String? = null
    ) : ProviderError

    data class NetworkFailure(val provider: String) : ProviderError
    data class Timeout(val provider: String) : ProviderError
    data class MalformedResponse(val provider: String, val detail: String) : ProviderError
    data class InvalidRequest(val provider: String, val detail: String) : ProviderError
}

/** Extracts only a provider-supplied error message; callers must not log request credentials. */
internal fun JsonObject.providerErrorMessage(): String? {
    (this["message"] as? JsonPrimitive)?.contentOrNull?.let { return it }
    (this["error"] as? JsonPrimitive)?.contentOrNull?.let { return it }
    val errors = this["errors"] as? JsonArray
    return errors?.firstNotNullOfOrNull { error ->
        (error as? JsonObject)?.get("message")?.let { it as? JsonPrimitive }?.contentOrNull
    }
}
