package com.crimson.touch.core.network.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class GraphQLRequest(
    val query: String,
    val variables: JsonObject? = null
)

@Serializable
data class GraphQLResponse<T>(
    val data: T? = null,
    val errors: List<GraphQLError>? = null
)

@Serializable
data class GraphQLError(
    val message: String,
    val status: Int? = null
)

@Serializable
data class AniSkipResponse(
    val statusCode: Int = 200,
    val message: String? = null,
    val found: Boolean = false,
    val results: List<AniSkipInterval> = emptyList()
)

@Serializable
data class AniSkipInterval(
    val interval: AniSkipTime,
    val skipType: String,
    val skipId: String? = null,
    val episodeLength: Double = 0.0
)

@Serializable
data class AniSkipTime(
    val startTime: Double,
    val endTime: Double
)
