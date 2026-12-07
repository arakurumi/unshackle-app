package kurumi.unshackle.core.network

import kurumi.unshackle.domain.model.ClearFinishedResponse
import kurumi.unshackle.domain.model.ConfigResponse
import kurumi.unshackle.domain.model.DownloadJobRef
import kurumi.unshackle.domain.model.EnvCheckResponse
import kurumi.unshackle.domain.model.Health
import kurumi.unshackle.domain.model.HistoryResponse
import kurumi.unshackle.domain.model.Job
import kurumi.unshackle.domain.model.JobsResponse
import kurumi.unshackle.domain.model.MaintenanceClearResponse
import kurumi.unshackle.domain.model.PriorityResponse
import kurumi.unshackle.domain.model.ProfilesResponse
import kurumi.unshackle.domain.model.RefreshServicesResponse
import kurumi.unshackle.domain.model.SearchResponse
import kurumi.unshackle.domain.model.ServicesResponse
import kurumi.unshackle.domain.model.StatusResponse
import kurumi.unshackle.domain.model.TitlesResponse
import kurumi.unshackle.domain.model.Tracks
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface UnshackleApi {
    @GET("api/health")
    suspend fun health(): Health

    @GET("api/services")
    suspend fun services(@Query("remote") remote: String? = null): ServicesResponse

    @POST("api/search")
    suspend fun search(@Body body: JsonObject): SearchResponse

    @POST("api/list-titles")
    suspend fun listTitles(@Body body: JsonObject): TitlesResponse

    @POST("api/list-tracks")
    suspend fun listTracks(@Body body: JsonObject): Tracks

    @POST("api/download")
    suspend fun download(@Body body: JsonObject): Response<JsonObject>

    @GET("api/download/jobs")
    suspend fun jobs(
        @Query("status") status: String? = null,
        @Query("service") service: String? = null,
        @Query("sort_by") sortBy: String? = null,
        @Query("sort_order") sortOrder: String? = null,
        @Query("full") full: Boolean? = null,
    ): JobsResponse

    @GET("api/download/jobs/{id}")
    suspend fun job(@Path("id") id: String): Job

    @DELETE("api/download/jobs/{id}")
    suspend fun deleteJob(@Path("id") id: String): Response<Unit>

    @POST("api/download/jobs/{id}/retry")
    suspend fun retryJob(@Path("id") id: String): DownloadJobRef

    @POST("api/download/jobs/{id}/input")
    suspend fun answerJob(@Path("id") id: String, @Body body: JsonObject): StatusResponse

    @POST("api/download/jobs/{id}/priority")
    suspend fun prioritizeJob(@Path("id") id: String): PriorityResponse

    @POST("api/download/jobs/clear-finished")
    suspend fun clearFinishedJobs(): ClearFinishedResponse

    @GET("api/profiles")
    suspend fun profiles(): ProfilesResponse

    @GET("api/config")
    suspend fun config(): ConfigResponse

    @GET("api/history")
    suspend fun history(
        @Query("limit") limit: Int? = null,
        @Query("service") service: String? = null,
    ): HistoryResponse

    @DELETE("api/history/{id}")
    suspend fun deleteHistory(@Path("id") id: String): Response<Unit>

    @POST("api/maintenance/clear-cache")
    suspend fun clearCache(): MaintenanceClearResponse

    @POST("api/maintenance/clear-temp")
    suspend fun clearTemp(): MaintenanceClearResponse

    @POST("api/maintenance/refresh-services")
    suspend fun refreshServices(): RefreshServicesResponse

    @GET("api/env/check")
    suspend fun envCheck(): EnvCheckResponse
}
