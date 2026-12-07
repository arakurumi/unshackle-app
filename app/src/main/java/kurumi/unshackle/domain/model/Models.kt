package kurumi.unshackle.domain.model

import kurumi.unshackle.core.common.LenientIntSerializer
import kurumi.unshackle.core.common.StringOrListSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class Health(
    val status: String = "",
    val version: String = "",
    @SerialName("code_hash") val codeHash: String? = null,
    @SerialName("update_check") val updateCheck: UpdateCheck? = null,
)

@Serializable
data class UpdateCheck(
    @SerialName("update_available") val updateAvailable: Boolean = false,
    @SerialName("current_version") val currentVersion: String = "",
    @SerialName("latest_version") val latestVersion: String? = null,
)

@Serializable
data class CliParam(
    val name: String = "",
    val kind: String = "option",
    val required: Boolean? = null,
    val opts: List<String> = emptyList(),
    @SerialName("is_flag") val isFlag: Boolean? = null,
    val default: JsonElement? = null,
    val help: String? = null,
    val type: String? = null,
    val choices: List<String> = emptyList(),
    val multiple: Boolean? = null,
)

@Serializable
data class Service(
    val tag: String = "",
    val aliases: List<String> = emptyList(),
    val geofence: List<String> = emptyList(),
    @SerialName("title_regex")
    @Serializable(with = StringOrListSerializer::class)
    val titleRegex: List<String> = emptyList(),
    val url: String = "",
    val help: String = "",
    @SerialName("cli_params") val cliParams: List<CliParam> = emptyList(),
    @SerialName("has_search") val hasSearch: Boolean? = null,
)

@Serializable
data class SearchResult(
    val id: String = "",
    val title: String = "",
    val description: String? = null,
    val label: String? = null,
    val url: String? = null,
)

@Serializable
data class SearchResponse(
    val results: List<SearchResult> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class TitleAvailability(
    val paid: Boolean? = null,
    val access: String? = null,
)

@Serializable
data class Title(
    val availability: TitleAvailability? = null,
    val type: String = "",
    val name: String = "",
    val id: String = "",
    val language: String? = null,
    val description: String? = null,
    val date: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    val year: Int? = null,
    @SerialName("series_title") val seriesTitle: String? = null,
    val season: Int? = null,
    val number: Int? = null,
    val part: Int? = null,
)

@Serializable
data class TrackDrm(
    val type: String = "",
)

@Serializable
data class VideoTrack(
    val id: String = "",
    val codec: String = "",
    @SerialName("codec_display") val codecDisplay: String = "",
    val bitrate: Long? = null,
    val width: Int = 0,
    val height: Int = 0,
    val resolution: String? = null,
    val fps: Double? = null,
    val range: String = "SDR",
    @SerialName("range_display") val rangeDisplay: String = "",
    val language: String? = null,
    val drm: List<JsonElement>? = null,
    val descriptor: String = "",
)

@Serializable
data class AudioTrack(
    val id: String = "",
    val codec: String = "",
    @SerialName("codec_display") val codecDisplay: String = "",
    val bitrate: Long? = null,
    val channels: Double? = null,
    val language: String? = null,
    @SerialName("is_original") val isOriginal: Boolean = false,
    val atmos: Boolean = false,
    val descriptive: Boolean = false,
    val drm: List<JsonElement>? = null,
    val descriptor: String = "",
)

@Serializable
data class SubtitleTrack(
    val id: String = "",
    val codec: String = "",
    val language: String? = null,
    val forced: Boolean = false,
    val sdh: Boolean = false,
    val cc: Boolean = false,
    val descriptor: String = "",
)

@Serializable
data class Tracks(
    val title: Title = Title(),
    val video: List<VideoTrack> = emptyList(),
    val audio: List<AudioTrack> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
)

@Serializable
data class TrackProgress(
    val label: String = "",
    val progress: Double = 0.0,
    val speed: String? = null,
)

@Serializable
data class SkippedSubtitle(
    val id: String = "",
    val language: String = "",
    val title: String? = null,
)

@Serializable
data class Job(
    @SerialName("job_id") val jobId: String = "",
    val status: String = "",
    @SerialName("created_time") val createdTime: String? = null,
    val progress: Double? = null,
    val service: String? = null,
    @SerialName("title_id") val titleId: String? = null,
    val title: String? = null,
    val phase: String? = null,
    @SerialName("current_title") val currentTitle: String? = null,
    @SerialName("completed_tracks") @Serializable(with = LenientIntSerializer::class) val completedTracks: Int? = null,
    @SerialName("total_tracks") @Serializable(with = LenientIntSerializer::class) val totalTracks: Int? = null,
    @SerialName("active_tracks") val activeTracks: List<String> = emptyList(),
    @SerialName("track_progress") val trackProgress: List<TrackProgress>? = null,
    @SerialName("segments_done") @Serializable(with = LenientIntSerializer::class) val segmentsDone: Int? = null,
    @SerialName("segments_total") @Serializable(with = LenientIntSerializer::class) val segmentsTotal: Int? = null,
    val speed: String? = null,
    val eta: String? = null,
    val message: String? = null,
    val error: String? = null,
    @SerialName("skipped_subtitles") val skippedSubtitles: List<SkippedSubtitle>? = null,
    @SerialName("input_prompt") val inputPrompt: String? = null,
    val notice: String? = null,
    val qr: String? = null,
    val parameters: JsonObject? = null,
    @SerialName("started_time") val startedTime: String? = null,
    @SerialName("completed_time") val completedTime: String? = null,
    @SerialName("output_files") val outputFiles: List<String> = emptyList(),
    @SerialName("error_message") val errorMessage: String? = null,
    @SerialName("error_code") val errorCode: String? = null,
    @SerialName("error_details") val errorDetails: String? = null,
    @SerialName("error_traceback") val errorTraceback: String? = null,
    @SerialName("worker_stderr") val workerStderr: String? = null,
)

@Serializable
data class DownloadJobRef(
    @SerialName("job_id") val jobId: String = "",
    val status: String = "",
    @SerialName("created_time") val createdTime: String? = null,
)

@Serializable
data class StatusResponse(val status: String = "")

@Serializable
data class PriorityResponse(
    @SerialName("job_id") val jobId: String = "",
    val position: String = "",
)

@Serializable
data class ClearFinishedResponse(val removed: Int = 0)

@Serializable
data class ProfilesResponse(val profiles: Map<String, List<String>> = emptyMap())

@Serializable
data class Directories(
    val downloads: String = "",
    val temp: String = "",
    val cache: String = "",
)

@Serializable
data class ServeConfig(
    @SerialName("max_concurrent_downloads") val maxConcurrentDownloads: Int = 0,
    @SerialName("job_retention_hours") val jobRetentionHours: Int = 0,
    @SerialName("history_limit") val historyLimit: Int = 0,
    val services: List<String>? = null,
    @SerialName("remote_only") val remoteOnly: Boolean = false,
    @SerialName("cdm_overrides") val cdmOverrides: JsonElement? = null,
    @SerialName("allow_job_credentials") val allowJobCredentials: Boolean = false,
)

@Serializable
data class ServerConfig(
    val dl: JsonObject? = null,
    val serve: ServeConfig? = null,
    val directories: Directories? = null,
    val services: List<String> = emptyList(),
    @SerialName("remote_services") val remoteServices: List<String> = emptyList(),
)

@Serializable
data class ConfigResponse(val config: ServerConfig = ServerConfig())

@Serializable
data class HistoryEntry(
    @SerialName("job_id") val jobId: String = "",
    val service: String = "",
    @SerialName("title_id") val titleId: String = "",
    val title: String? = null,
    val status: String = "",
    @SerialName("created_time") val createdTime: String? = null,
    @SerialName("completed_time") val completedTime: String? = null,
    @SerialName("output_files") val outputFiles: List<String> = emptyList(),
    val parameters: JsonObject? = null,
    @SerialName("error_message") val errorMessage: String? = null,
)

@Serializable
data class HistoryResponse(
    val history: List<HistoryEntry> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class MaintenanceClearResponse(
    val cleared: Boolean = false,
    @SerialName("freed_bytes") val freedBytes: Long = 0,
)

@Serializable
data class RepoRefresh(
    val spec: String = "",
    val updated: Boolean = false,
    val changes: List<String> = emptyList(),
)

@Serializable
data class RefreshServicesResponse(
    val refreshed: Boolean = false,
    val repos: List<RepoRefresh> = emptyList(),
)

@Serializable
data class EnvCheck(
    val name: String = "",
    val installed: Boolean = false,
    val version: String? = null,
    val required: Boolean = false,
)

@Serializable
data class EnvCheckResponse(val checks: List<EnvCheck> = emptyList())

@Serializable
data class ServicesResponse(val services: List<Service> = emptyList())

@Serializable
data class TitlesResponse(val titles: List<Title> = emptyList())

@Serializable
data class JobsResponse(val jobs: List<Job> = emptyList())
