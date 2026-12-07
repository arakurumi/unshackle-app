package kurumi.unshackle.feature.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.core.network.JobEvent
import kurumi.unshackle.core.network.JobEventStream
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.domain.model.Job
import kurumi.unshackle.domain.model.isActiveStatus
import kurumi.unshackle.domain.model.isFinishedStatus
import kurumi.unshackle.domain.model.isQueuedStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadsUiState(
    val loading: Boolean = true,
    val jobs: List<Job> = emptyList(),
    val error: AppError? = null,
    val actionError: AppError? = null,
    val statusFilter: String? = null,
    val serviceFilter: String? = null,
    val sortBy: String = "created_time",
    val sortOrder: String = "desc",
    val busyIds: Set<String> = emptySet(),
    val sseConnected: Boolean = false,
    val expandedJobId: String? = null,
    val clearingFinished: Boolean = false,
    val seenServices: List<String> = emptyList(),
)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val repository: UnshackleRepository,
    private val settingsRepository: SettingsRepository,
    private val jobEventStream: JobEventStream,
) : ViewModel() {
    private val _state = MutableStateFlow(DownloadsUiState())
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    private var visible = false
    private var pollJob: CoroutineJob? = null
    private var loadSeq = 0
    private var lastLoadAt = 0L
    private val streamJobs = mutableMapOf<String, CoroutineJob>()
    private val failedStreams = mutableSetOf<String>()

    fun onScreenVisible() {
        visible = true
        ensurePolling()
        if (settingsRepository.isConfigured()) {
            if (_state.value.jobs.isEmpty() || System.currentTimeMillis() - lastLoadAt > 2_000) {
                viewModelScope.launch { refresh(showLoading = _state.value.jobs.isEmpty()) }
            }
        } else {
            _state.update { it.copy(loading = false, error = AppError.NotConfigured()) }
        }
    }

    fun onScreenHidden() {
        visible = false
        pollJob?.cancel()
        pollJob = null
        streamJobs.keys.toList().forEach { id -> streamJobs.remove(id)?.cancel() }
        _state.update { it.copy(sseConnected = false) }
    }

    fun refreshNow() {
        viewModelScope.launch { refresh(showLoading = _state.value.jobs.isEmpty()) }
    }

    fun setStatusFilter(status: String?) {
        _state.update {
            it.copy(statusFilter = if (it.statusFilter == status) null else status)
        }
        refreshNow()
    }

    fun setServiceFilter(service: String?) {
        _state.update {
            it.copy(serviceFilter = if (it.serviceFilter == service) null else service)
        }
        refreshNow()
    }

    fun setSortBy(sortBy: String) {
        _state.update { it.copy(sortBy = sortBy) }
        refreshNow()
    }

    fun setSortOrder(order: String) {
        _state.update { it.copy(sortOrder = order) }
        refreshNow()
    }

    fun toggleExpanded(jobId: String) {
        _state.update {
            it.copy(expandedJobId = if (it.expandedJobId == jobId) null else jobId)
        }
    }

    fun dismissActionError() {
        _state.update { it.copy(actionError = null) }
    }

    fun cancelJob(id: String) {
        act(id) {
            val fresh = repository.job(id)
            if (fresh is AppResult.Success && isFinishedStatus(fresh.value.status)) {
                AppResult.Success(Unit)
            } else {
                repository.cancelJob(id)
            }
        }
    }

    fun removeJob(id: String) = act(id) { repository.cancelJob(id) }

    fun retryJob(id: String) = act(id) { repository.retryJob(id) }

    fun moveToFront(id: String) = act(id) { repository.prioritizeJob(id) }

    fun answerJob(id: String, response: String) {
        if (response.isBlank()) return
        act(id) { repository.answerJob(id, response.trim()) }
    }

    fun clearFinished() {
        if (_state.value.clearingFinished) return
        viewModelScope.launch {
            _state.update { it.copy(clearingFinished = true, actionError = null) }
            val result = repository.clearFinishedJobs()
            _state.update { current ->
                current.copy(
                    clearingFinished = false,
                    actionError = if (result is AppResult.Failure) result.error else current.actionError,
                )
            }
            refresh(showLoading = false)
        }
    }

    private fun act(id: String, block: suspend () -> AppResult<*>) {
        viewModelScope.launch {
            _state.update { it.copy(busyIds = it.busyIds + id, actionError = null) }
            val result = block()
            if (result is AppResult.Failure && result.error !is AppError.Conflict) {
                _state.update { it.copy(actionError = result.error) }
            }
            _state.update { it.copy(busyIds = it.busyIds - id) }
            refresh(showLoading = false)
        }
    }

    private fun ensurePolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive && visible) {
                if (settingsRepository.isConfigured()) refresh(showLoading = false)
                delay(if (streamJobs.isEmpty()) 2_000 else 10_000)
            }
        }
    }

    private suspend fun refresh(showLoading: Boolean) {
        if (!settingsRepository.isConfigured()) {
            _state.update { it.copy(loading = false, error = AppError.NotConfigured()) }
            return
        }
        val seq = ++loadSeq
        val snapshot = _state.value
        if (showLoading) _state.update { it.copy(loading = true) }
        val result = repository.jobs(
            status = snapshot.statusFilter,
            service = snapshot.serviceFilter,
            sortBy = snapshot.sortBy,
            sortOrder = snapshot.sortOrder,
            full = true,
        )
        if (seq != loadSeq) return
        lastLoadAt = System.currentTimeMillis()
        when (result) {
            is AppResult.Failure -> _state.update {
                it.copy(loading = false, error = result.error)
            }
            is AppResult.Success -> {
                val services = (snapshot.seenServices + result.value.mapNotNull { it.service })
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
                _state.update {
                    it.copy(
                        loading = false,
                        error = null,
                        jobs = result.value,
                        seenServices = services,
                    )
                }
                syncStreams(result.value)
            }
        }
    }

    private fun syncStreams(jobs: List<Job>) {
        if (!visible) return
        val wanted = jobs
            .filter { isActiveStatus(it.status) }
            .map { it.jobId }
            .filter { it !in failedStreams }
            .toSet()
        val departed = streamJobs.keys - wanted
        departed.forEach { id -> streamJobs.remove(id)?.cancel() }
        wanted.filter { it !in streamJobs }.forEach { id ->
            streamJobs[id] = viewModelScope.launch { collectStream(id) }
        }
        _state.update { it.copy(sseConnected = streamJobs.isNotEmpty()) }
    }

    private suspend fun collectStream(id: String) {
        try {
            jobEventStream.stream(id).collect { event ->
                when (event) {
                    is JobEvent.Update -> applyUpdate(event.job)
                    is JobEvent.Terminal -> {
                        applyUpdate(event.job)
                    }
                    is JobEvent.Failed -> {
                        failedStreams.add(id)
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            failedStreams.add(id)
        } finally {
            streamJobs.remove(id)
            _state.update { it.copy(sseConnected = streamJobs.isNotEmpty()) }
        }
    }

    private fun applyUpdate(update: Job) {
        _state.update { current ->
            val index = current.jobs.indexOfFirst { it.jobId == update.jobId }
            if (index < 0) return@update current
            val jobs = current.jobs.toMutableList()
            jobs[index] = jobs[index].mergeWith(update)
            current.copy(jobs = jobs)
        }
    }

    private fun Job.mergeWith(update: Job): Job = copy(
        status = update.status.ifBlank { status },
        progress = update.progress ?: progress,
        phase = update.phase ?: phase,
        currentTitle = update.currentTitle ?: currentTitle,
        completedTracks = update.completedTracks ?: completedTracks,
        totalTracks = update.totalTracks ?: totalTracks,
        activeTracks = update.activeTracks.ifEmpty { activeTracks },
        trackProgress = update.trackProgress ?: trackProgress,
        segmentsDone = update.segmentsDone ?: segmentsDone,
        segmentsTotal = update.segmentsTotal ?: segmentsTotal,
        speed = update.speed ?: speed,
        eta = update.eta ?: eta,
        message = update.message ?: message,
        error = update.error ?: error,
        skippedSubtitles = update.skippedSubtitles ?: skippedSubtitles,
        inputPrompt = update.inputPrompt ?: inputPrompt,
        notice = update.notice ?: notice,
        qr = update.qr ?: qr,
        startedTime = update.startedTime ?: startedTime,
        completedTime = update.completedTime ?: completedTime,
        outputFiles = update.outputFiles.ifEmpty { outputFiles },
        errorMessage = update.errorMessage ?: errorMessage,
        errorCode = update.errorCode ?: errorCode,
        errorDetails = update.errorDetails ?: errorDetails,
        errorTraceback = update.errorTraceback ?: errorTraceback,
        workerStderr = update.workerStderr ?: workerStderr,
    )

    val activeCount: Int get() = _state.value.jobs.count { isActiveStatus(it.status) }
    val queuedCount: Int get() = _state.value.jobs.count { isQueuedStatus(it.status) }
}
