package kurumi.unshackle.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed class AppError(
    open val serverMessage: String? = null,
    override val cause: Throwable? = null,
    open val httpStatus: Int? = null,
) : Exception(serverMessage, cause) {

    data class NotConfigured(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = null)

    data class Unauthorized(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = 401)

    data class Forbidden(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = 403)

    data class NotFound(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = 404)

    data class Conflict(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = 409)

    data class Validation(override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = 422)

    data class Server(val status: Int, override val serverMessage: String? = null) :
        AppError(serverMessage, httpStatus = status)

    data class Network(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    data class Timeout(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    data class Tls(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    data class InvalidUrl(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    data class InvalidResponse(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    data class UpdateFailed(
        override val httpStatus: Int? = null,
        override val serverMessage: String? = null,
        override val cause: Throwable? = null,
    ) : AppError(serverMessage, cause, httpStatus)

    data class Unknown(override val serverMessage: String? = null, override val cause: Throwable? = null) :
        AppError(serverMessage, cause)

    val isUnauthorized: Boolean get() = this is Unauthorized || this is Forbidden

    companion object {
        fun from(throwable: Throwable): AppError = when (throwable) {
            is AppErrorException -> throwable.error
            is AppError -> throwable
            is HttpException -> fromHttp(throwable)
            is SocketTimeoutException -> Timeout(cause = throwable)
            is UnknownHostException, is ConnectException -> Network(cause = throwable)
            is SSLException -> Tls(cause = throwable)
            is kotlinx.serialization.SerializationException ->
                InvalidResponse(serverMessage = throwable.message, cause = throwable)
            is IllegalArgumentException -> InvalidUrl(serverMessage = throwable.message, cause = throwable)
            is IOException -> Network(serverMessage = throwable.message, cause = throwable)
            else -> Unknown(serverMessage = throwable.message, cause = throwable)
        }

        fun fromHttp(exception: HttpException): AppError {
            val status = exception.code()
            val message = parseServerMessage(exception)
            return when (status) {
                401 -> Unauthorized(message)
                403 -> Forbidden(message)
                404 -> NotFound(message)
                409 -> Conflict(message)
                422 -> Validation(message)
                in 500..599 -> Server(status, message)
                else -> Unknown(message, exception)
            }
        }

        private fun parseServerMessage(exception: HttpException): String? = runCatching {
            val body = exception.response()?.errorBody()?.string().orEmpty()
            if (body.isBlank()) return@runCatching null
            val json = AppJson.parseToJsonElement(body).jsonObject
            json["error"]?.jsonPrimitive?.contentOrNull
                ?: json["message"]?.jsonPrimitive?.contentOrNull
                ?: json["detail"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }
}

class AppErrorException(val error: AppError) : Exception(error.serverMessage, error.cause)
