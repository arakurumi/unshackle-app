package kurumi.unshackle.data.repository

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.safeApiCall
import kurumi.unshackle.core.common.safeUnitCall
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.core.network.UnshackleApi
import kurumi.unshackle.domain.model.ClearFinishedResponse
import kurumi.unshackle.domain.model.ConfigResponse
import kurumi.unshackle.domain.model.DownloadJobRef
import kurumi.unshackle.domain.model.EnvCheckResponse
import kurumi.unshackle.domain.model.Health
import kurumi.unshackle.domain.model.HistoryResponse
import kurumi.unshackle.domain.model.Job
import kurumi.unshackle.domain.model.MaintenanceClearResponse
import kurumi.unshackle.domain.model.PriorityResponse
import kurumi.unshackle.domain.model.RefreshServicesResponse
import kurumi.unshackle.domain.model.SearchResponse
import kurumi.unshackle.domain.model.Service
import kurumi.unshackle.domain.model.Title
import kurumi.unshackle.domain.model.Tracks
import kurumi.unshackle.domain.model.TransportOptions
import kurumi.unshackle.domain.model.buildListTitlesRequest
import kurumi.unshackle.domain.model.buildListTracksRequest
import kurumi.unshackle.domain.model.buildSearchRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnshackleRepository @Inject constructor(
    private val api: UnshackleApi,
    private val settings: SettingsRepository,
) {
    private fun isConfigured(): Boolean = settings.isConfigured()

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> {
        if (!isConfigured()) return AppResult.Failure(AppError.NotConfigured())
        return safeApiCall(block)
    }

    private fun remote(): String? = settings.settings.value.remoteServer.takeIf { it.isNotBlank() }

    suspend fun health(): AppResult<Health> = call { api.health() }

    suspend fun services(): AppResult<List<Service>> = call {
        api.services(remote = remote()).services
    }

    suspend fun search(
        service: String,
        query: String,
        transport: TransportOptions = TransportOptions(remote = remote()),
    ): AppResult<SearchResponse> = call {
        api.search(buildSearchRequest(service, query, transport.copy(remote = transport.remote ?: remote())))
    }

    suspend fun listTitles(
        service: String,
        titleId: String,
        transport: TransportOptions,
        serviceExtras: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
    ): AppResult<List<Title>> = call {
        api.listTitles(buildListTitlesRequest(service, titleId, transport, serviceExtras)).titles
    }

    suspend fun listTracks(
        service: String,
        titleId: String,
        wanted: String?,
        transport: TransportOptions,
        serviceExtras: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
    ): AppResult<Tracks> = call {
        api.listTracks(buildListTracksRequest(service, titleId, wanted, transport, serviceExtras))
    }

    suspend fun download(body: JsonObject): AppResult<DownloadJobRef> = if (!isConfigured()) {
        AppResult.Failure(AppError.NotConfigured())
    } else {
        when (val result = safeApiCall { api.download(body) }) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val response = result.value
                if (!response.isSuccessful) {
                    AppResult.Failure(AppError.from(HttpException(response)))
                } else {
                    val payload = response.body()
                    val jobId = payload?.get("job_id")?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (jobId.isBlank()) {
                        refusal(payload, response.message())
                    } else {
                        AppResult.Success(
                            DownloadJobRef(
                                jobId = jobId,
                                status = payload?.get("status")?.jsonPrimitive?.contentOrNull.orEmpty(),
                                createdTime = payload?.get("created_time")?.jsonPrimitive?.contentOrNull,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun refusal(payload: JsonObject?, fallback: String?): AppResult<DownloadJobRef> {
        val message = payload?.get("message")?.jsonPrimitive?.contentOrNull
            ?: payload?.get("status")?.jsonPrimitive?.contentOrNull?.let { "Server refused the request ($it)." }
            ?: fallback
        return AppResult.Failure(AppError.InvalidResponse(message))
    }

    suspend fun jobs(
        status: String? = null,
        service: String? = null,
        sortBy: String? = "created_time",
        sortOrder: String? = "desc",
        full: Boolean = true,
    ): AppResult<List<Job>> = call {
        api.jobs(status, service, sortBy, sortOrder, full).jobs
    }

    suspend fun job(id: String): AppResult<Job> = call { api.job(id) }

    suspend fun cancelJob(id: String): AppResult<Unit> = if (!isConfigured()) {
        AppResult.Failure(AppError.NotConfigured())
    } else {
        safeUnitCall { api.deleteJob(id) }
    }

    suspend fun retryJob(id: String): AppResult<DownloadJobRef> = call { api.retryJob(id) }

    suspend fun answerJob(id: String, response: String): AppResult<Unit> {
        val result = call { api.answerJob(id, buildJsonObject { put("response", response) }) }
        return when (result) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> result
        }
    }

    suspend fun prioritizeJob(id: String): AppResult<PriorityResponse> = call { api.prioritizeJob(id) }

    suspend fun clearFinishedJobs(): AppResult<ClearFinishedResponse> = call { api.clearFinishedJobs() }

    suspend fun profiles(): AppResult<Map<String, List<String>>> = call { api.profiles().profiles }

    suspend fun config(): AppResult<ConfigResponse> = call { api.config() }

    suspend fun history(limit: Int? = null, service: String? = null): AppResult<HistoryResponse> = call {
        api.history(limit, service)
    }

    suspend fun deleteHistory(id: String): AppResult<Unit> = if (!isConfigured()) {
        AppResult.Failure(AppError.NotConfigured())
    } else {
        safeUnitCall { api.deleteHistory(id) }
    }

    suspend fun clearCache(): AppResult<MaintenanceClearResponse> = call { api.clearCache() }

    suspend fun clearTemp(): AppResult<MaintenanceClearResponse> = call { api.clearTemp() }

    suspend fun refreshServices(): AppResult<RefreshServicesResponse> = call { api.refreshServices() }

    suspend fun envCheck(): AppResult<EnvCheckResponse> = call { api.envCheck() }

    suspend fun listTitlesRaw(body: JsonObject): AppResult<List<Title>> = call { api.listTitles(body).titles }
}
