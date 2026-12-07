package kurumi.unshackle.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import kurumi.unshackle.R
import kurumi.unshackle.domain.model.JobKind

@Composable
fun trackingErrorLabel(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return when (raw) {
        "not_configured" -> stringResource(R.string.error_not_configured)
        "unauthorized" -> stringResource(R.string.error_unauthorized)
        "forbidden" -> stringResource(R.string.error_forbidden)
        "not_found" -> stringResource(R.string.error_not_found)
        "conflict" -> stringResource(R.string.error_conflict)
        "validation" -> stringResource(R.string.error_validation)
        "server_error" -> stringResource(R.string.tracking_error_server)
        "network" -> stringResource(R.string.error_network)
        "timeout" -> stringResource(R.string.error_timeout)
        "tls" -> stringResource(R.string.error_tls)
        "invalid_url" -> stringResource(R.string.error_invalid_url)
        "invalid_response" -> stringResource(R.string.error_invalid_response)
        "unknown" -> stringResource(R.string.error_unknown)
        else -> raw
    }
}

@Composable
fun statusLabel(status: String?): String = when (status?.lowercase()) {
    "queued" -> stringResource(R.string.status_queued)
    "pending" -> stringResource(R.string.status_pending)
    "running" -> stringResource(R.string.status_running)
    "downloading" -> stringResource(R.string.status_downloading)
    "processing" -> stringResource(R.string.status_processing)
    "muxing" -> stringResource(R.string.status_muxing)
    "completed", "done", "success" -> stringResource(R.string.status_completed)
    "failed", "error" -> stringResource(R.string.status_failed)
    "cancelled", "canceled" -> stringResource(R.string.status_cancelled)
    else -> status?.takeIf { it.isNotBlank() } ?: stringResource(R.string.status_unknown)
}

@Composable
fun jobKindLabel(kind: JobKind): String = when (kind) {
    JobKind.DOWNLOAD -> stringResource(R.string.kind_download)
    JobKind.SAMPLE -> stringResource(R.string.kind_sample)
    JobKind.KEYS -> stringResource(R.string.kind_keys)
}
