package kurumi.unshackle.feature.settings

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kurumi.unshackle.BuildConfig
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.data.update.GitHubRelease
import kurumi.unshackle.data.update.UpdateRepository
import kurumi.unshackle.data.update.Version
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed interface UpdatePhase {
    data object Idle : UpdatePhase
    data object Checking : UpdatePhase
    data object UpToDate : UpdatePhase
    data class Available(val version: String, val notes: String?) : UpdatePhase
    data class Downloading(val progress: Float) : UpdatePhase
    data class Ready(val version: String) : UpdatePhase
    data class Failed(val error: AppError) : UpdatePhase
}

data class UpdateUiState(
    val phase: UpdatePhase = UpdatePhase.Idle,
    val unsupported: Boolean = BuildConfig.DEBUG,
)

@HiltViewModel
class UpdateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: UpdateRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var job: Job? = null
    private var release: GitHubRelease? = null
    private var apk: File? = null

    fun check() {
        if (_state.value.unsupported || job?.isActive == true) return
        job = viewModelScope.launch {
            _state.update { it.copy(phase = UpdatePhase.Checking) }
            when (val result = repository.latest()) {
                is AppResult.Failure -> fail(result.error)
                is AppResult.Success -> onRelease(result.value)
            }
        }
    }

    fun download() {
        val release = release ?: return
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _state.update { it.copy(phase = UpdatePhase.Downloading(0f)) }
            val result = repository.download(release) { progress ->
                _state.update { it.copy(phase = UpdatePhase.Downloading(progress.coerceIn(0f, 1f))) }
            }
            when (result) {
                is AppResult.Failure -> fail(result.error)
                is AppResult.Success -> {
                    apk = result.value
                    _state.update { it.copy(phase = UpdatePhase.Ready(release.version)) }
                }
            }
        }
    }

    fun install() {
        val file = apk ?: return
        if (!context.packageManager.canRequestPackageInstalls()) {
            fail(AppError.UpdateFailed(serverMessage = INSTALL_PERMISSION))
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { fail(AppError.UpdateFailed(serverMessage = it.message, cause = it)) }
    }

    private fun onRelease(latest: GitHubRelease) {
        release = latest
        if (!latest.isUsable() || !Version.isNewer(latest.version, BuildConfig.VERSION_NAME)) {
            _state.update { it.copy(phase = UpdatePhase.UpToDate) }
            return
        }
        _state.update {
            it.copy(
                phase = UpdatePhase.Available(
                    version = latest.version,
                    notes = latest.body?.takeIf(String::isNotBlank),
                ),
            )
        }
    }

    private fun fail(error: AppError) {
        _state.update { it.copy(phase = UpdatePhase.Failed(error)) }
    }

    private companion object {
        const val APK_MIME = "application/vnd.android.package-archive"
        const val INSTALL_PERMISSION = "Install permission required"
    }
}
