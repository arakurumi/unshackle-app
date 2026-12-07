package kurumi.unshackle.feature.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kurumi.unshackle.core.datastore.SettingsRepository
import kurumi.unshackle.data.tracking.TrackingScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    trackingScheduler: TrackingScheduler,
) : ViewModel() {
    val settings = settingsRepository.settings
    val ready = settingsRepository.ready

    init {
        viewModelScope.launch {
            settingsRepository.ensureLoaded()
            trackingScheduler.schedulePeriodic(
                settingsRepository.settings.value.trackingIntervalMinutes,
            )
        }
    }
}
