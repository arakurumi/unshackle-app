package kurumi.unshackle.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.domain.model.HistoryEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val loading: Boolean = true,
    val entries: List<HistoryEntry> = emptyList(),
    val error: AppError? = null,
    val actionError: AppError? = null,
    val limit: Int = PAGE_SIZE,
    val serviceFilter: String? = null,
    val seenServices: List<String> = emptyList(),
    val expanded: Set<String> = emptySet(),
    val deleting: Set<String> = emptySet(),
    val loadingMore: Boolean = false,
) {
    val maybeMore: Boolean get() = entries.size >= limit
}

const val PAGE_SIZE = 100

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: UnshackleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()
    private var loadSeq = 0
    private var lastLoadAt = 0L

    fun onScreenVisible() {
        if (settingsRepository.isConfigured() &&
            (_state.value.entries.isEmpty() || System.currentTimeMillis() - lastLoadAt > 30_000)
        ) {
            refresh(showLoading = _state.value.entries.isEmpty())
        } else if (!settingsRepository.isConfigured()) {
            _state.update { it.copy(loading = false, error = AppError.NotConfigured()) }
        }
    }

    fun refresh(showLoading: Boolean = false) {
        viewModelScope.launch {
            if (showLoading) _state.update { it.copy(loading = true) }
            load()
        }
    }

    fun setServiceFilter(service: String?) {
        val next = if (_state.value.serviceFilter == service) null else service
        _state.update {
            it.copy(serviceFilter = next, limit = PAGE_SIZE, entries = emptyList(), loading = true)
        }
        viewModelScope.launch { load() }
    }

    fun loadMore() {
        val current = _state.value
        if (!current.maybeMore || current.loadingMore) return
        _state.update { it.copy(limit = it.limit + PAGE_SIZE, loadingMore = true) }
        viewModelScope.launch { load() }
    }

    fun toggleExpanded(id: String) {
        _state.update {
            it.copy(expanded = if (id in it.expanded) it.expanded - id else it.expanded + id)
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            _state.update {
                it.copy(deleting = it.deleting + id, actionError = null)
            }
            val result = repository.deleteHistory(id)
            _state.update { current ->
                current.copy(
                    deleting = current.deleting - id,
                    entries = if (result is AppResult.Success) {
                        current.entries.filterNot { it.jobId == id }
                    } else current.entries,
                    actionError = (result as? AppResult.Failure)?.error,
                )
            }
        }
    }

    fun dismissActionError() {
        _state.update { it.copy(actionError = null) }
    }

    private suspend fun load() {
        if (!settingsRepository.isConfigured()) {
            _state.update { it.copy(loading = false, loadingMore = false, error = AppError.NotConfigured()) }
            return
        }
        val seq = ++loadSeq
        val snapshot = _state.value
        val result = repository.history(limit = snapshot.limit, service = snapshot.serviceFilter)
        if (seq != loadSeq) return
        lastLoadAt = System.currentTimeMillis()
        when (result) {
            is AppResult.Failure -> _state.update {
                it.copy(loading = false, loadingMore = false, error = result.error)
            }
            is AppResult.Success -> {
                val services = (snapshot.seenServices + result.value.history.map { it.service })
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
                _state.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        error = null,
                        entries = result.value.history,
                        seenServices = services,
                    )
                }
            }
        }
    }
}
