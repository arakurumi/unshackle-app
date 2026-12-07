package kurumi.unshackle.feature.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.repository.UnshackleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfilesUiState(
    val loading: Boolean = true,
    val profiles: Map<String, List<String>> = emptyMap(),
    val error: AppError? = null,
    val refreshing: Boolean = false,
)

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val repository: UnshackleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfilesUiState())
    val state: StateFlow<ProfilesUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        _state.update { it.copy(refreshing = true) }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            if (!settingsRepository.isConfigured()) {
                _state.update {
                    it.copy(loading = false, refreshing = false, error = AppError.NotConfigured())
                }
                return@launch
            }
            _state.update { it.copy(loading = it.profiles.isEmpty() && !it.refreshing) }
            when (val result = repository.profiles()) {
                is AppResult.Failure -> _state.update {
                    it.copy(loading = false, refreshing = false, error = result.error)
                }
                is AppResult.Success -> _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        profiles = result.value.toSortedMap(),
                    )
                }
            }
        }
    }
}
