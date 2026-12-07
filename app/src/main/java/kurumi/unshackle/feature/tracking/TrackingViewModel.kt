package kurumi.unshackle.feature.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.database.TrackEntity
import kurumi.unshackle.core.database.TrackItemEntity
import kurumi.unshackle.core.database.TrackWithCounts
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.TrackState
import kurumi.unshackle.data.repository.TrackingRepository
import kurumi.unshackle.data.tracking.TrackingScheduler
import kurumi.unshackle.domain.model.DownloadJobRef
import kotlinx.serialization.json.JsonObject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrackingUiState(
    val tracks: List<TrackWithCounts> = emptyList(),
    val items: List<TrackItemEntity> = emptyList(),
    val expandedId: String? = null,
    val busy: Set<String> = emptySet(),
    val actionError: AppError? = null,
    val checking: Boolean = false,
    val startedJob: DownloadJobRef? = null,
    val configured: Boolean = false,
) {
    val unseenTotal: Int get() = tracks.sumOf { it.unseen }
}

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val trackingRepository: TrackingRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: TrackingScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(TrackingUiState())
    val state: StateFlow<TrackingUiState> = _state.asStateFlow()

    private var itemsJob: Job? = null
    private var checkResetJob: Job? = null

    init {
        viewModelScope.launch {
            trackingRepository.observeTracks().collect { tracks ->
                _state.update { current ->
                    val expanded = current.expandedId?.takeIf { id ->
                        tracks.any { it.track.id == id }
                    }
                    current.copy(
                        tracks = tracks,
                        expandedId = expanded,
                        items = if (expanded == null) emptyList() else current.items,
                    )
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _state.update { it.copy(configured = settings.isConfigured) }
            }
        }
    }

    fun toggleExpanded(id: String) {
        if (_state.value.expandedId == id) {
            itemsJob?.cancel()
            _state.update { it.copy(expandedId = null, items = emptyList()) }
            return
        }
        itemsJob?.cancel()
        _state.update { it.copy(expandedId = id, items = emptyList()) }
        itemsJob = viewModelScope.launch {
            trackingRepository.observeItems(id).collect { items ->
                _state.update { it.copy(items = items) }
            }
        }
    }

    fun checkNow() {
        if (!settingsRepository.isConfigured()) {
            _state.update { it.copy(actionError = AppError.NotConfigured()) }
            return
        }
        scheduler.checkNow()
        _state.update { it.copy(checking = true, actionError = null) }
        checkResetJob?.cancel()
        checkResetJob = viewModelScope.launch {
            delay(5_000)
            _state.update { it.copy(checking = false) }
        }
    }

    fun retry() {
        _state.update { it.copy(actionError = null) }
        checkNow()
    }

    fun markAllSeen() {
        runAction("all") { trackingRepository.markAllSeenGlobally() }
    }

    fun markTrackSeen(track: TrackEntity) {
        runAction(track.id) { trackingRepository.markAllSeen(track.id) }
    }

    fun markItemSeen(trackId: String, code: String) {
        runAction("$trackId:$code") { trackingRepository.markSeen(trackId, listOf(code)) }
    }

    fun togglePause(track: TrackEntity) {
        val next = if (track.state == "active") TrackState.Paused else TrackState.Active
        runAction(track.id) { trackingRepository.setState(track, next) }
    }

    fun deleteTrack(track: TrackEntity) {
        runAction(track.id) {
            trackingRepository.delete(track.id)
            if (_state.value.expandedId == track.id) {
                itemsJob?.cancel()
                _state.update { it.copy(expandedId = null, items = emptyList()) }
            }
        }
    }

    fun saveSettings(
        track: TrackEntity,
        label: String,
        intervalMinutes: Int?,
        preset: JsonObject? = null,
    ) {
        runAction(track.id) {
            trackingRepository.updateSettings(track, label, intervalMinutes)
            preset?.let { trackingRepository.updatePreset(track, it) }
        }
    }

    fun presetOf(track: TrackEntity): JsonObject? = trackingRepository.presetOf(track)

    fun downloadItem(track: TrackEntity, code: String) {
        val key = "${track.id}:$code"
        if (key in _state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = it.busy + key, actionError = null) }
            when (val result = trackingRepository.downloadItem(track, code)) {
                is AppResult.Failure -> _state.update { it.copy(actionError = result.error) }
                is AppResult.Success -> _state.update { it.copy(startedJob = result.value) }
            }
            _state.update { it.copy(busy = it.busy - key) }
        }
    }

    fun consumeStartedJob() {
        _state.update { it.copy(startedJob = null) }
    }

    fun dismissActionError() {
        _state.update { it.copy(actionError = null) }
    }

    private fun runAction(key: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(busy = it.busy + key, actionError = null) }
            try {
                block()
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                _state.update { it.copy(actionError = AppError.Unknown(throwable.message, throwable)) }
            } finally {
                _state.update { it.copy(busy = it.busy - key) }
            }
        }
    }
}
