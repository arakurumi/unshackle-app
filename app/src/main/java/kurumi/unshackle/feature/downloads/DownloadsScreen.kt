@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package kurumi.unshackle.feature.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.navigationBarContentPadding
import kurumi.unshackle.core.designsystem.ScrollableStatePane
import kurumi.unshackle.core.common.formatDateTime
import kurumi.unshackle.core.designsystem.ConfirmDialog
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorState
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassChip
import kurumi.unshackle.core.designsystem.GlassDialog
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.GlassProgressBar
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.GlassBottomSheet
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.LabelValueRow
import kurumi.unshackle.core.designsystem.LoadingState
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.QrCodeView
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.core.designsystem.displayMessage
import kurumi.unshackle.core.designsystem.jobKindLabel
import kurumi.unshackle.core.designsystem.statusLabel
import kurumi.unshackle.domain.model.Job
import kurumi.unshackle.domain.model.JobKind
import kurumi.unshackle.domain.model.JobProgress
import kurumi.unshackle.domain.model.Tone
import kurumi.unshackle.domain.model.isFinishedStatus
import kurumi.unshackle.domain.model.isQueuedStatus
import kurumi.unshackle.domain.model.jobKind
import kurumi.unshackle.domain.model.jobView
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

private val SORT_FIELDS = listOf(
    "created_time" to R.string.downloads_sort_created,
    "started_time" to R.string.downloads_sort_started,
    "completed_time" to R.string.downloads_sort_completed,
    "progress" to R.string.downloads_sort_progress,
    "status" to R.string.downloads_sort_status,
    "service" to R.string.downloads_sort_service,
)

private val STATUS_FILTERS = listOf("queued", "downloading", "completed", "failed", "cancelled")

@Composable
fun DownloadsScreen(
    viewModel: DownloadsViewModel = hiltViewModel(),
    embedded: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showTools by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.onScreenVisible() }
    DisposableEffect(Unit) { onDispose { viewModel.onScreenHidden() } }

    val hasFinished = remember(state.jobs) { state.jobs.any { isFinishedStatus(it.status) } }
    val queuedCount = state.jobs.count { isQueuedStatus(it.status) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!embedded) {
            StandardPageHeader(
                title = stringResource(R.string.downloads_title),
                actions = {
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        onClick = viewModel::refreshNow,
                    )
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space.gutter, end = Space.gutter, top = Space.m, bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    GlassChip(
                        text = stringResource(R.string.downloads_all),
                        selected = state.statusFilter == null,
                        onClick = { viewModel.setStatusFilter(null) },
                    )
                }
                items(STATUS_FILTERS) { status ->
                    GlassChip(
                        text = statusLabel(status),
                        selected = state.statusFilter == status,
                        onClick = { viewModel.setStatusFilter(status) },
                    )
                }
            }
            Spacer(Modifier.width(Space.xs))
            Box {
                GlassIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.downloads_sort_title),
                    onClick = { showTools = true },
                )
                if (state.serviceFilter != null || state.sortBy != "created_time" || state.sortOrder != "desc") {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp, end = 8.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(LocalPalette.current.accent),
                    )
                }
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val messageError = state.error ?: state.actionError
            when {
                messageError != null -> ErrorCentered(
                    error = messageError,
                    onRetry = viewModel::refreshNow,
                    modifier = Modifier.padding(horizontal = Space.gutter),
                )

                state.loading && state.jobs.isEmpty() -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = navigationBarContentPadding(),
                ) {
                    items(Skeleton.sample, key = { "skeleton-$it" }) {
                        JobSkeleton()
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }

                state.jobs.isEmpty() -> ScrollableStatePane(Modifier.imePadding()) {
                    EmptyState(
                        title = stringResource(
                            if (state.statusFilter != null || state.serviceFilter != null) R.string.downloads_empty_filtered
                            else R.string.downloads_empty_title,
                        ),
                        description = stringResource(
                            if (state.statusFilter != null || state.serviceFilter != null) R.string.downloads_empty_filtered_body
                            else R.string.downloads_empty_body,
                        ),
                        icon = Icons.Rounded.Download,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = navigationBarContentPadding(),
                ) {
                    items(state.jobs, key = { it.jobId }) { job ->
                        JobRow(
                            job = job,
                            expanded = state.expandedJobId == job.jobId,
                            busy = job.jobId in state.busyIds,
                            queuedCount = queuedCount,
                            onToggle = { viewModel.toggleExpanded(job.jobId) },
                            onCancel = { viewModel.cancelJob(job.jobId) },
                            onRemove = { viewModel.removeJob(job.jobId) },
                            onRetry = { viewModel.retryJob(job.jobId) },
                            onMoveFront = { viewModel.moveToFront(job.jobId) },
                            onAnswer = { response -> viewModel.answerJob(job.jobId, response) },
                        )
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }
            }
        }
    }

    if (showTools) {
        ToolsSheet(
            state = state,
            hasFinished = hasFinished,
            onDismiss = { showTools = false },
            onServiceFilter = viewModel::setServiceFilter,
            onSortBy = viewModel::setSortBy,
            onSortOrder = viewModel::setSortOrder,
            onClearFinished = {
                showTools = false
                showClearConfirm = true
            },
        )
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.downloads_clear_confirm_title),
            message = stringResource(R.string.downloads_clear_confirm_body),
            confirmLabel = stringResource(R.string.action_confirm),
            destructive = true,
            busy = state.clearingFinished,
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                viewModel.clearFinished()
            },
        )
    }
}

@Composable
private fun JobRow(
    job: Job,
    expanded: Boolean,
    busy: Boolean,
    queuedCount: Int,
    onToggle: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onRetry: () -> Unit,
    onMoveFront: () -> Unit,
    onAnswer: (String) -> Unit,
) {
    val palette = LocalPalette.current
    val view = remember(job) { jobView(job) }
    val kind = remember(job) { jobKind(job) }
    var input by rememberSaveable(job.jobId) { mutableStateOf("") }
    var showTrace by rememberSaveable(job.jobId) { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = Space.gutter, vertical = Space.s),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(
                        text = if (view.keysOnly && view.active) stringResource(R.string.downloads_keys_only_status)
                        else statusLabel(job.status),
                        tone = view.tone,
                    )
                    if (kind != JobKind.DOWNLOAD) {
                        StatusBadge(jobKindLabel(kind), Tone.NEUTRAL)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    view.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    listOfNotNull(job.service, job.jobId.takeIf { it.isNotBlank() })
                        .joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Space.s))
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier
                    .align(Alignment.Top)
                    .padding(top = Space.xs)
                    .size(16.dp)
                    .rotate(if (expanded) 180f else 0f),
            )
        }

        when {
            view.error != null -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    view.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            view.done -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    when (kind) {
                        JobKind.KEYS -> stringResource(R.string.downloads_keys_obtained)
                        JobKind.SAMPLE -> stringResource(R.string.downloads_sample_saved)
                        JobKind.DOWNLOAD -> stringResource(R.string.downloads_done)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.success,
                )
            }
            view.message != null -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    view.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (view.progress != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassProgressBar(
                    progress = view.progress.takeIf { it.determinate && !it.muxing }
                        ?.let { (it.percent / 100.0).toFloat() },
                    modifier = Modifier.weight(1f),
                    height = 3.dp,
                )
                Spacer(Modifier.width(Space.xs))
                Text(
                    progressLabel(view.progress),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textTertiary,
                    maxLines = 1,
                )
            }
            val tracks = job.trackProgress
            if (tracks != null && tracks.size > 1) {
                Spacer(Modifier.height(8.dp))
                tracks.forEach { track ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            track.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary,
                            modifier = Modifier.width(112.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        GlassProgressBar(
                            progress = (track.progress / 100.0).toFloat().coerceIn(0f, 1f),
                            modifier = Modifier.weight(1f),
                            height = 3.dp,
                        )
                        Spacer(Modifier.width(Space.xs))
                        Text(
                            "${track.progress.toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textTertiary,
                            modifier = Modifier.width(32.dp),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }
        }

        if (view.progress != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tracksLabel(job),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                job.speed?.takeIf { it.isNotBlank() }?.let { speed ->
                    Spacer(Modifier.width(Space.xs))
                    Text(
                        speed,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.textTertiary,
                        maxLines = 1,
                    )
                }
            }
        }

        val episodes = view.episodes
        if (episodes != null && expanded) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(
                        R.plurals.downloads_episodes_done,
                        episodes.wanted.size,
                        episodes.done.size,
                        episodes.wanted.size,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
                Spacer(Modifier.weight(1f))
                val current = view.current
                if (current != null) {
                    Text(
                        stringResource(
                            if (view.keysOnly) R.string.downloads_keys_ep else R.string.downloads_downloading_ep,
                            current,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                episodes.wanted.forEach { code ->
                    EpisodeChip(code = code, done = code in episodes.done, current = code == view.current)
                }
            }
        }

        if (view.done && !job.skippedSubtitles.isNullOrEmpty() && expanded) {
            val langs = job.skippedSubtitles.map { it.language }.distinct()
            Spacer(Modifier.height(8.dp))
            Text(
                pluralStringResource(
                    R.plurals.downloads_skipped_subs,
                    job.skippedSubtitles.size,
                    job.skippedSubtitles.size,
                    langs.joinToString(", "),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.warning,
            )
        }

        if (view.active && !job.qr.isNullOrBlank()) {
            Spacer(Modifier.height(Space.s))
            Row(verticalAlignment = Alignment.CenterVertically) {
                QrCodeView(text = job.qr, size = 132.dp)
                Spacer(Modifier.width(Space.s))
                Text(
                    stringResource(R.string.downloads_qr_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            }
        }

        if (view.active && !job.inputPrompt.isNullOrBlank()) {
            Spacer(Modifier.height(Space.s))
            Text(
                job.inputPrompt,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = stringResource(R.string.downloads_input_placeholder),
                    enabled = !busy,
                )
                Spacer(Modifier.width(Space.xs))
                QuietAction(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    label = stringResource(R.string.downloads_send),
                    enabled = input.isNotBlank() && !busy,
                    loading = busy,
                    onClick = {
                        onAnswer(input)
                        input = ""
                    },
                )
            }
        }

        if (expanded) {
            Spacer(Modifier.height(Space.s))
            JobDetailsBlock(job = job, showTrace = showTrace, onToggleTrace = { showTrace = !showTrace })
        }

        val hasActions = view.active || view.retryable
        if (expanded && hasActions) {
            Spacer(Modifier.height(Space.s))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                if (view.active) {
                    if (view.queued && queuedCount > 1) {
                        JobActionButton(
                            icon = Icons.Rounded.ArrowUpward,
                            label = stringResource(R.string.downloads_move_front),
                            onClick = onMoveFront,
                            enabled = !busy,
                            loading = busy,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    JobActionButton(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.downloads_cancel),
                        onClick = onCancel,
                        enabled = !busy,
                        loading = busy,
                        danger = true,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    if (view.retryable) {
                        JobActionButton(
                            icon = Icons.Rounded.Replay,
                            label = stringResource(R.string.downloads_retry),
                            onClick = onRetry,
                            enabled = !busy,
                            loading = busy,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    JobActionButton(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.downloads_remove),
                        onClick = onRemove,
                        enabled = !busy,
                        loading = busy,
                        danger = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun JobActionButton(
    icon: ImageVector,
    label: String,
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
            .heightIn(min = Dims.button)
            .clip(RoundedCornerShape(Radius.sm))
            .background(palette.raised)
            .then(
                if (enabled && !loading) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier,
            )
            .padding(horizontal = Space.s),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 1.5.dp,
                color = tint,
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(Space.xs))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun progressLabel(progress: JobProgress): String = when {
    progress.muxing -> "??"
    progress.determinate -> "${progress.percent.toInt()}%"
    else -> "??"
}

private fun tracksLabel(job: Job): String {
    val total = job.totalTracks ?: return ""
    if (total <= 0) return ""
    return "${job.completedTracks ?: 0}/$total"
}

@Composable
private fun JobDetailsBlock(job: Job, showTrace: Boolean, onToggleTrace: () -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(LocalPalette.current.surface)
            .padding(Space.m),
    ) {
        val params = parameterLabels(job)
        if (params.isNotEmpty()) {
            SectionOverline(stringResource(R.string.downloads_parameters))
            Spacer(Modifier.height(5.dp))
            Text(
                params.joinToString("   "),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = palette.textSecondary,
            )
            Spacer(Modifier.height(Space.s))
        }

        job.notice?.takeIf { it.isNotBlank() }?.let { notice ->
            SectionOverline(stringResource(R.string.downloads_notice))
            Spacer(Modifier.height(4.dp))
            SelectionContainer {
                Text(
                    notice,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                )
            }
            Spacer(Modifier.height(Space.s))
        }

        LabelValueRow(stringResource(R.string.downloads_created), formatDateTime(job.createdTime))
        job.startedTime?.let { LabelValueRow(stringResource(R.string.downloads_started), formatDateTime(it)) }
        job.completedTime?.let { LabelValueRow(stringResource(R.string.downloads_completed), formatDateTime(it)) }

        if (job.outputFiles.isNotEmpty()) {
            Spacer(Modifier.height(Space.s))
            SectionOverline(stringResource(R.string.downloads_output_files))
            Spacer(Modifier.height(4.dp))
            job.outputFiles.forEach { file ->
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(12.dp).padding(top = 2.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    SelectionContainer {
                        Text(
                            file,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = palette.textSecondary,
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.downloads_server_files_note),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (!job.errorCode.isNullOrBlank() || !job.errorDetails.isNullOrBlank() ||
            !job.errorTraceback.isNullOrBlank() || !job.workerStderr.isNullOrBlank()
        ) {
            Spacer(Modifier.height(Space.s))
            SectionOverline(stringResource(R.string.downloads_error_details))
            if (!job.errorCode.isNullOrBlank()) {
                Text(
                    job.errorCode,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = palette.danger,
                )
            }
            if (!job.errorDetails.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                SelectionContainer {
                    Text(
                        job.errorDetails,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
            }
            if (!job.errorTraceback.isNullOrBlank() || !job.workerStderr.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                QuietAction(
                    icon = Icons.Rounded.ExpandMore,
                    label = stringResource(R.string.downloads_technical),
                    onClick = onToggleTrace,
                )
                if (showTrace) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .clip(RoundedCornerShape(Radius.sm))
                            .background(palette.canvas)
                            .verticalScroll(rememberScrollState())
                            .padding(Space.xs),
                    ) {
                        SelectionContainer {
                            Text(
                                listOfNotNull(
                                    job.errorTraceback?.let { "Traceback:\n$it" },
                                    job.workerStderr?.let { "Worker stderr:\n$it" },
                                ).joinToString("\n\n"),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeChip(code: String, done: Boolean, current: Boolean) {
    val palette = LocalPalette.current
    val background = when {
        done -> palette.success.copy(alpha = 0.13f)
        current -> palette.accent.copy(alpha = 0.16f)
        else -> palette.raised
    }
    val color = when {
        done -> palette.success
        current -> palette.accent
        else -> palette.textTertiary
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(Radius.xs))
            .background(background)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            code,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = color,
        )
    }
}

@Composable
private fun QuietAction(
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
private fun ToolsSheet(
    state: DownloadsUiState,
    hasFinished: Boolean,
    onDismiss: () -> Unit,
    onServiceFilter: (String?) -> Unit,
    onSortBy: (String) -> Unit,
    onSortOrder: (String) -> Unit,
    onClearFinished: () -> Unit,
) {
    val palette = LocalPalette.current
    GlassBottomSheet(onDismiss = onDismiss) {
        if (state.seenServices.isNotEmpty()) {
            SectionOverline(stringResource(R.string.downloads_service))
            Spacer(Modifier.height(Space.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GlassChip(
                    text = stringResource(R.string.downloads_all),
                    selected = state.serviceFilter == null,
                    onClick = { onServiceFilter(null) },
                )
                state.seenServices.forEach { service ->
                    GlassChip(
                        text = service,
                        selected = state.serviceFilter == service,
                        onClick = { onServiceFilter(service) },
                    )
                }
            }
            Spacer(Modifier.height(Space.l))
        }

        SectionOverline(stringResource(R.string.downloads_sort_title))
        Spacer(Modifier.height(4.dp))
        SORT_FIELDS.forEach { (value, labelRes) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable(role = Role.Button) { onSortBy(value) }
                    .padding(horizontal = Space.xs, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (state.sortBy == value) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(Space.m))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassChip(
                text = stringResource(R.string.downloads_order_desc),
                selected = state.sortOrder == "desc",
                onClick = { onSortOrder("desc") },
            )
            GlassChip(
                text = stringResource(R.string.downloads_order_asc),
                selected = state.sortOrder == "asc",
                onClick = { onSortOrder("asc") },
            )
        }

        if (hasFinished) {
            Spacer(Modifier.height(Space.l))
            Hairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable(role = Role.Button, onClick = onClearFinished)
                    .padding(horizontal = Space.xs, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = palette.danger,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(Space.xs))
                Text(
                    stringResource(R.string.downloads_clear_finished),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.danger,
                )
            }
        }
    }
}

@Composable
private fun JobSkeleton() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter, vertical = Space.s),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBox(Modifier.size(6.dp), CircleShape)
                    Spacer(Modifier.width(Skeleton.gap))
                    SkeletonText(MaterialTheme.typography.labelMedium, widths = listOf(0.3f))
                }
                Spacer(Modifier.height(5.dp))
                SkeletonText(MaterialTheme.typography.titleSmall, widths = listOf(0.62f))
                Spacer(Modifier.height(2.dp))
                SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.42f))
            }
            Spacer(Modifier.width(Space.s))
            Column(horizontalAlignment = Alignment.End) {
                ShimmerBox(Modifier.width(46.dp).height(24.dp))
                Spacer(Modifier.height(Skeleton.tightGap))
                ShimmerBox(Modifier.size(Skeleton.icon), CircleShape)
            }
        }
        Spacer(Modifier.height(Skeleton.gap))
        ShimmerBox(Modifier.fillMaxWidth().height(3.dp), RoundedCornerShape(1.5.dp))
        Spacer(Modifier.height(Skeleton.gap))
        ShimmerBox(Modifier.fillMaxWidth(0.5f).height(Skeleton.body))
    }
}

private fun parameterLabels(job: Job): List<String> {
    val params = job.parameters ?: return emptyList()
    val labels = mutableListOf<String>()
    listOf("wanted", "quality", "vcodec", "range", "a_lang", "s_lang", "profile", "output_dir").forEach { key ->
        val element = params[key] ?: return@forEach
        val value = when (element) {
            is JsonArray -> element.joinToString(", ") { (it as? JsonPrimitive)?.content.orEmpty() }
            is JsonPrimitive -> element.content
            else -> ""
        }
        if (value.isNotBlank()) labels += "$key $value"
    }
    if ((params["skip_dl"] as? JsonPrimitive)?.content == "true") labels += "skip_dl"
    if ((params["sample"] as? JsonPrimitive)?.content != null) labels += "sample"
    return labels.take(14)
}
