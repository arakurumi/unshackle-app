package kurumi.unshackle

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.data.update.asUpdateError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateErrorTest {

    @Test
    fun `github forbidden becomes an update failure without a leaked message`() {
        val mapped = AppError.Forbidden(serverMessage = "API rate limit exceeded").asUpdateError()
        assertTrue(mapped is AppError.UpdateFailed)
        assertEquals(403, mapped.httpStatus)
        assertNull(mapped.serverMessage)
    }

    @Test
    fun `every server error becomes an update failure`() {
        listOf(
            AppError.Unauthorized(),
            AppError.NotFound(),
            AppError.Validation(),
            AppError.Server(503),
            AppError.Unknown(),
        ).forEach { error ->
            assertTrue(error.asUpdateError() is AppError.UpdateFailed)
        }
    }

    @Test
    fun `connection problems become an update failure`() {
        listOf(AppError.Network(), AppError.Timeout(), AppError.Tls()).forEach { error ->
            assertTrue(error.asUpdateError() is AppError.UpdateFailed)
        }
    }

    @Test
    fun `an update failure stays untouched`() {
        val original = AppError.UpdateFailed(httpStatus = 403)
        assertEquals(original, original.asUpdateError())
    }
}
