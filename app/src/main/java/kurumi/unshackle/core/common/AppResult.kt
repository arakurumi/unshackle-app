package kurumi.unshackle.core.common

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import retrofit2.HttpException
import retrofit2.Response
import kotlinx.coroutines.CancellationException

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Failure -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(value)
    return this
}

inline fun <T> AppResult<T>.onFailure(action: (AppError) -> Unit): AppResult<T> {
    if (this is AppResult.Failure) action(error)
    return this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.value

suspend fun <T> safeApiCall(block: suspend () -> T): AppResult<T> = try {
    AppResult.Success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (throwable: Throwable) {
    AppResult.Failure(AppError.from(throwable))
}

suspend fun safeUnitCall(block: suspend () -> Response<Unit>): AppResult<Unit> = try {
    val response = block()
    if (response.isSuccessful) AppResult.Success(Unit)
    else AppResult.Failure(AppError.from(HttpException(response)))
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (throwable: Throwable) {
    AppResult.Failure(AppError.from(throwable))
}

fun jsonBody(vararg pairs: Pair<String, JsonElement>): JsonObject = buildJsonObject {
    pairs.forEach { (key, value) -> put(key, value) }
}

fun stringJson(value: String): JsonElement = JsonPrimitive(value)

fun boolJson(value: Boolean): JsonElement = JsonPrimitive(value)

fun intJson(value: Int): JsonElement = JsonPrimitive(value)

fun doubleJson(value: Double): JsonElement = JsonPrimitive(value)
