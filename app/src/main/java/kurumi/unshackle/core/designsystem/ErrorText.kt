package kurumi.unshackle.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyOff
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kurumi.unshackle.R
import kurumi.unshackle.core.common.AppError

@Composable
fun AppError.displayMessage(): String {
    val base = when (this) {
        is AppError.NotConfigured -> stringResource(R.string.error_not_configured)
        is AppError.Unauthorized -> stringResource(R.string.error_unauthorized)
        is AppError.Forbidden -> stringResource(R.string.error_forbidden)
        is AppError.NotFound -> stringResource(R.string.error_not_found)
        is AppError.Conflict -> stringResource(R.string.error_conflict)
        is AppError.Validation -> stringResource(R.string.error_validation)
        is AppError.Server -> stringResource(R.string.error_server, status)
        is AppError.Network -> stringResource(R.string.error_network)
        is AppError.Timeout -> stringResource(R.string.error_timeout)
        is AppError.Tls -> stringResource(R.string.error_tls)
        is AppError.InvalidUrl -> stringResource(R.string.error_invalid_url)
        is AppError.InvalidResponse -> stringResource(R.string.error_invalid_response)
        is AppError.UpdateFailed -> stringResource(R.string.error_update_failed)
        is AppError.Unknown -> stringResource(R.string.error_unknown)
    }
    val detail = serverMessage?.trim()
    val showDetail = !detail.isNullOrBlank() && when (this) {
        is AppError.Validation, is AppError.Server, is AppError.Conflict,
        is AppError.Unknown, is AppError.InvalidResponse -> true
        else -> false
    }
    return if (showDetail) "$base\n$detail" else base
}

@Composable
fun ErrorState(
    error: AppError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val icon = when (error) {
        is AppError.Network, is AppError.Timeout, is AppError.Tls -> Icons.Rounded.CloudOff
        is AppError.Unauthorized, is AppError.Forbidden -> Icons.Rounded.KeyOff
        is AppError.InvalidUrl, is AppError.NotConfigured -> Icons.Rounded.LinkOff
        else -> Icons.Rounded.WarningAmber
    }
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 26.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = scheme.error,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Text(
            error.displayMessage(),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            GlassButton(
                text = stringResource(R.string.action_retry),
                onClick = onRetry,
                icon = Icons.Rounded.Refresh,
                variant = ButtonVariant.SECONDARY,
            )
        }
    }
}

@Composable
fun ErrorCentered(
    error: AppError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ErrorState(error = error, onRetry = onRetry)
    }
}
