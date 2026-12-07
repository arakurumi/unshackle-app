package kurumi.unshackle.core.network

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.domain.model.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

sealed interface JobEvent {
    data class Update(val job: Job) : JobEvent
    data class Terminal(val job: Job) : JobEvent
    data class Failed(val error: AppError) : JobEvent
}

@Singleton
class JobEventStream @Inject constructor(
    @Named("sse") private val client: OkHttpClient,
    private val settings: SettingsRepository,
    private val json: Json,
) {
    private val factory: EventSource.Factory = EventSources.createFactory(client)

    fun eventsUrl(jobId: String): HttpUrl? {
        val base = settings.currentBaseUrl().toHttpUrlOrNull() ?: return null
        val builder = base.newBuilder()
            .addPathSegments("api/download/jobs")
            .addPathSegment(jobId)
            .addPathSegment("events")
        settings.currentApiKey().takeIf { it.isNotBlank() }?.let { key ->
            builder.addQueryParameter("secret_key", key)
        }
        return builder.build()
    }

    fun stream(jobId: String): Flow<JobEvent> = callbackFlow {
        val url = eventsUrl(jobId)
        if (url == null) {
            trySend(JobEvent.Failed(AppError.InvalidUrl()))
            close()
            return@callbackFlow
        }
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/event-stream")
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String,
            ) {
                val job = runCatching { json.decodeFromString<Job>(data) }.getOrNull() ?: return
                when (type) {
                    "snapshot", "status", "progress" -> trySend(JobEvent.Update(job))
                    "completed", "failed", "cancelled" -> {
                        trySend(JobEvent.Terminal(job))
                        eventSource.cancel()
                        close()
                    }
                    else -> Unit
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                trySend(JobEvent.Failed(AppError.from(t ?: IllegalStateException("Event stream failed"))))
                close()
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val source = factory.newEventSource(request, listener)
        awaitClose { source.cancel() }
    }
}
