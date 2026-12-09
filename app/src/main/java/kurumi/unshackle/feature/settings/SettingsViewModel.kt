package kurumi.unshackle.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import kurumi.unshackle.data.tracking.TrackingScheduler
import kurumi.unshackle.domain.model.AppSettings
import kurumi.unshackle.domain.model.EnvCheck
import kurumi.unshackle.domain.model.Health
import kurumi.unshackle.domain.model.RefreshServicesResponse
import kurumi.unshackle.domain.model.ServerConfig
import kurumi.unshackle.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import javax.inject.Inject

data class MaintenanceOp(
    val running: Boolean = false,
    val ran: Boolean = false,
    val freedBytes: Long? = null,
    val refreshed: RefreshServicesResponse? = null,
    val error: AppError? = null,
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val url: String = "",
    val apiKey: String = "",
    val remote: String = "",
    val keyVisible: Boolean = false,
    val draftsInitialized: Boolean = false,
    val testing: Boolean = false,
    val deleting: Boolean = false,
    val saved: Boolean = false,
    val testHealth: Health? = null,
    val liveHealth: Health? = null,
    val testError: AppError? = null,
    val config: ServerConfig? = null,
    val configError: AppError? = null,
    val loadingConfig: Boolean = false,
    val envChecks: List<EnvCheck> = emptyList(),
    val envError: AppError? = null,
    val loadingEnv: Boolean = false,
    val clearCache: MaintenanceOp = MaintenanceOp(),
    val clearTemp: MaintenanceOp = MaintenanceOp(),
    val refreshServices: MaintenanceOp = MaintenanceOp(),
)

private const val MAINTENANCE_MESSAGE_MILLIS = 4_000L

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val repository: UnshackleRepository,
    private val trackingScheduler: TrackingScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _state.update { current ->
                    if (!current.draftsInitialized) {
                        current.copy(
                            settings = settings,
                            url = settings.apiUrl,
                            remote = settings.remoteServer,
                            draftsInitialized = true,
                        )
                    } else {
                        current.copy(settings = settings)
                    }
                }
            }
        }
    }

    fun onScreenVisible() {
        if (settingsRepository.isConfigured()) {
            loadServerInfo()
            refreshHealth()
        }
    }

    private fun refreshHealth() {
        viewModelScope.launch {
            val result = repository.health()
            if (result is AppResult.Success) {
                _state.update { it.copy(liveHealth = result.value) }
            }
        }
    }

    fun setUrl(value: String) {
        _state.update { it.copy(url = value, testError = null, saved = false) }
    }

    fun setApiKey(value: String) {
        _state.update { it.copy(apiKey = value, testError = null, saved = false) }
    }

    fun setRemote(value: String) {
        if (_state.value.remote == value) return
        _state.update { it.copy(remote = value, saved = false) }
        if (!settingsRepository.isConfigured()) return
        viewModelScope.launch {
            try {
                settingsRepository.saveConnection(
                    settingsRepository.currentBaseUrl(),
                    settingsRepository.currentApiKey(),
                    value,
                )
                loadServerInfo()
                refreshHealth()
            } catch (_: IOException) {
                // Keep the previous remote; the field still holds the typed value.
            }
        }
    }

    fun toggleKeyVisible() {
        _state.update { it.copy(keyVisible = !it.keyVisible) }
    }

    fun testAndSave() {
        if (_state.value.testing) return
        viewModelScope.launch {
            val current = _state.value
            val urlError = validateUrl(current.url)
            if (urlError != null) {
                _state.update { it.copy(testError = urlError, testHealth = null) }
                return@launch
            }
            _state.update { it.copy(testing = true, testError = null, testHealth = null) }
            val persisted = persistConnection(current)
            if (persisted is AppResult.Failure) {
                _state.update { it.copy(testing = false, testError = persisted.error) }
                return@launch
            }
            val result = repository.health()
            _state.update { state ->
                state.copy(
                    testing = false,
                    apiKey = if (result is AppResult.Success) "" else state.apiKey,
                    testHealth = (result as? AppResult.Success)?.value,
                    liveHealth = (result as? AppResult.Success)?.value ?: state.liveHealth,
                    testError = (result as? AppResult.Failure)?.error,
                )
            }
            if (result is AppResult.Success) loadServerInfo()
        }
    }

    fun deleteConnection() {
        if (_state.value.deleting || _state.value.testing) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true, testError = null) }
            val cleared = runCatching {
                settingsRepository.saveConnection("", "", "")
            }.isSuccess
            _state.update {
                it.copy(
                    deleting = false,
                    url = "",
                    apiKey = "",
                    remote = "",
                    testHealth = null,
                    liveHealth = null,
                    config = null,
                    envChecks = emptyList(),
                    testError = if (cleared) null else AppError.Unknown(),
                )
            }
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setTheme(mode) }
    }

    fun setTrackingInterval(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setTrackingInterval(minutes)
            trackingScheduler.schedulePeriodic(minutes)
        }
    }

    fun setTrackingNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setTrackingNotifications(enabled) }
    }

    fun clearCache() {
        if (_state.value.clearCache.running) return
        viewModelScope.launch {
            _state.update { it.copy(clearCache = MaintenanceOp(running = true)) }
            val result = repository.clearCache()
            _state.update { state ->
                state.copy(
                    clearCache = when (result) {
                        is AppResult.Success -> MaintenanceOp(
                            ran = true,
                            freedBytes = result.value.freedBytes,
                        )
                        is AppResult.Failure -> MaintenanceOp(ran = true, error = result.error)
                    },
                )
            }
            dismissMaintenanceMessage()
        }
    }

    fun clearTemp() {
        if (_state.value.clearTemp.running) return
        viewModelScope.launch {
            _state.update { it.copy(clearTemp = MaintenanceOp(running = true)) }
            val result = repository.clearTemp()
            _state.update { state ->
                state.copy(
                    clearTemp = when (result) {
                        is AppResult.Success -> MaintenanceOp(
                            ran = true,
                            freedBytes = result.value.freedBytes,
                        )
                        is AppResult.Failure -> MaintenanceOp(ran = true, error = result.error)
                    },
                )
            }
            dismissMaintenanceMessage()
        }
    }

    fun refreshServices() {
        if (_state.value.refreshServices.running) return
        viewModelScope.launch {
            _state.update { it.copy(refreshServices = MaintenanceOp(running = true)) }
            val result = repository.refreshServices()
            _state.update { state ->
                state.copy(
                    refreshServices = when (result) {
                        is AppResult.Success -> MaintenanceOp(ran = true, refreshed = result.value)
                        is AppResult.Failure -> MaintenanceOp(ran = true, error = result.error)
                    },
                )
            }
            dismissMaintenanceMessage()
        }
    }

        private fun dismissMaintenanceMessage() {
        viewModelScope.launch {
            delay(MAINTENANCE_MESSAGE_MILLIS)
            _state.update {
                it.copy(
                    clearCache = it.clearCache.copy(ran = false),
                    clearTemp = it.clearTemp.copy(ran = false),
                    refreshServices = it.refreshServices.copy(ran = false),
                )
            }
        }
    }

    private fun loadServerInfo() {
        viewModelScope.launch {
            _state.update {
                it.copy(loadingConfig = true, loadingEnv = true, configError = null, envError = null)
            }
            coroutineScope {
                val configDeferred = async { repository.config() }
                val envDeferred = async { repository.envCheck() }
                val config = configDeferred.await()
                val env = envDeferred.await()
                _state.update { state ->
                    state.copy(
                        loadingConfig = false,
                        loadingEnv = false,
                        config = (config as? AppResult.Success)?.value?.config ?: state.config,
                        configError = (config as? AppResult.Failure)?.error,
                        envChecks = (env as? AppResult.Success)?.value?.checks ?: state.envChecks,
                        envError = (env as? AppResult.Failure)?.error,
                    )
                }
            }
        }
    }

    private suspend fun persistConnection(current: SettingsUiState): AppResult<Unit> = try {
        val key = if (current.apiKey.isBlank() && current.settings.hasApiKey) {
            settingsRepository.currentApiKey()
        } else {
            current.apiKey.trim()
        }
        settingsRepository.saveConnection(current.url, key, current.remote)
        AppResult.Success(Unit)
    } catch (cancellation: kotlinx.coroutines.CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AppError.Unknown(throwable.message, throwable))
    }

    private fun validateUrl(value: String): AppError? {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return AppError.InvalidUrl("Server URL is empty")
        val parsed = trimmed.toHttpUrlOrNull() ?: return AppError.InvalidUrl("Invalid URL")
        if (parsed.scheme != "http" && parsed.scheme != "https") {
            return AppError.InvalidUrl("Use http:// or https://")
        }
        return null
    }
}
