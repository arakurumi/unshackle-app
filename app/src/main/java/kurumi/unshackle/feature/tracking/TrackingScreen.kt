@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package kurumi.unshackle.feature.tracking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.json.JsonObject
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.navigationBarContentPadding
import kurumi.unshackle.core.common.formatEpochMillis
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.database.TrackEntity
import kurumi.unshackle.core.database.TrackItemEntity
import kurumi.unshackle.core.database.TrackWithCounts
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.ConfirmDialog
import kurumi.unshackle.core.designsystem.CoverImage
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassDialog
import kurumi.unshackle.core.designsystem.GlassChip
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.GlassSelectField
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.PickerOption
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.core.designsystem.trackingErrorLabel
import kurumi.unshackle.domain.model.DownloadSelection
import kurumi.unshackle.domain.model.Tone
import kurumi.unshackle.domain.model.buildTrackingPreset
import kurumi.unshackle.domain.model.presetExtras
import kurumi.unshackle.domain.model.toAdvancedValues
import kurumi.unshackle.domain.model.toDownloadSelection

@Composable
fun TrackingScreen(
    onOpenDetails: (service: String, titleId: String) -> Unit,
    onOpenDownloads: () -> Unit,
    viewModel: TrackingViewModel = hiltViewModel(),
    embedded: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var settingsTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var deleteTrack by remember { mutableStateOf<TrackEntity?>(null) }

    LaunchedEffect(state.startedJob?.jobId) {
        if (state.startedJob != null) {
            viewModel.consumeStartedJob()
            onOpenDownloads()
        }
    }

    val attention = remember(state.tracks) {
        state.tracks.filter { it.unseen > 0 || !it.track.lastError.isNullOrBlank() }
    }
    val rest = remember(state.tracks) {
        state.tracks.filter { it.unseen == 0 && it.track.lastError.isNullOrBlank() }
    }
    val errorCount = remember(state.tracks) { state.tracks.count { !it.track.lastError.isNullOrBlank() } }

    Column(Modifier.fillMaxSize()) {
        if (!embedded) {
            StandardPageHeader(
                title = stringResource(R.string.tracking_title),
                actions = {
                    if (state.unseenTotal > 0) {
                        GlassIconButton(
                            icon = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.tracking_mark_all_seen),
                            onClick = viewModel::markAllSeen,
                            tint = LocalPalette.current.accent,
                        )
                        Spacer(Modifier.width(Space.xs))
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Sync,
                        contentDescription = stringResource(R.string.tracking_check_all),
                        onClick = viewModel::checkNow,
                        enabled = !state.checking && state.configured,
                    )
                },
            )
        }

        Spacer(Modifier.height(Space.m))

        val messageError = state.actionError ?: AppError.NotConfigured().takeIf { !state.configured }
        when {
            messageError != null -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                ErrorCentered(error = messageError, onRetry = viewModel::retry)
            }

            state.tracks.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.tracking_empty_title),
                    description = stringResource(R.string.tracking_empty_body),
                    icon = Icons.Rounded.NotificationsActive,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = if (embedded) {
                    PaddingValues(top = Space.xs)
                } else {
                    navigationBarContentPadding()
                },
            ) {
                item(key = "metrics") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.gutter)
                            .padding(top = Space.l, bottom = Space.s),
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Metric(
                            value = state.unseenTotal.toString(),
                            label = stringResource(R.string.tracking_metric_new),
                            highlight = state.unseenTotal > 0,
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.height(30.dp).width(1.dp).background(LocalPalette.current.hairline))
                        Metric(
                            value = state.tracks.size.toString(),
                            label = stringResource(R.string.tracking_metric_series),
                            modifier = Modifier.weight(1f),
                        )
                        Box(Modifier.height(30.dp).width(1.dp).background(LocalPalette.current.hairline))
                        Metric(
                            value = errorCount.toString(),
                            label = stringResource(R.string.tracking_metric_errors),
                            highlight = errorCount > 0,
                            danger = errorCount > 0,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.checking) {
                    item(key = "checking") {
                        Row(
                            Modifier.padding(horizontal = Space.gutter).padding(bottom = Space.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = LocalPalette.current.accent,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.tracking_checking_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalPalette.current.textTertiary,
                            )
                        }
                    }
                }

                if (attention.isNotEmpty()) {
                    item(key = "attention-header") {
                        Column(
                            Modifier
                                .padding(horizontal = Space.gutter)
                                .padding(top = Space.s, bottom = Space.xs),
                        ) {
                            SectionOverline(stringResource(R.string.tracking_attention))
                        }
                    }
                    items(attention, key = { "a-${it.track.id}" }) { item ->
                        TrackRow(
                            item = item,
                            expanded = state.expandedId == item.track.id,
                            items = if (state.expandedId == item.track.id) state.items else emptyList(),
                            busy = state.busy,
                            onExpand = { viewModel.toggleExpanded(item.track.id) },
                            onOpenDetails = { onOpenDetails(item.track.service, item.track.titleId) },
                            onMarkTrackSeen = { viewModel.markTrackSeen(item.track) },
                            onTogglePause = { viewModel.togglePause(item.track) },
                            onManage = { settingsTrack = item.track },
                            onDelete = { deleteTrack = item.track },
                            onMarkItemSeen = { code ->
                                viewModel.markItemSeen(item.track.id, code)
                            },
                            onDownloadItem = { code ->
                                viewModel.downloadItem(item.track, code)
                            },
                        )
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }
                if (rest.isNotEmpty()) {
                    item(key = "all-header") {
                        Column(
                            Modifier
                                .padding(horizontal = Space.gutter)
                                .padding(top = Space.l, bottom = Space.xs),
                        ) {
                            SectionOverline(stringResource(R.string.tracking_series))
                        }
                    }
                    items(rest, key = { "b-${it.track.id}" }) { item ->
                        TrackRow(
                            item = item,
                            expanded = state.expandedId == item.track.id,
                            items = if (state.expandedId == item.track.id) state.items else emptyList(),
                            busy = state.busy,
                            onExpand = { viewModel.toggleExpanded(item.track.id) },
                            onOpenDetails = { onOpenDetails(item.track.service, item.track.titleId) },
                            onMarkTrackSeen = { viewModel.markTrackSeen(item.track) },
                            onTogglePause = { viewModel.togglePause(item.track) },
                            onManage = { settingsTrack = item.track },
                            onDelete = { deleteTrack = item.track },
                            onMarkItemSeen = { code ->
                                viewModel.markItemSeen(item.track.id, code)
                            },
                            onDownloadItem = { code ->
                                viewModel.downloadItem(item.track, code)
                            },
                        )
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }
            }
        }
    }

    val manage = settingsTrack
    manage?.let { track ->
        TrackSettingsDialog(
            track = track,
            preset = remember(track.id) { viewModel.presetOf(track) },
            onDismiss = { settingsTrack = null },
            onSave = { label, minutes, updated ->
                viewModel.saveSettings(track, label, minutes, updated)
                settingsTrack = null
            },
        )
    }

    val pendingDelete = deleteTrack
    pendingDelete?.let { track ->
        ConfirmDialog(
            title = stringResource(R.string.tracking_delete_title),
            message = stringResource(R.string.tracking_delete_body),
            confirmLabel = stringResource(R.string.tracking_delete_confirm),
            destructive = true,
            onDismiss = { deleteTrack = null },
            onConfirm = {
                viewModel.deleteTrack(track)
                deleteTrack = null
            },
        )
    }
}

@Composable
private fun Metric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    danger: Boolean = false,
) {
    val palette = LocalPalette.current
    Column(modifier) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = when {
                danger -> palette.danger
                highlight -> palette.accent
                else -> palette.textPrimary
            },
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrackRow(
    item: TrackWithCounts,
    expanded: Boolean,
    items: List<TrackItemEntity>,
    busy: Set<String>,
    onExpand: () -> Unit,
    onOpenDetails: () -> Unit,
    onMarkTrackSeen: () -> Unit,
    onTogglePause: () -> Unit,
    onManage: () -> Unit,
    onDelete: () -> Unit,
    onMarkItemSeen: (String) -> Unit,
    onDownloadItem: (String) -> Unit,
) {
    val track = item.track
    val palette = LocalPalette.current
    val trackBusy = track.id in busy
    val sortedItems = remember(items) {
        items.sortedWith(
            compareBy<TrackItemEntity>(
                { it.goneAt != null },
                { it.seenAt != null },
                { it.code },
            ),
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onExpand)
            .padding(horizontal = Space.gutter, vertical = Space.s),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (!track.coverUrl.isNullOrBlank()) {
                CoverImage(
                    url = track.coverUrl,
                    modifier = Modifier.width(44.dp).height(62.dp),
                    contentDescription = null,
                )
                Spacer(Modifier.width(Space.s))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        track.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.state != "active") {
                        Spacer(Modifier.width(Space.xs))
                        Text(
                            stringResource(R.string.tracking_paused),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    listOfNotNull(track.service, track.titleId).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.unseen > 0) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            pluralStringResource(
                                R.plurals.tracking_unseen,
                                item.unseen,
                                item.unseen,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        stringResource(
                            R.string.tracking_last_checked,
                            track.lastCheckedAt?.let { formatEpochMillis(it) }
                                ?: stringResource(R.string.tracking_never),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!track.lastError.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.tracking_last_error, trackingErrorLabel(track.lastError)),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Space.xs))
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp).rotate(if (expanded) 180f else 0f),
            )
        }

        if (expanded) {
            Spacer(Modifier.height(Space.s))
            Hairline()
            Spacer(Modifier.height(Space.s))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (item.unseen > 0) {
                    RowAction(
                        icon = Icons.Rounded.Check,
                        label = stringResource(R.string.tracking_mark_seen),
                        onClick = onMarkTrackSeen,
                        enabled = !trackBusy,
                        loading = trackBusy,
                    )
                }
                RowAction(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = stringResource(R.string.tracking_open),
                    onClick = onOpenDetails,
                    enabled = !trackBusy,
                )
                RowAction(
                    icon = if (track.state == "active") Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    label = stringResource(
                        if (track.state == "active") R.string.tracking_pause else R.string.tracking_resume,
                    ),
                    onClick = onTogglePause,
                    enabled = !trackBusy,
                    loading = trackBusy,
                )
                RowAction(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.tracking_manage),
                    onClick = onManage,
                    enabled = !trackBusy,
                )
                RowAction(
                    icon = Icons.Rounded.DeleteOutline,
                    label = stringResource(R.string.action_delete),
                    onClick = onDelete,
                    enabled = !trackBusy,
                    danger = true,
                )
            }

            Spacer(Modifier.height(Space.m))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionOverline(stringResource(R.string.tracking_items_title))
                Spacer(Modifier.width(6.dp))
                Text(
                    pluralStringResource(
                        R.plurals.tracking_items_count,
                        item.total,
                        item.total,
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textTertiary,
                )
            }
            Spacer(Modifier.height(6.dp))
            if (sortedItems.isEmpty()) {
                Text(
                    stringResource(R.string.tracking_no_items),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            } else {
                sortedItems.forEach { itemRow ->
                    TrackItemRow(
                        item = itemRow,
                        busy = "${track.id}:${itemRow.code}" in busy,
                        onMarkSeen = { onMarkItemSeen(itemRow.code) },
                        onDownload = { onDownloadItem(itemRow.code) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackItemRow(
    item: TrackItemEntity,
    busy: Boolean,
    onMarkSeen: () -> Unit,
    onDownload: () -> Unit,
) {
    val palette = LocalPalette.current
    val isNew = item.seenAt == null && item.goneAt == null
    val isGone = item.goneAt != null
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.code,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            color = if (isGone) palette.textTertiary else palette.textSecondary,
        )
        Spacer(Modifier.width(Space.xs))
        StatusBadge(
            stringResource(
                when {
                    isGone -> R.string.tracking_item_gone
                    isNew -> R.string.tracking_item_new
                    else -> R.string.tracking_item_seen
                },
            ),
            when {
                isGone -> Tone.NEUTRAL
                isNew -> Tone.ACCENT
                else -> Tone.GREEN
            },
        )
        Spacer(Modifier.weight(1f))
        if (!item.title.isNullOrBlank()) {
            Text(
                item.title,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(Space.xs))
        }
        if (isNew) {
            IconAction(
                icon = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.tracking_item_mark_seen),
                onClick = onMarkSeen,
                enabled = !busy,
            )
        }
        if (!isGone) {
            IconAction(
                icon = Icons.Rounded.Download,
                contentDescription = stringResource(R.string.tracking_item_download),
                onClick = onDownload,
                enabled = !busy,
                loading = busy,
            )
        }
    }
}

@Composable
private fun RowAction(
    icon: ImageVector,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    danger: Boolean = false,
) {
    val palette = LocalPalette.current
    val tint = if (danger) palette.danger else palette.textSecondary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.xs))
            .then(
                if (enabled && !loading) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else Modifier,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 1.5.dp,
                color = tint,
            )
        } else {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        }
        if (label != null) {
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}

@Composable
private fun IconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(Radius.xs))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 1.5.dp,
                color = palette.accent,
            )
        } else {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = if (enabled) palette.textSecondary else palette.textTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun TrackSettingsDialog(
    track: TrackEntity,
    preset: JsonObject?,
    onDismiss: () -> Unit,
    onSave: (String, Int?, JsonObject?) -> Unit,
) {
    var label by rememberSaveable(track.id) { mutableStateOf(track.label) }
    var interval by rememberSaveable(track.id) {
        mutableStateOf(track.intervalMinutes?.toString().orEmpty())
    }
    var selection by remember(track.id) {
        mutableStateOf(preset?.toDownloadSelection() ?: DownloadSelection())
    }
    GlassDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.tracking_settings_title),
    ) {
        GlassTextField(
            value = label,
            onValueChange = { label = it },
            label = stringResource(R.string.tracking_label),
            singleLine = true,
        )
        Spacer(Modifier.height(Space.s))
        GlassSelectField(
            label = stringResource(R.string.tracking_interval),
            value = interval,
            options = listOf(
                PickerOption("", stringResource(R.string.tracking_interval_default)),
                PickerOption("15", pluralStringResource(R.plurals.tracking_minutes, 15, 15)),
                PickerOption("30", pluralStringResource(R.plurals.tracking_minutes, 30, 30)),
                PickerOption("60", pluralStringResource(R.plurals.tracking_hours, 1, 1)),
                PickerOption("180", pluralStringResource(R.plurals.tracking_hours, 3, 3)),
                PickerOption("360", pluralStringResource(R.plurals.tracking_hours, 6, 6)),
                PickerOption("720", pluralStringResource(R.plurals.tracking_hours, 12, 12)),
                PickerOption("1440", pluralStringResource(R.plurals.tracking_hours, 24, 24)),
            ),
            onSelect = { interval = it },
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            stringResource(R.string.tracking_interval_note),
            style = MaterialTheme.typography.bodySmall,
            color = LocalPalette.current.textTertiary,
        )
        if (preset != null) {
            Spacer(Modifier.height(Space.m))
            PresetPicks(
                selection = selection,
                onSelection = { selection = it },
            )
        }
        Spacer(Modifier.height(Space.l))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            GlassButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                variant = ButtonVariant.SECONDARY,
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = stringResource(R.string.action_save),
                onClick = {
                    val updated = preset?.let { current ->
                        buildTrackingPreset(
                            selection = selection,
                            advancedValues = current.toAdvancedValues(),
                            extra = current.presetExtras(),
                        )
                    }
                    onSave(label, interval.toIntOrNull(), updated)
                },
                enabled = label.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun List<String>.toggle(value: String): List<String> =
    if (value in this) this - value else this + value

@Composable
private fun PresetPicks(
    selection: DownloadSelection,
    onSelection: (DownloadSelection) -> Unit,
) {
    val palette = LocalPalette.current
    WoodenPickGroup(
        label = stringResource(R.string.details_quality),
        hint = stringResource(R.string.details_any),
        options = listOf("480", "720", "1080", "1440", "2160"),
        selected = selection.quality.toSet(),
        onToggle = { onSelection(selection.copy(quality = selection.quality.toggle(it))) },
    )
    WoodenPickGroup(
        label = stringResource(R.string.details_vcodec),
        hint = stringResource(R.string.details_any),
        options = listOf("H.264", "H.265", "VP9", "AV1"),
        selected = selection.vcodec.toSet(),
        onToggle = { onSelection(selection.copy(vcodec = selection.vcodec.toggle(it))) },
    )
    WoodenPickGroup(
        label = stringResource(R.string.details_range),
        hint = "SDR",
        options = listOf("SDR", "HLG", "HDR10", "HDR10P", "DV", "HYBRID"),
        selected = selection.range.toSet(),
        onToggle = { onSelection(selection.copy(range = selection.range.toggle(it))) },
    )
    if (selection.audioLanguages.isEmpty()) {
        Text(
            stringResource(R.string.tracking_preset_audio_hint),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
            modifier = Modifier.padding(top = Space.xs),
        )
    } else {
        WoodenPickGroup(
            label = stringResource(R.string.details_audio_language),
            hint = stringResource(R.string.details_original),
            options = selection.audioLanguages,
            selected = selection.audioLanguages.toSet(),
            onToggle = {
                onSelection(selection.copy(audioLanguages = selection.audioLanguages.toggle(it)))
            },
        )
    }
    if (selection.subtitleLanguages.isNotEmpty()) {
        WoodenPickGroup(
            label = stringResource(R.string.details_subtitle_language),
            hint = stringResource(R.string.details_all),
            options = selection.subtitleLanguages,
            selected = selection.subtitleLanguages.toSet(),
            onToggle = {
                onSelection(
                    selection.copy(subtitleLanguages = selection.subtitleLanguages.toggle(it)),
                )
            },
        )
    }
}

@Composable
private fun WoodenPickGroup(
    label: String,
    hint: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    val palette = LocalPalette.current
    Column(Modifier.padding(bottom = Space.s)) {
        Text(
            "$label · $hint",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { value ->
                GlassChip(
                    text = value,
                    selected = value in selected,
                    onClick = { onToggle(value) },
                )
            }
        }
    }
}

