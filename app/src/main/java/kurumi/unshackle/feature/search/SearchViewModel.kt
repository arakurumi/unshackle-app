package kurumi.unshackle.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.domain.model.SearchEntry
import kurumi.unshackle.domain.model.SearchResult
import kurumi.unshackle.domain.model.Service
import kurumi.unshackle.domain.model.TransportOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val loading: Boolean = true,
    val services: List<Service> = emptyList(),
    val servicesError: AppError? = null,
    val service: String = "",
    val query: String = "",
    val profiles: Map<String, List<String>> = emptyMap(),
    val profile: String = "",
    val proxy: String = "",
    val noProxy: Boolean = false,
    val searching: Boolean = false,
    val results: List<SearchResult>? = null,
    val searchError: AppError? = null,
    val history: List<SearchEntry> = emptyList(),
) {
    val selectedService: Service? get() = services.firstOrNull { it.tag == service }
    val canSearch: Boolean get() = selectedService?.hasSearch != false
    val profileOptions: List<String> get() = profiles[service] ?: emptyList()
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: UnshackleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var pendingService: String? = null
    private var routeApplied = false

    init {
        viewModelScope.launch {
            settingsRepository.searchHistory.collect { history ->
                _state.update { it.copy(history = history) }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.remoteServer }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    _state.update { it.copy(profiles = emptyMap()) }
                    loadServices()
                }
        }
        viewModelScope.launch {
            settingsRepository.ensureLoaded()
            loadServices()
        }
    }

        fun applyRoute(service: String?, query: String?) {
        if (routeApplied) return
        routeApplied = true
        if (!query.isNullOrBlank()) _state.update { it.copy(query = query) }
        pendingService = service
        applyPendingService()
    }

    fun loadServices() {
        viewModelScope.launch {
            settingsRepository.ensureLoaded()
            _state.update { it.copy(loading = true, servicesError = null) }
            val result = repository.services()
            when (result) {
                is AppResult.Failure -> _state.update {
                    it.copy(loading = false, servicesError = result.error)
                }
                is AppResult.Success -> {
                    val services = result.value.sortedBy { it.tag }
                    _state.update { current ->
                        val selected = current.service.takeIf { tag -> services.any { it.tag == tag } }
                            ?: services.firstOrNull { it.tag == "ATV" }?.tag
                            ?: services.firstOrNull()?.tag
                            .orEmpty()
                        current.copy(loading = false, services = services, service = selected)
                    }
                    applyPendingService()
                    loadProfiles()
                    applyDefaultProfile()
                }
            }
        }
    }

    fun selectService(tag: String) {
        _state.update { it.copy(service = tag, profiles = emptyMap(), profile = "", results = null, searchError = null) }
        loadProfiles()
        applyDefaultProfile()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun selectProfile(profile: String) {
        _state.update { it.copy(profile = profile) }
    }

    fun setProxy(proxy: String) {
        _state.update { it.copy(proxy = proxy) }
    }

    fun setNoProxy(enabled: Boolean) {
        _state.update { it.copy(noProxy = enabled) }
    }

    fun search() {
        val current = _state.value
        if (current.query.isBlank() || current.service.isBlank()) return
        if (!current.canSearch || current.loading) return
        viewModelScope.launch {
            _state.update { it.copy(searching = true, searchError = null) }
            val result = repository.search(
                service = current.service,
                query = current.query.trim(),
                transport = TransportOptions(
                    profile = current.profile.takeIf { it.isNotBlank() },
                    proxy = current.proxy.trim().takeIf { it.isNotBlank() },
                    noProxy = current.noProxy,
                ),
            )
            when (result) {
                is AppResult.Failure -> _state.update {
                    it.copy(searching = false, searchError = result.error)
                }
                is AppResult.Success -> {
                    _state.update {
                        it.copy(searching = false, results = result.value.results)
                    }
                    settingsRepository.addSearchEntry(current.service, current.query)
                }
            }
        }
    }

    fun applyHistory(entry: SearchEntry) {
        _state.update { current ->
            current.copy(
                query = entry.query,
                service = entry.service.takeIf { tag -> current.services.any { it.tag == tag } }
                    ?: current.service,
                profiles = emptyMap(),
                profile = "",
                results = null,
                searchError = null,
            )
        }
        loadProfiles()
        applyDefaultProfile()
        search()
    }

    fun clearHistory() {
        viewModelScope.launch { settingsRepository.clearSearchHistory() }
    }

    private fun loadProfiles() {
        viewModelScope.launch {
            val result = repository.profiles()
            if (result is AppResult.Success) {
                _state.update { it.copy(profiles = result.value) }
                applyDefaultProfile()
            }
        }
    }

    private fun applyDefaultProfile() {
        _state.update { current ->
            val options = current.profileOptions
            val selected = when {
                options.isEmpty() -> ""
                current.profile in options -> current.profile
                "default" in options -> "default"
                else -> options.first()
            }
            current.copy(profile = selected)
        }
    }

    private fun applyPendingService() {
        val pending = pendingService ?: return
        val services = _state.value.services
        if (services.any { it.tag == pending }) {
            _state.update { it.copy(service = pending) }
            pendingService = null
            applyDefaultProfile()
        }
    }
}
