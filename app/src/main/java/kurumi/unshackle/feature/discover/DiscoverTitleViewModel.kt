package kurumi.unshackle.feature.discover

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.getOrNull
import kurumi.unshackle.data.repository.DiscoveryRepository
import kurumi.unshackle.domain.model.DiscoverTitleDetail
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscoverTitleUiState(
    val loading: Boolean = true,
    val offersLoading: Boolean = false,
    val region: String = DEFAULT_REGION,
    val detail: DiscoverTitleDetail? = null,
    val error: AppError? = null,
)

@HiltViewModel
class DiscoverTitleViewModel @Inject constructor(
    private val repository: DiscoveryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val titleId: String = savedStateHandle.get<String>("id").orEmpty()

    private val _state = MutableStateFlow(DiscoverTitleUiState())
    val state: StateFlow<DiscoverTitleUiState> = _state.asStateFlow()

    init {
        _state.update { it.copy(region = repository.country()) }
        load()
    }

    fun retry() = load()

    fun setRegion(region: String) {
        val next = region.uppercase(Locale.ROOT)
        val current = _state.value
        if (next == current.region) return
        if (titleId.isBlank()) return
        _state.update { it.copy(region = next) }
        if (current.detail == null) {
            load()
            return
        }
        reloadOffers(next)
    }

    private fun reloadOffers(region: String) {
        viewModelScope.launch {
            _state.update { it.copy(offersLoading = true, error = null) }
            val result = repository.detail(titleId, region)
            _state.update { state ->
                if (state.region != region) return@update state
                state.copy(
                    offersLoading = false,
                    detail = result.getOrNull() ?: state.detail,
                    error = (result as? AppResult.Failure)?.error,
                )
            }
        }
    }

    private fun load() {
        if (titleId.isBlank()) {
            _state.update { it.copy(loading = false, error = AppError.NotFound()) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = repository.detail(titleId, _state.value.region)
            _state.update {
                it.copy(
                    loading = false,
                    detail = result.getOrNull() ?: it.detail,
                    error = (result as? AppResult.Failure)?.error,
                )
            }
        }
    }

}

internal const val DEFAULT_REGION = "US"

internal val DiscoverRegions: List<Pair<String, String>> = listOf(
    "AR" to "Argentina",
    "AU" to "Australia",
    "AT" to "Austria",
    "BE" to "Belgium",
    "BR" to "Brazil",
    "CA" to "Canada",
    "CL" to "Chile",
    "CN" to "China",
    "CO" to "Colombia",
    "CZ" to "Czechia",
    "DK" to "Denmark",
    "EG" to "Egypt",
    "FI" to "Finland",
    "FR" to "France",
    "DE" to "Germany",
    "GR" to "Greece",
    "HK" to "Hong Kong",
    "HU" to "Hungary",
    "IN" to "India",
    "ID" to "Indonesia",
    "IE" to "Ireland",
    "IL" to "Israel",
    "IT" to "Italy",
    "JP" to "Japan",
    "LU" to "Luxembourg",
    "MY" to "Malaysia",
    "MX" to "Mexico",
    "NL" to "Netherlands",
    "NZ" to "New Zealand",
    "NO" to "Norway",
    "PE" to "Peru",
    "PH" to "Philippines",
    "PL" to "Poland",
    "PT" to "Portugal",
    "RO" to "Romania",
    "RU" to "Russia",
    "SA" to "Saudi Arabia",
    "SG" to "Singapore",
    "ZA" to "South Africa",
    "KR" to "South Korea",
    "ES" to "Spain",
    "SE" to "Sweden",
    "CH" to "Switzerland",
    "TW" to "Taiwan",
    "TH" to "Thailand",
    "TR" to "Turkey",
    "UA" to "Ukraine",
    "AE" to "United Arab Emirates",
    "GB" to "United Kingdom",
    "US" to "United States",
    "VN" to "Vietnam",
)
