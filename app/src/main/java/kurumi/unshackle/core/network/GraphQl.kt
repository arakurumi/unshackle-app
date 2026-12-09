package kurumi.unshackle.core.network

import kurumi.unshackle.core.common.AppError
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal const val GRAPHQL_PATH = "graphql"
internal const val DEFAULT_LANGUAGE = "en"

internal fun graphQlBody(
    query: String,
    operation: String? = null,
    variables: JsonObjectBuilder.() -> Unit,
): JsonObject = buildJsonObject {
    operation?.let { put("operationName", it) }
    put("query", query)
    putJsonObject("variables", variables)
}

internal fun List<GqlError>?.throwIfFailed() {
    this?.firstOrNull()?.message?.let { throw AppError.InvalidResponse(serverMessage = it) }
}
