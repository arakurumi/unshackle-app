@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package kurumi.unshackle.feature.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.CoverImage
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.ErrorState
import kurumi.unshackle.core.designsystem.GlassBottomSheet
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassChip
import kurumi.unshackle.core.designsystem.GlassDialog
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.GlassSelectField
import kurumi.unshackle.core.designsystem.GlassSwitchRow
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.LabelValueRow
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.PickerOption
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.core.designsystem.TopBar
import kurumi.unshackle.core.designsystem.displayMessage
import kurumi.unshackle.domain.model.ADVANCED_FIELDS
import kurumi.unshackle.domain.model.Tone
import kurumi.unshackle.domain.model.TrackSummary
import kurumi.unshackle.domain.model.canSelectTitle

private val CODECS = listOf("H.264", "H.265", "VP9", "AV1")
private val RANGES = listOf("SDR", "HLG", "HDR10", "HDR10P", "DV", "HYBRID")

@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTracking: () -> Unit,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEpisodes by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var showTrackDialog by rememberSaveable { mutableStateOf(false) }
    var trackLabel by rememberSaveable { mutableStateOf("") }
    var trackBaseline by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(showTrackDialog) {
        if (showTrackDialog) {
            trackLabel = state.header
            trackBaseline = true
        }
    }
    LaunchedEffect(state.tracked) {
        if (state.tracked) showTrackDialog = false
    }
    LaunchedEffect(state.startedJob?.jobId) {
        if (state.startedJob != null) {
            viewModel.consumeStartedJob()
            onOpenDownloads()
        }
    }

    val showBottom = !state.loading && state.loadError == null && state.startError == null
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = stringResource(R.string.details_title),
                onBack = onBack,
                actions = {
                    if (state.availabilityRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = LocalPalette.current.accent,
                        )
                    } else {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.details_refresh_availability),
                            onClick = viewModel::refreshAvailability,
                            enabled = !state.loading,
                        )
                    }
                },
            )

            when {
                state.loading -> Box(
                    Modifier.weight(1f).fillMaxWidth().imePadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.m)) {
                        DetailsSkeleton()
                    }
                }
                state.loadError != null -> Box(
                    Modifier.weight(1f).fillMaxWidth().imePadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    ErrorCentered(
                        error = state.loadError!!,
                        onRetry = viewModel::load,
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().imePadding(),
                    contentPadding = PaddingValues(
                        bottom = if (showBottom) 116.dp else Space.xxl,
                    ),
                ) {
                    item(key = "title") {
                        TitleBlock(state, onTrackClick = {
                            if (state.tracked) onOpenTracking() else showTrackDialog = true
                        })
                    }

                    if (state.coverUrl != null || !state.description.isNullOrBlank()) {
                        item(key = "hero") { HeroBlock(state) }
                    }

                    if (state.episodic && state.episodes.isNotEmpty()) {
                        item(key = "episodes") {
                            EpisodesBlock(state = state, onOpenPicker = { showEpisodes = true })
                        }
                    }

                    item(key = "tracks") {
                        TracksBlock(state = state, onRefreshTracks = viewModel::loadSelectedTracks)
                    }

                    item(key = "config") {
                        DownloadConfig(
                            state = state,
                            showAdvanced = showAdvanced,
                            onToggleAdvanced = { showAdvanced = !showAdvanced },
                            onProfile = viewModel::setProfile,
                            onServiceValues = viewModel::updateServiceValues,
                            onAdvancedValues = viewModel::updateAdvanced,
                            onToggleQuality = viewModel::toggleQuality,
                            onToggleCodec = viewModel::toggleCodec,
                            onToggleRange = viewModel::toggleRange,
                            onToggleAudio = viewModel::toggleAudioLanguage,
                            onToggleSubtitle = viewModel::toggleSubtitleLanguage,
                        )
                    }

                    val startErrorRes = state.startErrorRes
                    if (startErrorRes != null) {
                        item(key = "start-error-res") {
                            Text(
                                stringResource(startErrorRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalPalette.current.danger,
                                modifier = Modifier.padding(horizontal = Space.gutter).padding(top = Space.s),
                            )
                        }
                    }
                }
            }
        }

        if (showBottom) {
            StartBar(
                state = state,
                onStart = viewModel::startDownload,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        state.startError?.let { error ->
            ErrorCentered(error = error)
        }
    }

    if (showEpisodes) {
        EpisodeSheet(
            state = state,
            onToggle = viewModel::toggleEpisode,
            onSelectAll = viewModel::selectAllEpisodes,
            onClear = viewModel::clearEpisodes,
            onDismiss = { showEpisodes = false },
        )
    }

    if (showTrackDialog) {
        TrackDialog(
            state = state,
            label = trackLabel,
            baseline = trackBaseline,
            onLabelChange = { trackLabel = it },
            onBaselineChange = { trackBaseline = it },
            onDismiss = { if (!state.trackStarting) showTrackDialog = false },
            onConfirm = { viewModel.startTracking(trackLabel, trackBaseline) },
        )
    }
}

@Composable
private fun TitleBlock(state: DetailsUiState, onTrackClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.xs)) {
        Text(
            state.header,
            style = MaterialTheme.typography.displaySmall,
            color = palette.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Space.m))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Column(Modifier.weight(1f)) {
                LabelValueRow(
                    label = stringResource(R.string.details_type_label),
                    value = typeLabel(state.type, state.episodic),
                )
                LabelValueRow(
                    label = stringResource(R.string.details_year_label),
                    value = state.year?.toString() ?: "—",
                )
                LabelValueRow(
                    label = stringResource(R.string.details_language_label),
                    value = state.language?.takeIf { it.isNotBlank() }?.uppercase() ?: "—",
                )
            }
            Column(Modifier.weight(1f)) {
                LabelValueRow(
                    label = stringResource(R.string.details_service_label),
                    value = state.service.ifBlank { "—" },
                )
                LabelValueRow(
                    label = stringResource(R.string.details_id_label),
                    value = state.titleId.ifBlank { "—" },
                    mono = true,
                )
            }
        }

        if (state.titles.any { it.availability?.paid == true }) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.details_paid),
                style = MaterialTheme.typography.labelMedium,
                color = palette.warning,
            )
        }

        if (state.episodic) {
            Spacer(Modifier.height(Space.m))
            val label = when {
                state.tracked && state.unseenTracked > 0 ->
                    pluralStringResource(
                        R.plurals.details_tracked_new,
                        state.unseenTracked,
                        state.unseenTracked,
                    )
                state.tracked -> stringResource(R.string.details_tracked)
                else -> stringResource(R.string.details_track)
            }
            GlassButton(
                text = label,
                onClick = onTrackClick,
                icon = if (state.tracked) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                variant = ButtonVariant.SECONDARY,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.episodic && state.titles.isNotEmpty() && state.titles.none(::canSelectTitle)) {
            Spacer(Modifier.height(Space.xs))
            Text(
                stringResource(R.string.details_no_access),
                style = MaterialTheme.typography.bodySmall,
                color = palette.danger,
            )
        }
    }
}

@Composable
private fun HeroBlock(state: DetailsUiState) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter)
            .padding(top = Space.l),
    ) {
        if (!state.coverUrl.isNullOrBlank()) {
            CoverImage(
                url = state.coverUrl,
                modifier = Modifier.width(92.dp).height(138.dp),
                contentDescription = stringResource(R.string.details_cover_cd, state.header),
            )
            Spacer(Modifier.width(Space.m))
        }
        Column(Modifier.weight(1f)) {
            if (!state.description.isNullOrBlank()) {
                Text(
                    state.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = if (state.coverUrl.isNullOrBlank()) 10 else 9,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.episodeTracks.size > 1) {
                Spacer(Modifier.height(Space.xs))
                Text(
                    pluralStringResource(
                        R.plurals.details_tracks_for_episodes,
                        state.episodeTracks.size,
                        state.episodeTracks.size,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun EpisodesBlock(state: DetailsUiState, onOpenPicker: () -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.xl)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionOverline(stringResource(R.string.details_episodes))
                Spacer(Modifier.height(2.dp))
                Text(
                    pluralStringResource(
                        R.plurals.details_episodes_selected,
                        state.selected.size,
                        state.selected.size,
                        state.episodes.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Text(
                stringResource(R.string.details_change),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable(role = Role.Button, onClick = onOpenPicker)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(Space.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            val selected = state.selected.sorted()
            selected.take(10).forEach { code ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(Radius.xs))
                        .background(palette.raised)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        code,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = palette.textSecondary,
                    )
                }
            }
            if (selected.size > 10) {
                Text(
                    "+${selected.size - 10}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(top = 3.dp, start = 2.dp),
                )
            }
            if (selected.isEmpty()) {
                Text(
                    stringResource(R.string.details_no_episode_selected),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger,
                )
            } else if (selected.none { it in state.accessibleCodes }) {
                Text(
                    stringResource(R.string.details_picked_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger,
                )
            }
        }
        if (state.unseenTracked > 0) {
            Spacer(Modifier.height(Space.s))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.accent))
                Spacer(Modifier.width(6.dp))
                Text(
                    pluralStringResource(
                        R.plurals.details_tracked_new,
                        state.unseenTracked,
                        state.unseenTracked,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accent,
                )
            }
        }
        if (state.split) {
            Spacer(Modifier.height(Space.xs))
            Text(
                stringResource(R.string.details_split_hint),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
        }
    }
}

@Composable
private fun TracksBlock(state: DetailsUiState, onRefreshTracks: () -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.xl)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionOverline(stringResource(R.string.details_tracks), Modifier.weight(1f))
            if (state.selected.isNotEmpty() || !state.episodic) {
                Text(
                    stringResource(R.string.details_tracks_refresh),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.tracksLoading) palette.textTertiary else palette.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.xs))
                        .clickable(enabled = !state.tracksLoading, onClick = onRefreshTracks)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(Space.xs))
        when {
            state.tracksLoading -> TrackSummarySkeleton()
            state.tracksError != null -> ErrorState(
                error = state.tracksError,
                onRetry = onRefreshTracks,
            )
            state.trackSummary != null -> TrackSummaryList(state.trackSummary, state.episodeTracks.size)
            else -> Text(
                stringResource(R.string.details_tracks_none),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
        }
    }
}

@Composable
private fun TrackSummaryList(summary: TrackSummary, episodeCount: Int) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(palette.surface)
            .padding(Space.m),
    ) {
        val video = buildList {
            if (summary.heights.isNotEmpty()) add(summary.heights.joinToString(", ") { "${it}p" })
            addAll(summary.ranges)
            addAll(summary.videoCodecs)
        }
        DetailLine(stringResource(R.string.details_video), video.joinToString("   ·   "))

        val audio = buildList {
            add(
                pluralStringResource(
                    R.plurals.details_audio_langs,
                    summary.audioLanguages.size,
                    summary.audioLanguages.size,
                ),
            )
            addAll(summary.audioCodecs)
            if (summary.atmos) add("Atmos")
        }
        DetailLine(stringResource(R.string.details_audio), audio.joinToString("   ·   "))

        DetailLine(
            stringResource(R.string.details_subs),
            pluralStringResource(
                R.plurals.details_subs_langs,
                summary.subtitleLanguages.size,
                summary.subtitleLanguages.size,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            pluralStringResource(
                R.plurals.details_track_counts,
                summary.subtitleCount,
                summary.videoCount,
                summary.audioCount,
                summary.subtitleCount,
            ) + if (episodeCount > 1) {
            "   ·   " + pluralStringResource(
                R.plurals.details_tracks_for_episodes,
                episodeCount,
                episodeCount,
            )
        } else {
            ""
        },
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = palette.textTertiary,
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val palette = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
            modifier = Modifier.width(70.dp).padding(top = 1.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DownloadConfig(
    state: DetailsUiState,
    showAdvanced: Boolean,
    onToggleAdvanced: () -> Unit,
    onProfile: (String) -> Unit,
    onServiceValues: (kurumi.unshackle.domain.model.OptionValues) -> Unit,
    onAdvancedValues: (kurumi.unshackle.domain.model.OptionValues) -> Unit,
    onToggleQuality: (String) -> Unit,
    onToggleCodec: (String) -> Unit,
    onToggleRange: (String) -> Unit,
    onToggleAudio: (String) -> Unit,
    onToggleSubtitle: (String) -> Unit,
) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.xl)) {
        SectionOverline(stringResource(R.string.details_download))
        Spacer(Modifier.height(3.dp))
        Text(
            stringResource(R.string.details_download_hint),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
        )
        Spacer(Modifier.height(Space.m))

        val summary = state.trackSummary
        if (summary != null) {
            if (summary.heights.any { it > 0 }) {
                FilterGroup(
                    label = stringResource(R.string.details_quality),
                    hint = stringResource(R.string.details_quality_hint),
                    options = summary.heights.filter { it > 0 }
                        .map { it.toString() to "${it}p" },
                    selected = state.quality,
                    onToggle = onToggleQuality,
                )
            }
            FilterGroup(
                label = stringResource(R.string.details_vcodec),
                hint = stringResource(R.string.details_any),
                options = CODECS.map { it to it },
                selected = state.videoCodecs,
                onToggle = onToggleCodec,
            )
            FilterGroup(
                label = stringResource(R.string.details_range),
                hint = "SDR",
                options = RANGES.map { it to it },
                selected = state.ranges,
                onToggle = onToggleRange,
            )
            if (summary.audioLanguages.isNotEmpty()) {
                FilterGroup(
                    label = stringResource(R.string.details_audio_language),
                    hint = stringResource(R.string.details_original),
                    options = summary.audioLanguages.map { lang ->
                        lang to if (lang in summary.originalAudioLanguages) "$lang (original)" else lang
                    },
                    selected = state.audioLanguages,
                    onToggle = onToggleAudio,
                )
            }
            if (summary.subtitleLanguages.isNotEmpty()) {
                FilterGroup(
                    label = stringResource(R.string.details_subtitle_language),
                    hint = stringResource(R.string.details_all),
                    options = summary.subtitleLanguages.map { it to it },
                    selected = state.subtitleLanguages,
                    onToggle = onToggleSubtitle,
                )
            }
        }

        if (state.profilesLoaded && state.profiles.isNotEmpty()) {
            Spacer(Modifier.height(Space.xs))
            GlassSelectField(
                label = stringResource(R.string.search_profile),
                value = state.advancedValues.textValue("profile").takeIf { it.isNotBlank() },
                options = state.profiles.map { PickerOption(it, it) },
                onSelect = onProfile,
                placeholder = stringResource(R.string.search_profile_placeholder),
            )
            Spacer(Modifier.height(Space.m))
        }

        if (state.serviceOptions.isNotEmpty()) {
            SectionOverline(
                stringResource(
                    R.string.details_service_options,
                    state.serviceDef?.tag ?: state.service,
                ),
            )
            Spacer(Modifier.height(Space.s))
            OptionFields(
                fields = state.serviceOptions,
                values = state.serviceValues,
                onChange = onServiceValues,
            )
            Spacer(Modifier.height(Space.m))
        }

        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggleAdvanced)
                .padding(vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.details_advanced),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (showAdvanced) stringResource(R.string.details_advanced_hide)
                else stringResource(R.string.details_advanced_show),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                modifier = Modifier.padding(end = 6.dp),
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp).rotate(if (showAdvanced) 180f else 0f),
            )
        }
        AnimatedVisibility(
            visible = showAdvanced,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val advancedFields = if (state.profilesLoaded) {
                ADVANCED_FIELDS.filter { it.key != "profile" }
            } else {
                ADVANCED_FIELDS
            }
            AdvancedOptionGroups(
                fields = advancedFields,
                values = state.advancedValues,
                onChange = onAdvancedValues,
            )
        }
    }
}

@Composable
private fun FilterGroup(
    label: String,
    hint: String,
    options: List<Pair<String, String>>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    val palette = LocalPalette.current
    Column(Modifier.padding(bottom = Space.m)) {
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
            options.forEach { (value, text) ->
                GlassChip(
                    text = text,
                    selected = value in selected,
                    onClick = { onToggle(value) },
                )
            }
        }
    }
}

@Composable
private fun StartBar(state: DetailsUiState, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.lg)
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.m, vertical = Space.s),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f),
                )
                .clip(shape)
                .background(palette.surface.copy(alpha = 0.94f))
                .border(1.dp, palette.hairline, shape)
                .padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(start = 2.dp)) {
                Text(
                    stringResource(R.string.details_ready),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        state.header.ifBlank { stringResource(R.string.details_type_title) },
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (state.service.isNotBlank()) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(palette.textTertiary),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            state.service,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.width(Space.s))
            GlassButton(
                text = if (state.starting) stringResource(R.string.details_starting)
                else stringResource(R.string.details_start),
                icon = Icons.Rounded.Download,
                loading = state.starting,
                enabled = state.canStart,
                onClick = onStart,
            )
        }
    }
}

@Composable
private fun EpisodeSheet(
    state: DetailsUiState,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    GlassBottomSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.details_select_episodes),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Text(
                    pluralStringResource(
                        R.plurals.details_episodes_selected,
                        state.selected.size,
                        state.selected.size,
                        state.episodes.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            }
            Text(
                stringResource(R.string.details_done),
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(8.dp),
            )
        }
        Spacer(Modifier.height(Space.s))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            GlassChip(stringResource(R.string.details_select_all), false, onSelectAll)
            GlassChip(stringResource(R.string.details_clear_selection), false, onClear)
        }
        Spacer(Modifier.height(Space.xs))
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            items(state.episodes, key = { it.code }) { episode ->
                EpisodeRow(
                    episode = episode,
                    selected = episode.code in state.selected,
                    unseen = episode.code in state.unseenCodes,
                    onToggle = { onToggle(episode.code) },
                )
            }
        }
        Spacer(Modifier.height(Space.s))
        GlassButton(
            text = stringResource(R.string.details_done),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EpisodeRow(
    episode: EpisodeItemUi,
    selected: Boolean,
    unseen: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.xs))
            .clickable(enabled = episode.accessible, role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(19.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) palette.accent else Color.Transparent)
                .border(
                    1.dp,
                    if (selected) palette.accent else palette.hairlineStrong,
                    RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text(
                episode.code,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = if (episode.accessible) palette.textPrimary else palette.textTertiary,
            )
            if (episode.name.isNotBlank()) {
                Text(
                    episode.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!episode.accessible) {
            StatusBadge(stringResource(R.string.details_unavailable), Tone.RED)
        } else if (unseen) {
            StatusBadge(stringResource(R.string.details_new), Tone.ACCENT)
        }
    }
}

@Composable
private fun TrackDialog(
    state: DetailsUiState,
    label: String,
    baseline: Boolean,
    onLabelChange: (String) -> Unit,
    onBaselineChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalPalette.current
    GlassDialog(onDismiss = onDismiss, title = stringResource(R.string.details_track_dialog_title)) {
        Text(
            stringResource(R.string.details_track_dialog_body),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
        )
        Spacer(Modifier.height(Space.s))
        GlassTextField(
            value = label,
            onValueChange = onLabelChange,
            label = stringResource(R.string.details_track_label),
            singleLine = true,
        )
        Spacer(Modifier.height(Space.xs))
        GlassSwitchRow(
            title = stringResource(R.string.details_track_baseline),
            description = stringResource(R.string.details_track_baseline_desc),
            checked = baseline,
            onCheckedChange = onBaselineChange,
        )
        val error = state.trackError
        if (error != null) {
            Spacer(Modifier.height(Space.xs))
            Text(
                error.displayMessage(),
                style = MaterialTheme.typography.bodySmall,
                color = palette.danger,
            )
        }
        Spacer(Modifier.height(Space.l))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            GlassButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                variant = ButtonVariant.SECONDARY,
                enabled = !state.trackStarting,
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = stringResource(R.string.details_track_confirm),
                onClick = onConfirm,
                loading = state.trackStarting,
                enabled = label.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DetailsSkeleton() {
    val typography = MaterialTheme.typography
    Column {
        SkeletonText(typography.displaySmall, lines = 2, widths = listOf(0.75f, 0.42f))
        Spacer(Modifier.height(Space.m))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            Column(Modifier.weight(1f)) {
                repeat(3) {
                    ShimmerBox(Modifier.fillMaxWidth().height(Skeleton.typeRow))
                    Spacer(Modifier.height(Skeleton.typeRowGap))
                }
            }
            Column(Modifier.weight(1f)) {
                repeat(2) {
                    ShimmerBox(Modifier.fillMaxWidth().height(Skeleton.typeRow))
                    Spacer(Modifier.height(Skeleton.typeRowGap))
                }
            }
        }
        Spacer(Modifier.height(Space.m))
        ShimmerBox(
            Modifier.fillMaxWidth().height(Dims.button),
            RoundedCornerShape(percent = 50),
        )
        Spacer(Modifier.height(Space.l))
        Row(Modifier.fillMaxWidth()) {
            ShimmerBox(
                Modifier.width(92.dp).height(Dims.posterHeight),
                RoundedCornerShape(Radius.sm),
            )
            Spacer(Modifier.width(Space.m))
            Column(Modifier.weight(1f)) {
                SkeletonText(typography.bodyMedium, lines = 4, widths = listOf(1f, 1f, 1f, 0.7f))
            }
        }
        Spacer(Modifier.height(Space.xl))
        SkeletonText(typography.labelMedium)
        Spacer(Modifier.height(2.dp))
        SkeletonText(typography.bodySmall, widths = listOf(0.5f))
        Spacer(Modifier.height(Space.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(46.dp, 40.dp, 52.dp, 44.dp).forEach { width ->
                ShimmerBox(
                    Modifier.width(width).height(21.dp),
                    RoundedCornerShape(Radius.xs),
                )
            }
        }
        Spacer(Modifier.height(Space.xl))
        SkeletonText(typography.labelMedium)
        Spacer(Modifier.height(Space.xs))
        TrackSummarySkeleton()
        Spacer(Modifier.height(Space.xl))
        SkeletonText(typography.labelMedium)
        Spacer(Modifier.height(3.dp))
        SkeletonText(typography.labelSmall, widths = listOf(0.6f))
        Spacer(Modifier.height(Space.m))
        repeat(Skeleton.sample) {
            SkeletonText(typography.labelSmall, widths = listOf(0.28f))
            Spacer(Modifier.height(Skeleton.chipGap))
            Row(horizontalArrangement = Arrangement.spacedBy(Skeleton.chipGap)) {
                listOf(62.dp, 48.dp, 74.dp, 56.dp).forEach { width ->
                    ShimmerBox(
                        Modifier.width(width).height(Dims.chip),
                        RoundedCornerShape(percent = 50),
                    )
                }
            }
            Spacer(Modifier.height(Space.m))
        }
    }
}

@Composable
private fun typeLabel(type: String, episodic: Boolean): String {
    if (episodic) return stringResource(R.string.details_type_series)
    return when (type.lowercase()) {
        "movie" -> stringResource(R.string.details_type_movie)
        "episode" -> stringResource(R.string.details_type_episode)
        "track", "song" -> stringResource(R.string.details_type_track)
        "album" -> stringResource(R.string.details_type_album)
        else -> type.ifBlank { stringResource(R.string.details_type_title) }
    }
}

@Composable
private fun TrackSummarySkeleton() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(LocalPalette.current.surface)
            .padding(Space.m),
    ) {
        repeat(Skeleton.sample) { index ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                ShimmerBox(Modifier.width(70.dp).height(Skeleton.body))
                Spacer(Modifier.width(Space.m))
                SkeletonText(
                    MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    widths = listOf(0.9f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.58f))
    }
}
