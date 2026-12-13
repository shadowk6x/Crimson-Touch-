package com.crimson.touch.core.network.aniskip

import com.crimson.touch.core.model.AniSkipInterval
import com.crimson.touch.core.network.createHttpClient
import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.providerErrorMessage
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class AniSkipApi(
    private val client: HttpClient = createHttpClient()
) {
    private val baseUrl = "https://api.aniskip.com/v2/skip-times"

    suspend fun getSkipTimes(malId: Long, episodeNumber: Int): ProviderResult<List<AniSkipInterval>> {
        if (malId <= 0L || episodeNumber <= 0) {
            return ProviderResult.Failure(
                ProviderError.InvalidRequest("AniSkip", "MAL ID and episode number must be positive.")
            )
        }
        return try {
            val httpResponse = client.get("$baseUrl/$malId/$episodeNumber?types=op&types=ed")
            if (!httpResponse.status.isSuccess()) {
                val message = try { httpResponse.body<JsonObject>().providerErrorMessage() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
                return ProviderResult.Failure(ProviderError.ApiError("AniSkip", httpResponse.status.value, message))
            }
            val response = try { httpResponse.body<JsonObject>() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                return malformed("AniSkip returned unreadable JSON.")
            }
            val results = response["results"] as? JsonArray
                ?: return malformed("The AniSkip results field is missing or invalid.")

            val intervals = results.map { item ->
                val obj = item as? JsonObject
                    ?: return malformed("An AniSkip result has an invalid shape.")
                val type = (obj["skipType"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    ?: return malformed("An AniSkip result is missing its skip type.")
                val intervalObj = obj["interval"] as? JsonObject
                    ?: return malformed("An AniSkip result is missing its interval.")
                val start = (intervalObj["startTime"] as? JsonPrimitive)?.content?.toFloatOrNull()
                    ?: return malformed("An AniSkip interval has an invalid start time.")
                val end = (intervalObj["endTime"] as? JsonPrimitive)?.content?.toFloatOrNull()
                    ?: return malformed("An AniSkip interval has an invalid end time.")
                if (!start.isFinite() || !end.isFinite() || start < 0f || end < start) {
                    return malformed("An AniSkip interval has invalid time bounds.")
                }

                AniSkipInterval(start = start, end = end, type = type)
            }
            ProviderResult.Success(intervals)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            ProviderResult.Failure(ProviderError.Timeout("AniSkip"))
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.NetworkFailure("AniSkip"))
        }
    }

    private fun malformed(detail: String) =
        ProviderResult.Failure(ProviderError.MalformedResponse("AniSkip", detail))
}
