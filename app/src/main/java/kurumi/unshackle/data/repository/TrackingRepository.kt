package kurumi.unshackle.data.repository

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.database.TrackDao
import kurumi.unshackle.core.database.TrackEntity
import kurumi.unshackle.core.database.TrackItemEntity
import kurumi.unshackle.core.database.TrackWithCounts
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.domain.model.DownloadJobRef
import kurumi.unshackle.domain.model.buildDownloadRequestFromPreset
import kurumi.unshackle.domain.model.buildListRequestFromPreset
import kurumi.unshackle.domain.model.withoutEpisodePicks
import kurumi.unshackle.domain.model.diffEpisodeCodes
import kurumi.unshackle.domain.model.wantedCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface TrackState {
    data object Active : TrackState
    data object Paused : TrackState

    val value: String get() = if (this is Active) "active" else "paused"
}

data class TrackCheckResult(
    val trackId: String,
    val label: String,
    val newCodes: List<String>,
    val error: AppError? = null,
)

data class TrackingSweepResult(val results: List<TrackCheckResult>) {
    val newCount: Int get() = results.sumOf { it.newCodes.size }
    val failedCount: Int get() = results.count { it.error != null }
}

@Singleton
class TrackingRepository @Inject constructor(
    private val dao: TrackDao,
    private val unshackle: UnshackleRepository,
    private val settings: SettingsRepository,
) {
    fun observeTracks(): Flow<List<TrackWithCounts>> = dao.observeTracks()

    fun observeUnseenTotal(): Flow<Int> = dao.observeTracks().map { tracks ->
        tracks.sumOf { it.unseen }
    }

    fun observeTrack(id: String): Flow<TrackEntity?> = dao.observeTrack(id)

    fun observeItems(trackId: String): Flow<List<TrackItemEntity>> = dao.observeItems(trackId)

    suspend fun findTrack(service: String, titleId: String, remote: String?): TrackEntity? =
        dao.findTrack(service, titleId, remote?.takeIf { it.isNotBlank() })

    suspend fun addSeriesTrack(
        service: String,
        titleId: String,
        label: String,
        preset: JsonObject,
        remote: String?,
        seedCodes: List<Pair<String, String?>>,
        baseline: Boolean,
        coverUrl: String?,
        seriesTitle: String?,
    ): AppResult<String> = runCatching {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.insertTrack(
            TrackEntity(
                id = id,
                service = service,
                titleId = titleId,
                label = label.ifBlank { seriesTitle ?: titleId },
                presetJson = preset.toString(),
                state = TrackState.Active.value,
                addedAt = now,
                lastCheckedAt = null,
                lastError = null,
                intervalMinutes = null,
                remote = remote?.takeIf { it.isNotBlank() },
                coverUrl = coverUrl,
                seriesTitle = seriesTitle,
            ),
        )
        if (seedCodes.isNotEmpty()) {
            val unique = seedCodes.distinctBy { it.first }
            dao.insertItems(
                unique.map { (code, title) ->
                    TrackItemEntity(
                        trackId = id,
                        code = code,
                        title = title,
                        firstSeen = now,
                        seenAt = if (baseline) now else null,
                        goneAt = null,
                    )
                },
            )
        }
        id
    }.fold(
        onSuccess = { AppResult.Success(it) },
        onFailure = { AppResult.Failure(AppError.Unknown(it.message, it)) },
    )

    suspend fun setState(track: TrackEntity, state: TrackState) {
        dao.updateTrack(track.copy(state = state.value))
    }

    suspend fun rename(track: TrackEntity, label: String) {
        if (label.isBlank()) return
        dao.updateTrack(track.copy(label = label.trim()))
    }

    suspend fun setInterval(track: TrackEntity, minutes: Int?) {
        dao.updateTrack(track.copy(intervalMinutes = minutes?.coerceAtLeast(15)))
    }

    suspend fun updateSettings(track: TrackEntity, label: String, intervalMinutes: Int?) {
        dao.updateTrack(
            track.copy(
                label = label.trim().ifBlank { track.label },
                intervalMinutes = intervalMinutes?.let { it.coerceAtLeast(15) },
            ),
        )
    }

    fun presetOf(track: TrackEntity): JsonObject? = parsePreset(track)

    suspend fun updatePreset(track: TrackEntity, preset: JsonObject) {
        dao.updateTrack(track.copy(presetJson = preset.withoutEpisodePicks().toString()))
    }

    suspend fun delete(trackId: String) = dao.deleteTrack(trackId)

    suspend fun markSeen(trackId: String, codes: List<String>) {
        if (codes.isEmpty()) dao.markAllSeen(trackId, System.currentTimeMillis())
        else dao.markSeen(trackId, codes, System.currentTimeMillis())
    }

    suspend fun markAllSeen(trackId: String) = dao.markAllSeen(trackId, System.currentTimeMillis())

    suspend fun markAllSeenGlobally() = dao.markAllSeenGlobally(System.currentTimeMillis())

    suspend fun downloadItem(track: TrackEntity, code: String): AppResult<DownloadJobRef> {
        val preset = parsePreset(track) ?: return AppResult.Failure(AppError.InvalidResponse("Invalid tracking preset"))
        val body = buildDownloadRequestFromPreset(
            preset = preset,
            service = track.service,
            titleId = track.titleId,
            wanted = listOf(code),
            remote = track.remote,
        )
        return unshackle.download(body)
    }

    suspend fun checkAll(force: Boolean = false): AppResult<TrackingSweepResult> {
        if (!settings.isConfigured()) return AppResult.Failure(AppError.NotConfigured())
        val tracks = dao.activeTracks()
        val globalIntervalMinutes = settings.settings.value.trackingIntervalMinutes
        val now = System.currentTimeMillis()
        val due = if (force) {
            tracks
        } else {
            tracks.filter { track ->
                val interval = track.intervalMinutes ?: globalIntervalMinutes
                track.lastCheckedAt == null ||
                    now - track.lastCheckedAt >= interval * 60_000L
            }
        }
        return AppResult.Success(TrackingSweepResult(due.map { checkOne(it) }))
    }

    private suspend fun checkOne(track: TrackEntity): TrackCheckResult {
        val preset = parsePreset(track)
        if (preset == null) {
            dao.updateCheckState(track.id, System.currentTimeMillis(), "invalid_preset")
            return TrackCheckResult(track.id, track.label, emptyList(), AppError.InvalidResponse("Invalid tracking preset"))
        }
        val body = buildListRequestFromPreset(preset, track.service, track.titleId, track.remote)
        return when (val listed = unshackle.listTitlesRaw(body)) {
            is AppResult.Failure -> {
                dao.updateCheckState(track.id, System.currentTimeMillis(), listed.error.storageLabel())
                TrackCheckResult(track.id, track.label, emptyList(), listed.error)
            }
            is AppResult.Success -> {
                val now = System.currentTimeMillis()
                val codeTitles = linkedMapOf<String, String?>()
                listed.value.forEach { title ->
                    wantedCode(title)?.let { code ->
                        if (code !in codeTitles) codeTitles[code] = title.name.takeIf { it.isNotBlank() }
                    }
                }
                val codes = codeTitles.keys.toSet()
                val existing = dao.getItems(track.id)
                val diff = diffEpisodeCodes(
                    current = codes,
                    existing = existing.associate { it.code to (it.goneAt != null) },
                )
                val newItems = diff.added.map { code ->
                    TrackItemEntity(
                        trackId = track.id,
                        code = code,
                        title = codeTitles[code],
                        firstSeen = now,
                        seenAt = null,
                        goneAt = null,
                    )
                }
                if (newItems.isNotEmpty()) dao.insertItems(newItems)
                diff.returning.forEach { code -> dao.clearGone(track.id, code) }
                diff.gone.forEach { code -> dao.markGone(track.id, code, now) }
                dao.updateCheckState(track.id, now, null)
                TrackCheckResult(track.id, track.label, newItems.map { it.code }, null)
            }
        }
    }

    private fun parsePreset(track: TrackEntity): JsonObject? = runCatching {
        AppJson.parseToJsonElement(track.presetJson).jsonObject
    }.getOrNull()

    private fun AppError.storageLabel(): String = serverMessage ?: when (this) {
        is AppError.NotConfigured -> "not_configured"
        is AppError.Unauthorized -> "unauthorized"
        is AppError.Forbidden -> "forbidden"
        is AppError.NotFound -> "not_found"
        is AppError.Conflict -> "conflict"
        is AppError.Validation -> "validation"
        is AppError.Server -> "server_error"
        is AppError.Network -> "network"
        is AppError.Timeout -> "timeout"
        is AppError.Tls -> "tls"
        is AppError.InvalidUrl -> "invalid_url"
        is AppError.InvalidResponse -> "invalid_response"
        is AppError.UpdateFailed -> "unknown"
        is AppError.Unknown -> "unknown"
    }
}
