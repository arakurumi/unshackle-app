package kurumi.unshackle.feature.discover

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.getOrNull
import kurumi.unshackle.data.repository.DiscoveryRepository
import kurumi.unshackle.domain.model.DiscoverTitle
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscoverSearchUiState(
    val query: String = "",
    val searching: Boolean = false,
    val results: List<DiscoverTitle>? = null,
    val error: AppError? = null,
)

@HiltViewModel
class DiscoverSearchViewModel @Inject constructor(
    private val repository: DiscoveryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(
        DiscoverSearchUiState(query = savedStateHandle.get<String>("query").orEmpty()),
    )
    val state: StateFlow<DiscoverSearchUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        val initial = _state.value.query
        if (initial.isNotBlank()) runSearch(initial)
    }

    fun setQuery(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun search() = runSearch(_state.value.query)

    fun retry() = runSearch(_state.value.query)

    private fun runSearch(raw: String) {
        val query = raw.trim()
        if (query.isEmpty() || job?.isActive == true) return
        job = viewModelScope.launch {
            _state.update { it.copy(searching = true, error = null) }
            val result = repository.search(query)
            _state.update {
                it.copy(
                    searching = false,
                    results = result.getOrNull() ?: it.results,
                    error = (result as? AppResult.Failure)?.error,
                )
            }
        }
    }
}
