package kurumi.unshackle.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.getOrNull
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.DiscoveryRepository
import kurumi.unshackle.data.repository.TrackingRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.domain.model.DiscoverTitle
import kurumi.unshackle.domain.model.Health
import kurumi.unshackle.domain.model.StreamingChart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val configured: Boolean = false,
    val configuredUrl: String = "",
    val health: Health? = null,
    val healthLoading: Boolean = true,
    val healthError: AppError? = null,
    val unseenTracks: Int = 0,
    val discoveryLoading: Boolean = true,
    val discoveryError: AppError? = null,
    val hero: List<DiscoverTitle> = emptyList(),
    val trendingMovies: List<DiscoverTitle> = emptyList(),
    val popularMovies: List<DiscoverTitle> = emptyList(),
    val trendingSeries: List<DiscoverTitle> = emptyList(),
    val popularSeries: List<DiscoverTitle> = emptyList(),
    val charts: List<StreamingChart> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: UnshackleRepository,
    private val discoveryRepository: DiscoveryRepository,
    private val trackingRepository: TrackingRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var discoveryJob: Job? = null
    private var healthJob: Job? = null
    private var lastDiscoveryAt = 0L
    private var lastHealthAt = 0L

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                val configured = settings.apiUrl.isNotBlank()
                _state.update {
                    it.copy(configured = configured, configuredUrl = settings.apiUrl)
                }
                if (configured && healthJob?.isActive != true && stale(lastHealthAt, HEALTH_TTL)) {
                    loadHealth()
                }
                if (!configured) {
                    _state.update { it.copy(health = null, healthError = null, healthLoading = false) }
                }
            }
        }
        viewModelScope.launch {
            trackingRepository.observeUnseenTotal().collect { total ->
                _state.update { it.copy(unseenTracks = total) }
            }
        }
        loadDiscovery()
    }

    fun onScreenVisible() {
        if (stale(lastDiscoveryAt, DISCOVERY_REFRESH_MS)) loadDiscovery()
        if (settingsRepository.isConfigured() && stale(lastHealthAt, HEALTH_TTL)) loadHealth()
    }

    fun refresh() {
        loadHealth()
        loadDiscovery()
    }


    private fun loadDiscovery() {
        if (discoveryJob?.isActive == true) return
        discoveryJob = viewModelScope.launch {
            _state.update { it.copy(discoveryLoading = true, discoveryError = null) }
            coroutineScope {
                val trendingMovies = async { discoveryRepository.trendingMovies() }
                val popularMovies = async { discoveryRepository.popularMovies() }
                val trendingSeries = async { discoveryRepository.trendingSeries() }
                val popularSeries = async { discoveryRepository.popularSeries() }
                val charts = async { discoveryRepository.dailyCharts() }

                val tm = trendingMovies.await()
                val pm = popularMovies.await()
                val ts = trendingSeries.await()
                val ps = popularSeries.await()
                val chartList = charts.await().getOrNull().orEmpty()
                lastDiscoveryAt = System.currentTimeMillis()

                _state.update { current ->
                    current.copy(
                        discoveryLoading = false,
                        hero = buildHero(pm.getOrNull(), ps.getOrNull()),
                        trendingMovies = tm.getOrNull().orEmpty(),
                        popularMovies = pm.getOrNull().orEmpty(),
                        trendingSeries = ts.getOrNull().orEmpty(),
                        popularSeries = ps.getOrNull().orEmpty(),
                        charts = chartList,
                        discoveryError = if (pm is AppResult.Failure && ps is AppResult.Failure) {
                            pm.error
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    private fun loadHealth() {
        if (!settingsRepository.isConfigured()) {
            _state.update { it.copy(healthLoading = false) }
            return
        }
        if (healthJob?.isActive == true) return
        healthJob = viewModelScope.launch {
            _state.update { it.copy(healthLoading = true) }
            val result = repository.health()
            lastHealthAt = System.currentTimeMillis()
            _state.update {
                it.copy(
                    healthLoading = false,
                    health = result.getOrNull() ?: it.health,
                    healthError = (result as? AppResult.Failure)?.error,
                )
            }
        }
    }

    private fun buildHero(
        movies: List<DiscoverTitle>?,
        shows: List<DiscoverTitle>?,
    ): List<DiscoverTitle> {
        val movieList = movies.orEmpty().take(8)
        val showList = shows.orEmpty().take(8)
        val merged = buildList {
            val size = maxOf(movieList.size, showList.size)
            for (index in 0 until size) {
                showList.getOrNull(index)?.let(::add)
                movieList.getOrNull(index)?.let(::add)
            }
        }
        return merged.distinctBy { it.id }.take(8)
    }

    private fun stale(at: Long, ttl: Long) = System.currentTimeMillis() - at > ttl

    private companion object {
        const val DISCOVERY_REFRESH_MS = 5 * 60_000L
        const val HEALTH_TTL = 30_000L
    }
}
