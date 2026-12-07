package kurumi.unshackle.core.network

import kurumi.unshackle.core.datastore.SettingsRepository
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class ServerUrlInterceptor(
    private val settings: SettingsRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val base = settings.currentBaseUrl().toHttpUrlOrNull()
            ?: throw IOException("Server URL is not configured or invalid")
        val prefix = base.encodedPath.trimEnd('/')
        val newUrl = base.newBuilder()
            .encodedPath(prefix + request.url.encodedPath)
            .encodedQuery(request.url.encodedQuery)
            .build()
        return chain.proceed(request.newBuilder().url(newUrl).build())
    }
}

class AuthInterceptor(
    private val settings: SettingsRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val key = settings.currentApiKey()
        val request = if (key.isBlank()) chain.request()
        else chain.request().newBuilder().header("X-Secret-Key", key).build()
        return chain.proceed(request)
    }
}

class GetRetryInterceptor(private val maxRetries: Int = 1) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request: Request = chain.request()
        var attempt = 0
        while (true) {
            try {
                return chain.proceed(request)
            } catch (error: IOException) {
                if (request.method != "GET" || attempt >= maxRetries) throw error
                attempt++
            }
        }
    }
}
