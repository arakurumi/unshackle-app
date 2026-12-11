package kurumi.unshackle.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.BuildConfig
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.navigationBarContentPadding
import kurumi.unshackle.core.common.formatBytes
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.ConfirmDialog
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.GlassBottomSheet
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassSecretField
import kurumi.unshackle.core.designsystem.GlassSelectField
import kurumi.unshackle.core.designsystem.GlassSwitchRow
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.InsetHairline
import kurumi.unshackle.core.designsystem.LabelValueRow
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.PickerOption
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.SegmentedControl
import kurumi.unshackle.core.designsystem.SettingsGroup
import kurumi.unshackle.core.designsystem.SettingsRow
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.displayMessage
import kurumi.unshackle.domain.model.EnvCheck
import kurumi.unshackle.domain.model.ThemeMode
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingClear by remember { mutableStateOf<String?>(null) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) { viewModel.onScreenVisible() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = navigationBarContentPadding(),
    ) {
        item(key = "header") {
            StandardPageHeader(
                title = stringResource(R.string.settings_title),
            )
        }

        item(key = "appearance") {
            SettingsGroup(
                title = stringResource(R.string.settings_appearance_title),
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            ) {
                Column(Modifier.padding(Space.m)) {
                    Text(
                        stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.bodyLarge,
                        color = LocalPalette.current.textPrimary,
                    )
                    Spacer(Modifier.height(Space.s))
                    SegmentedControl(
                        options = listOf(
                            ThemeMode.SYSTEM.name to stringResource(R.string.settings_theme_auto),
                            ThemeMode.DARK.name to stringResource(R.string.settings_theme_dark),
                            ThemeMode.LIGHT.name to stringResource(R.string.settings_theme_light),
                        ),
                        selected = state.settings.themeMode.name,
                        onSelect = { viewModel.setTheme(ThemeMode.from(it)) },
                    )
                }
            }
        }

        item(key = "connection") {
            SettingsGroup(
                title = stringResource(R.string.settings_connection_title),
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            ) {
                Column(Modifier.padding(Space.m)) {
                    val configured = state.settings.apiUrl.isNotBlank() || state.settings.hasApiKey
                    GlassTextField(
                        value = state.url,
                        onValueChange = viewModel::setUrl,
                        label = stringResource(R.string.settings_api_url),
                        placeholder = BuildConfig.DEFAULT_API_URL,
                        editable = !configured,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                        ),
                        supportingText = if (configured) {
                            stringResource(R.string.settings_locked_hint)
                        } else {
                            stringResource(R.string.settings_api_url_hint)
                        },
                    )
                    Spacer(Modifier.height(Space.s))
                    GlassSecretField(
                        value = state.apiKey,
                        onValueChange = viewModel::setApiKey,
                        label = stringResource(R.string.settings_api_key),
                        placeholder = if (state.settings.hasApiKey) {
                            stringResource(R.string.settings_api_key_stored)
                        } else {
                            stringResource(R.string.settings_api_key_placeholder)
                        },
                        revealed = !configured && state.keyVisible,
                        editable = !configured,
                        trailing = if (configured) {
                            null
                        } else {
                            {
                                Icon(
                                    if (state.keyVisible) Icons.Rounded.VisibilityOff
                                    else Icons.Rounded.Visibility,
                                    contentDescription = stringResource(
                                        if (state.keyVisible) R.string.settings_key_hide
                                        else R.string.settings_key_show,
                                    ),
                                    tint = LocalPalette.current.textTertiary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable(
                                            role = Role.Button,
                                            onClick = viewModel::toggleKeyVisible,
                                        ),
                                )
                            }
                        },
                        supportingText = if (configured) {
                            stringResource(R.string.settings_locked_hint)
                        } else {
                            stringResource(R.string.settings_api_key_hint)
                        },
                    )
                    Spacer(Modifier.height(Space.s))
                    val remoteServices = state.config?.remoteServices.orEmpty()
                    if (remoteServices.isNotEmpty() || state.remote.isNotBlank()) {
                        GlassSelectField(
                            label = stringResource(R.string.settings_remote),
                            value = state.remote.takeIf { it.isNotBlank() },
                            options = listOf(
                                PickerOption("", stringResource(R.string.settings_remote_this)),
                            ) + remoteServices.map { PickerOption(it, "$it (remote)") },
                            onSelect = viewModel::setRemote,
                            placeholder = stringResource(R.string.settings_remote_this),
                            supportingText = stringResource(R.string.settings_remote_hint),
                        )
                    }
                }

                Column(
                    Modifier.padding(
                        start = Space.m,
                        end = Space.m,
                        top = Space.s,
                        bottom = Space.m,
                    ),
                ) {
                    val configured = state.settings.apiUrl.isNotBlank() ||
                        state.settings.hasApiKey
                    if (configured) {
                        GlassButton(
                            text = stringResource(R.string.action_delete),
                            onClick = viewModel::deleteConnection,
                            variant = ButtonVariant.DANGER,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        GlassButton(
                            text = if (state.testing) stringResource(R.string.settings_testing)
                            else stringResource(R.string.action_save),
                            onClick = viewModel::testAndSave,
                            loading = state.testing,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    val health = state.testHealth ?: state.liveHealth
                    if (health != null) {
                        Spacer(Modifier.height(Space.s))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(LocalPalette.current.success),
                            )
                            Spacer(Modifier.width(Space.xs))
                            Text(
                                stringResource(R.string.settings_connected, health.status, health.version),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalPalette.current.textSecondary,
                            )
                        }
                        health.updateCheck?.let { check ->
                            if (check.updateAvailable) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.home_update_available, check.latestVersion.orEmpty()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalPalette.current.warning,
                                )
                            }
                        }
                    }
                    if (state.saved) {
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            stringResource(R.string.settings_saved),
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalPalette.current.success,
                        )
                    }
                    val testError = state.testError
                    if (testError != null) {
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            testError.displayMessage(),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalPalette.current.danger,
                        )
                    }
                }
                InsetHairline()
                Text(
                    stringResource(R.string.settings_connection_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalPalette.current.textTertiary,
                    modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                )
            }
        }

        item(key = "tracking") {
            SettingsGroup(
                title = stringResource(R.string.settings_tracking_title),
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            ) {
                SelectRow(
                    label = stringResource(R.string.settings_tracking_interval),
                    selected = state.settings.trackingIntervalMinutes.toString(),
                    options = listOf(15, 30, 60, 180, 360, 720, 1440).map { minutes ->
                        PickerOption(
                            minutes.toString(),
                            if (minutes < 60) {
                                pluralStringResource(R.plurals.tracking_minutes, minutes, minutes)
                            } else {
                                pluralStringResource(R.plurals.tracking_hours, minutes / 60, minutes / 60)
                            },
                        )
                    },
                    onSelect = { value ->
                        value.toIntOrNull()?.let(viewModel::setTrackingInterval)
                    },
                )
                InsetHairline()
                Column(Modifier.padding(horizontal = Space.m)) {
                    GlassSwitchRow(
                        title = stringResource(R.string.settings_tracking_notifications),
                        description = stringResource(R.string.settings_tracking_notifications_desc),
                        checked = state.settings.trackingNotifications,
                        onCheckedChange = { enabled ->
                            val tracked = enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (tracked) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.setTrackingNotifications(enabled)
                        },
                    )
                }
            }
        }

        item(key = "maintenance") {
            SettingsGroup(
                title = stringResource(R.string.settings_maintenance_title),
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            ) {
                MaintenanceRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = stringResource(R.string.settings_clear_cache),
                    running = state.clearCache.running,
                    onClick = { pendingClear = "cache" },
                )
                InsetHairline()
                MaintenanceRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = stringResource(R.string.settings_clear_temp),
                    running = state.clearTemp.running,
                    onClick = { pendingClear = "temp" },
                )
                InsetHairline()
                MaintenanceRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_refresh_services),
                    running = state.refreshServices.running,
                    onClick = viewModel::refreshServices,
                )
                ClearOpMessage(state.clearCache, stringResource(R.string.settings_clear_cache))
                ClearOpMessage(state.clearTemp, stringResource(R.string.settings_clear_temp))
                RefreshOpMessage(state.refreshServices)

                InsetHairline()
                Column(Modifier.padding(Space.m)) {
                    SectionOverline(stringResource(R.string.settings_env_title))
                    Spacer(Modifier.height(Space.xs))
                    when {
                        state.loadingEnv && state.envChecks.isEmpty() -> Column {
                            repeat(Skeleton.sample) { index ->
                                if (index > 0) Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ShimmerBox(Modifier.size(14.dp), CircleShape)
                                    Spacer(Modifier.width(Space.xs))
                                    SkeletonText(
                                        MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        widths = listOf(if ((index % 2) == 0) 0.34f else 0.46f),
                                    )
                                    Spacer(Modifier.width(Space.s))
                                    SkeletonText(
                                        MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.width(52.dp),
                                    )
                                }
                            }
                        }
                        state.envError != null -> Text(
                            state.envError?.displayMessage().orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalPalette.current.danger,
                        )
                        state.envChecks.isEmpty() -> Text(
                            stringResource(R.string.settings_env_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalPalette.current.textTertiary,
                        )
                        else -> state.envChecks.forEach { check -> EnvRow(check) }
                    }
                }

                val config = state.config
                if (config != null) {
                    InsetHairline()
                    Column(Modifier.padding(Space.m)) {
                        SectionOverline(stringResource(R.string.settings_server_title))
                        Spacer(Modifier.height(Space.xs))
                        config.serve?.let { serve ->
                            LabelValueRow(
                                stringResource(R.string.settings_server_concurrent),
                                serve.maxConcurrentDownloads.toString(),
                            )
                            LabelValueRow(
                                stringResource(R.string.settings_server_retention),
                                pluralStringResource(
                                    R.plurals.settings_hours_value,
                                    serve.jobRetentionHours,
                                    serve.jobRetentionHours,
                                ),
                            )
                            LabelValueRow(
                                stringResource(R.string.settings_server_history),
                                serve.historyLimit.toString(),
                            )
                            LabelValueRow(
                                stringResource(R.string.settings_server_services_allowed),
                                serve.services?.size?.toString()
                                    ?: stringResource(R.string.settings_all_services),
                            )
                            LabelValueRow(
                                stringResource(R.string.settings_server_remote_only),
                                if (serve.remoteOnly) stringResource(R.string.settings_yes)
                                else stringResource(R.string.settings_no),
                            )
                        }
                        val dirs = config.directories
                        if (dirs != null) {
                            Spacer(Modifier.height(Space.s))
                            SectionOverline(stringResource(R.string.settings_server_directories))
                            Spacer(Modifier.height(4.dp))
                            DirectoryLine(stringResource(R.string.settings_dir_downloads), dirs.downloads)
                            DirectoryLine(stringResource(R.string.settings_dir_temp), dirs.temp)
                            DirectoryLine(stringResource(R.string.settings_dir_cache), dirs.cache)
                            Text(
                                stringResource(R.string.settings_server_dirs_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalPalette.current.textTertiary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                } else if (state.configError != null) {
                    Text(
                        state.configError?.displayMessage().orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalPalette.current.textTertiary,
                        modifier = Modifier.padding(horizontal = Space.m, vertical = Space.s),
                    )
                }
            }
        }

        item(key = "about") {
            SettingsGroup(
                title = stringResource(R.string.settings_about_title),
                modifier = Modifier.padding(horizontal = Space.gutter, vertical = Space.xs),
            ) {
                Column(Modifier.padding(Space.m)) {
                    LabelValueRow(stringResource(R.string.settings_about_version), BuildConfig.VERSION_NAME)
                    LabelValueRow(stringResource(R.string.settings_about_license), "GPL-3.0")
                }
                if (updateState.unsupported) {
                    InsetHairline()
                    UnsupportedUpdateRow()
                } else {
                    InsetHairline()
                    UpdateRow(
                        updateState = updateState,
                        onCheck = updateViewModel::check,
                        onDownload = updateViewModel::download,
                        onInstall = updateViewModel::install,
                    )
                }
            }
        }
    }

    val clearTarget = pendingClear
    clearTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(
                if (target == "cache") R.string.settings_clear_cache_title
                else R.string.settings_clear_temp_title,
            ),
            message = stringResource(R.string.settings_clear_body),
            confirmLabel = stringResource(R.string.action_confirm),
            destructive = true,
            onDismiss = { pendingClear = null },
            onConfirm = {
                if (target == "cache") viewModel.clearCache() else viewModel.clearTemp()
                pendingClear = null
            },
        )
    }
}

@Composable
private fun UpdateRow(
    updateState: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val palette = LocalPalette.current
    val phase = updateState.phase
    val action = when (phase) {
        UpdatePhase.Idle, UpdatePhase.UpToDate -> onCheck
        is UpdatePhase.Available -> onDownload
        is UpdatePhase.Ready -> onInstall
        is UpdatePhase.Failed -> onCheck
        UpdatePhase.Checking, is UpdatePhase.Downloading -> null
    }
    val label = when (phase) {
        UpdatePhase.Idle -> stringResource(R.string.settings_update_check)
        UpdatePhase.Checking -> stringResource(R.string.settings_update_check)
        UpdatePhase.UpToDate -> stringResource(R.string.settings_update_up_to_date)
        is UpdatePhase.Available -> stringResource(R.string.settings_update_available, phase.version)
        is UpdatePhase.Downloading -> if (phase.progress > 0f) {
            stringResource(R.string.settings_update_downloading, (phase.progress * 100).roundToInt())
        } else {
            stringResource(R.string.settings_update_download)
        }
        is UpdatePhase.Ready -> stringResource(R.string.settings_update_install)
        is UpdatePhase.Failed -> phase.error.displayMessage()
    }
    val manual = action != null
    SettingsRow(
        title = label,
        onClick = action ?: {},
        titleColor = if (manual) palette.textPrimary else palette.textTertiary,
        leading = {
            Icon(
                if (phase is UpdatePhase.UpToDate) Icons.Rounded.CheckCircle else Icons.Rounded.Refresh,
                contentDescription = null,
                tint = if (manual) palette.textPrimary else palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        },
        trailing = {
            when {
                phase is UpdatePhase.Downloading && phase.progress > 0f -> LinearProgressIndicator(
                    progress = { phase.progress },
                    modifier = Modifier.width(72.dp),
                    color = palette.accent,
                    trackColor = palette.hairline,
                )
                action == null -> CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.5.dp,
                    color = palette.accent,
                )
                else -> Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    )
}

@Composable
private fun UnsupportedUpdateRow() {
    SettingsRow(
        title = stringResource(R.string.settings_update_check),
        description = stringResource(R.string.settings_update_debug_unavailable),
        leading = {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = null,
                tint = LocalPalette.current.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
private fun SelectRow(
    label: String,
    selected: String,
    options: List<PickerOption>,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(value = false) }
    val palette = LocalPalette.current
    val selectedLabel = options.firstOrNull { it.value == selected }?.label ?: selected
    SettingsRow(
        title = label,
        onClick = { open = true },
        value = selectedLabel,
        chevron = true,
    )
    if (open) {
        GlassBottomSheet(onDismiss = { open = false }) {
            Text(
                label,
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(bottom = Space.s),
            )
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(role = Role.Button) {
                            onSelect(option.value)
                            open = false
                        }
                        .heightIn(Dims.row)
                        .padding(horizontal = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (option.value == selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space.xs))
        }
    }
}

@Composable
private fun MaintenanceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    running: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    SettingsRow(
        title = title,
        onClick = onClick,
        leading = {
            Icon(icon, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(18.dp))
        },
        trailing = {
            if (running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.5.dp,
                    color = palette.accent,
                )
            }
        },
    )
}

@Composable
private fun EnvRow(check: EnvCheck) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (check.installed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (check.installed) palette.success else palette.danger,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(Space.xs))
        Text(
            check.name,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            check.version ?: stringResource(
                if (check.installed) R.string.settings_env_installed else R.string.settings_env_missing,
            ),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = palette.textTertiary,
        )
        if (check.required) {
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.settings_env_required),
                style = MaterialTheme.typography.labelSmall,
                color = palette.warning,
            )
        }
    }
}

@Composable
private fun DirectoryLine(label: String, value: String) {
    if (value.isBlank()) return
    LabelValueRow(label = label, value = value, mono = true)
}

@Composable
private fun ClearOpMessage(op: MaintenanceOp, label: String) {
    if (!op.ran) return
    val palette = LocalPalette.current
    if (op.error != null) {
        Text(
            op.error.displayMessage(),
            style = MaterialTheme.typography.bodySmall,
            color = palette.danger,
            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
        )
    } else {
        Text(
            stringResource(
                R.string.settings_clear_result,
                label,
                formatBytes(op.freedBytes ?: 0L),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.success,
            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
        )
    }
}

@Composable
private fun RefreshOpMessage(op: MaintenanceOp) {
    if (!op.ran) return
    val palette = LocalPalette.current
    if (op.error != null) {
        Text(
            op.error.displayMessage(),
            style = MaterialTheme.typography.bodySmall,
            color = palette.danger,
            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
        )
        return
    }
    val response = op.refreshed ?: return
    val message = when {
        !response.refreshed -> stringResource(R.string.settings_refresh_failed)
        response.repos.isEmpty() -> stringResource(R.string.settings_refresh_no_repos)
        response.repos.all { it.changes.isEmpty() } -> stringResource(R.string.settings_refresh_up_to_date)
        else -> stringResource(R.string.settings_refresh_done)
    }
    Text(
        message,
        style = MaterialTheme.typography.bodySmall,
        color = if (response.refreshed) palette.success else palette.danger,
        modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
    )
}
