@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package kurumi.unshackle.feature.history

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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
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
import kurumi.unshackle.core.common.formatDateTime
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.ConfirmDialog
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassChip
import kurumi.unshackle.core.designsystem.GlassDialog
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.core.designsystem.jobKindLabel
import kurumi.unshackle.core.designsystem.statusLabel
import kurumi.unshackle.domain.model.HistoryEntry
import kurumi.unshackle.domain.model.JobKind
import kurumi.unshackle.domain.model.Tone
import kurumi.unshackle.domain.model.statusTone
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel(),
    embedded: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }

    LaunchedEffect(Unit) { viewModel.onScreenVisible() }

    Column(Modifier.fillMaxSize()) {
        if (!embedded) {
            StandardPageHeader(
                title = stringResource(R.string.history_title),
                actions = {
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        onClick = { viewModel.refresh(true) },
                    )
                },
            )
        }

        if (state.seenServices.size > 1) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.gutter)
                    .padding(top = Space.m),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.seenServices.forEach { service ->
                    GlassChip(
                        text = service,
                        selected = state.serviceFilter == service,
                        onClick = { viewModel.setServiceFilter(service) },
                    )
                }
            }
        }

        Spacer(Modifier.height(Space.m))

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val messageError = state.error ?: state.actionError
            when {
                messageError != null -> ErrorCentered(
                    error = messageError,
                    onRetry = { viewModel.refresh(true) },
                    modifier = Modifier.padding(horizontal = Space.gutter),
                )

                state.loading && state.entries.isEmpty() -> LazyColumn(Modifier.fillMaxSize()) {
                    items(Skeleton.sample, key = { "skeleton-$it" }) {
                        HistorySkeleton()
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }

                state.entries.isEmpty() -> EmptyState(
                    title = stringResource(
                        if (state.serviceFilter != null) R.string.history_empty_filtered
                        else R.string.history_empty_title,
                    ),
                    description = stringResource(
                        if (state.serviceFilter != null) R.string.history_empty_filtered_body
                        else R.string.history_empty_body,
                    ),
                    icon = Icons.Rounded.History,
                )

                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.entries, key = { it.jobId }) { entry ->
                        HistoryRow(
                            entry = entry,
                            expanded = entry.jobId in state.expanded,
                            deleting = entry.jobId in state.deleting,
                            onToggle = { viewModel.toggleExpanded(entry.jobId) },
                            onDelete = { pendingDelete = entry },
                        )
                        Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                    if (state.maybeMore) {
                        item(key = "more") {
                            GlassButton(
                                text = stringResource(R.string.history_load_more),
                                onClick = viewModel::loadMore,
                                variant = ButtonVariant.SECONDARY,
                                loading = state.loadingMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.gutter)
                                    .padding(top = Space.m),
                            )
                        }
                    }
                }
            }
        }
    }

    val target = pendingDelete
    if (target != null) {
        ConfirmDialog(
            title = stringResource(R.string.history_delete_title),
            message = stringResource(R.string.history_delete_body),
            confirmLabel = stringResource(R.string.history_delete_confirm),
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                viewModel.deleteEntry(target.jobId)
                pendingDelete = null
            },
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    expanded: Boolean,
    deleting: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPalette.current
    val kind = historyKind(entry)
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = Space.gutter, vertical = Space.s),
    ) {
        Row {
            Column(Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(statusLabel(entry.status), statusTone(entry.status))
                    if (kind != JobKind.DOWNLOAD) {
                        StatusBadge(jobKindLabel(kind), Tone.NEUTRAL)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    entry.title ?: entry.titleId,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    listOfNotNull(entry.service.takeIf { it.isNotBlank() }, entry.titleId)
                        .joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!entry.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        entry.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Space.s))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatDateTime(entry.completedTime ?: entry.createdTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pluralStringResource(
                            R.plurals.history_files,
                            entry.outputFiles.size,
                            entry.outputFiles.size,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textTertiary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(14.dp).rotate(if (expanded) 180f else 0f),
                    )
                }
            }
        }

        if (expanded) {
            Spacer(Modifier.height(Space.s))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = Space.xs),
            ) {
                val selection = selectionChips(entry)
                selection.forEach { (label, values) ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textTertiary,
                            modifier = Modifier.width(88.dp).padding(top = 1.dp),
                        )
                        Text(
                            values.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (entry.outputFiles.isNotEmpty()) {
                    Spacer(Modifier.height(Space.xs))
                    SectionOverline(stringResource(R.string.history_files_label))
                    Spacer(Modifier.height(4.dp))
                    entry.outputFiles.forEach { file ->
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = palette.textTertiary,
                                modifier = Modifier.size(12.dp).padding(top = 2.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                file,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = palette.textTertiary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Space.s))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.xs))
                        .clickable(role = Role.Button, onClick = onDelete)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.history_delete),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.danger,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistorySkeleton() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter, vertical = Space.s),
    ) {
        Row {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBox(Modifier.size(6.dp), CircleShape)
                    Spacer(Modifier.width(Skeleton.gap))
                    SkeletonText(MaterialTheme.typography.labelMedium, widths = listOf(0.32f))
                }
                Spacer(Modifier.height(5.dp))
                SkeletonText(MaterialTheme.typography.titleSmall, widths = listOf(0.62f))
                Spacer(Modifier.height(2.dp))
                SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.42f))
            }
            Spacer(Modifier.width(Space.s))
            Column(horizontalAlignment = Alignment.End) {
                SkeletonText(MaterialTheme.typography.labelSmall, modifier = Modifier.width(72.dp))
                Spacer(Modifier.height(2.dp))
                SkeletonText(MaterialTheme.typography.labelSmall, modifier = Modifier.width(58.dp))
            }
        }
    }
}

private fun historyKind(entry: HistoryEntry): JobKind {
    val params = entry.parameters ?: return JobKind.DOWNLOAD
    if ((params["skip_dl"] as? JsonPrimitive)?.content == "true") return JobKind.KEYS
    if (params["sample"] is JsonPrimitive) return JobKind.SAMPLE
    return JobKind.DOWNLOAD
}

@Composable
private fun selectionChips(entry: HistoryEntry): List<Pair<String, List<String>>> {
    val params = entry.parameters ?: return emptyList()
    fun strings(key: String): List<String> = when (val element = params[key]) {
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.content }
        is JsonPrimitive -> listOfNotNull(element.content.takeIf { it.isNotBlank() })
        else -> emptyList()
    }
    val rows = buildList {
        add(stringResource(R.string.history_type) to listOf(
            when (historyKind(entry)) {
                JobKind.KEYS -> stringResource(R.string.history_type_keys)
                JobKind.SAMPLE -> stringResource(R.string.history_type_sample)
                JobKind.DOWNLOAD -> stringResource(R.string.history_type_full)
            },
        ))
        val wanted = strings("wanted")
        add(stringResource(R.string.history_episodes) to if (wanted.isEmpty()) listOf(stringResource(R.string.history_movie)) else wanted)
        val quality = strings("quality")
        if (quality.isNotEmpty()) add(stringResource(R.string.details_quality) to quality.map { "${it}p" })
        val codecs = strings("vcodec")
        if (codecs.isNotEmpty()) add(stringResource(R.string.details_vcodec) to codecs)
        val ranges = strings("range")
        if (ranges.isNotEmpty()) add(stringResource(R.string.details_range) to ranges)
        val audio = strings("a_lang")
        if (audio.isNotEmpty()) add(stringResource(R.string.details_audio_language) to audio)
        val subs = strings("s_lang")
        if (subs.isNotEmpty()) add(stringResource(R.string.details_subtitle_language) to subs)
    }
    return rows.filter { it.second.isNotEmpty() }
}
