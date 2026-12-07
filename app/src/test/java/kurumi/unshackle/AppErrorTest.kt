package kurumi.unshackle.core

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppErrorException
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.safeApiCall
import kurumi.unshackle.domain.model.Health
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class AppErrorTest {
    private fun httpError(code: Int, body: String): HttpException = HttpException(
        Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun `http statuses map to typed errors and keep the server message`() {
        val unauthorized = AppError.from(httpError(401, "{\"error\":\"bad key\"}"))
        assertTrue(unauthorized is AppError.Unauthorized)
        assertEquals("bad key", unauthorized.serverMessage)

        val validation = AppError.from(httpError(422, "{\"message\":\"invalid option\"}"))
        assertTrue(validation is AppError.Validation)
        assertEquals("invalid option", validation.serverMessage)

        val server = AppError.from(httpError(503, "not json"))
        assertTrue(server is AppError.Server)
        assertEquals(503, server.httpStatus)
    }

    @Test
    fun `io failures map to network and timeout`() {
        assertTrue(AppError.from(IOException("down")) is AppError.Network)
        assertTrue(AppError.from(SocketTimeoutException("slow")) is AppError.Timeout)
    }

    @Test
    fun `safe api call never throws`() = runTest {
        val failure = safeApiCall<Unit> { throw AppErrorException(AppError.Unauthorized("nope")) }
        assertTrue(failure is AppResult.Failure)
        assertTrue((failure as AppResult.Failure).error is AppError.Unauthorized)

        val success = safeApiCall { 42 }
        assertEquals(42, (success as AppResult.Success).value)
    }

    @Test
    fun `app json tolerates unknown keys`() {
        val health = AppJson.decodeFromString<Health>(
            "{\"status\":\"ok\",\"version\":\"1.2.3\",\"extra\":123}",
        )
        assertEquals("ok", health.status)
        assertEquals("1.2.3", health.version)
    }
}
