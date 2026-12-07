package kurumi.unshackle.feature.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.navigationBarContentPadding
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassBottomSheet
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassSearchBar
import kurumi.unshackle.core.designsystem.GlassSelectField
import kurumi.unshackle.core.designsystem.GlassSwitchRow
import kurumi.unshackle.core.designsystem.GlassTextField
import kurumi.unshackle.core.designsystem.GroupSurface
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.InsetHairline
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.PickerOption
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.SectionHeader
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.domain.model.SearchEntry
import kurumi.unshackle.domain.model.SearchResult
import kurumi.unshackle.domain.model.Tone

@Composable
fun SearchScreen(
    onOpenDetails: (service: String, titleId: String, profile: String?, proxy: String?, noProxy: Boolean) -> Unit,
    initialService: String? = null,
    initialQuery: String? = null,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var optionsOpen by rememberSaveable { mutableStateOf(value = false) }
    var serviceOpen by rememberSaveable { mutableStateOf(value = false) }
    val palette = LocalPalette.current

    LaunchedEffect(Unit) { viewModel.applyRoute(initialService, initialQuery) }

    Column(Modifier.fillMaxSize()) {
        StandardPageHeader(title = stringResource(R.string.search_title))

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.gutter)
                .padding(top = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassSearchBar(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = stringResource(R.string.search_query_placeholder),
                modifier = Modifier.weight(1f),
                onSearch = viewModel::search,
            )
            Spacer(Modifier.width(Space.xs))
            ServicePicker(
                current = state.service,
                enabled = state.services.isNotEmpty(),
                onClick = { serviceOpen = true },
                modifier = Modifier.height(Dims.field),
            )
        }

        Column(Modifier.padding(horizontal = Space.gutter).padding(top = Space.s)) {
            GroupSurface {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { optionsOpen = !optionsOpen }
                        .height(Dims.row)
                        .padding(horizontal = Space.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(Space.s))
                    Text(
                        stringResource(R.string.search_options),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    val active = listOfNotNull(
                        state.profile.takeIf { it.isNotBlank() },
                        state.proxy.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (active.isNotBlank() && !optionsOpen) {
                        Text(
                            active,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(110.dp),
                        )
                        Spacer(Modifier.width(Space.xs))
                    }
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(
                            if (optionsOpen) R.string.action_close else R.string.action_open,
                        ),
                        tint = palette.textTertiary,
                        modifier = Modifier.size(18.dp).rotate(if (optionsOpen) 180f else 0f),
                    )
                }
                AnimatedVisibility(
                    visible = optionsOpen,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column {
                        InsetHairline()
                        Column(Modifier.padding(Space.m)) {
                            if (state.profileOptions.isNotEmpty()) {
                                GlassSelectField(
                                    label = stringResource(R.string.search_profile),
                                    value = state.profile.takeIf { it.isNotBlank() },
                                    options = state.profileOptions.map { PickerOption(it, it) },
                                    onSelect = viewModel::selectProfile,
                                    placeholder = stringResource(R.string.search_profile_placeholder),
                                )
                                Spacer(Modifier.height(Space.s))
                            }
                            GlassTextField(
                                value = state.proxy,
                                onValueChange = viewModel::setProxy,
                                label = stringResource(R.string.search_proxy),
                                placeholder = "http://proxy:8080 / US",
                                enabled = !state.noProxy,
                                trailing = if (state.proxy.isNotEmpty() && !state.noProxy) {
                                    {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.action_clear),
                                            tint = palette.textTertiary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable(role = Role.Button) {
                                                    viewModel.setProxy("")
                                                },
                                        )
                                    }
                                } else null,
                                supportingText = state.selectedService?.geofence
                                    ?.takeIf { it.isNotEmpty() }
                                    ?.let {
                                        stringResource(
                                            R.string.search_proxy_geofence,
                                            it.joinToString(", "),
                                        )
                                    },
                            )
                            Spacer(Modifier.height(4.dp))
                            GlassSwitchRow(
                                title = stringResource(R.string.search_no_proxy),
                                description = stringResource(R.string.search_no_proxy_desc),
                                checked = state.noProxy,
                                onCheckedChange = viewModel::setNoProxy,
                            )
                        }
                    }
                }
            }
            if (state.selectedService?.hasSearch == false) {
                Spacer(Modifier.height(Space.xs))
                Text(
                    stringResource(R.string.search_no_search_support),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.gutter)
                .padding(top = Space.m),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            GlassButton(
                text = if (state.searching) stringResource(R.string.search_action_searching)
                else stringResource(R.string.search_action),
                icon = Icons.Rounded.Search,
                onClick = viewModel::search,
                enabled = state.query.isNotBlank() && state.canSearch && !state.loading,
                loading = state.searching,
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = stringResource(R.string.search_open),
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                variant = ButtonVariant.SECONDARY,
                onClick = {
                    if (state.query.isNotBlank()) {
                        onOpenDetails(
                            state.service,
                            state.query.trim(),
                            state.profile.takeIf { it.isNotBlank() },
                            state.proxy.trim().takeIf { it.isNotBlank() },
                            state.noProxy,
                        )
                    }
                },
                enabled = state.query.isNotBlank() && state.service.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }

        Hairline(Modifier.padding(top = Space.l))

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(navigationBarContentPadding()),
        ) {
            val error = state.searchError ?: state.servicesError
            val results = state.results
            val listPadding = PaddingValues(top = Space.xs)
            when {
                state.searching -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = listPadding,
                ) {
                    items(Skeleton.sample, key = { "loading-$it" }) { SearchResultSkeleton() }
                }

                error != null -> ErrorCentered(
                    error = error,
                    onRetry = if (state.searchError != null) viewModel::search else viewModel::loadServices,
                )

                results?.isEmpty() == true -> EmptyState(
                    title = stringResource(R.string.search_empty_title),
                    description = stringResource(R.string.search_empty_body),
                    icon = Icons.Rounded.Search,
                    modifier = Modifier.align(Alignment.Center),
                )

                results != null -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = listPadding,
                ) {
                    item(key = "results-header") {
                        SectionHeader(
                            title = stringResource(R.string.search_results),
                            subtitle = pluralStringResource(
                                R.plurals.search_results_count,
                                results.size,
                                results.size,
                            ),
                            modifier = Modifier.padding(
                                start = Space.gutter,
                                end = Space.gutter,
                                top = Space.xs,
                                bottom = Space.xs,
                            ),
                        )
                    }
                    items(results, key = { it.id }) { result ->
                        SearchResultRow(
                            result = result,
                            onClick = {
                                val profile = state.profile.takeIf { it.isNotBlank() }
                                val proxy = state.proxy.trim().takeIf { it.isNotBlank() }
                                onOpenDetails(
                                    state.service,
                                    result.id,
                                    profile,
                                    proxy,
                                    state.noProxy,
                                )
                            },
                        )
                    }
                }

                state.history.isNotEmpty() -> LazyColumn(
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = listPadding,
                ) {
                    item(key = "history-header") {
                        SectionHeader(
                            title = stringResource(R.string.search_history),
                            actionLabel = stringResource(R.string.search_history_clear),
                            onAction = viewModel::clearHistory,
                            modifier = Modifier.padding(
                                start = Space.gutter,
                                end = Space.gutter,
                                top = Space.xs,
                                bottom = Space.xs,
                            ),
                        )
                    }
                    items(state.history, key = { "${it.service}:${it.query}" }) { entry ->
                        HistoryRow(entry = entry, onClick = { viewModel.applyHistory(entry) })
                    }
                }

                else -> EmptyState(
                    title = stringResource(R.string.search_hint_title),
                    description = stringResource(R.string.search_hint_body),
                    icon = Icons.Rounded.Search,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }

    if (serviceOpen) {
        ServiceSheet(
            services = state.services.map { it.tag },
            selected = state.service,
            onSelect = {
                viewModel.selectService(it)
                serviceOpen = false
            },
            onDismiss = { serviceOpen = false },
        )
    }
}


@Composable
private fun ServicePicker(
    current: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val textStyle = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val slotWidth = remember(measurer, density, textStyle) {
        with(density) { measurer.measure("HMAX", textStyle).size.width.toDp() }
    }
    Row(
        modifier
            .height(Dims.row)
            .width(slotWidth + (Space.s * 2))
            .clip(RoundedCornerShape(Radius.sm))
            .background(palette.raised)
            .clickable(enabled = enabled, role = Role.DropdownList, onClick = onClick)
            .padding(horizontal = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            current.ifBlank { "—" },
            style = textStyle,
            color = if (enabled) palette.textPrimary else palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(slotWidth),
        )
    }
}

@Composable
private fun ServiceSheet(
    services: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPalette.current
    GlassBottomSheet(onDismiss = onDismiss) {
        Text(
            stringResource(R.string.search_services_label_count, services.size),
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
            modifier = Modifier.padding(bottom = Space.s),
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
        ) {
            items(services, key = { it }) { tag ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(role = Role.Button) { onSelect(tag) }
                        .heightIn(min = Dims.row)
                        .padding(horizontal = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (tag == selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.xs))
    }
}

@Composable
private fun HistoryRow(entry: SearchEntry, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.gutter, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.History,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text(
                entry.query,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.service.isNotBlank()) {
                Text(
                    entry.service,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SearchResultRow(result: SearchResult, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Column(Modifier.fillMaxWidth()) {
        Hairline(Modifier.padding(horizontal = Space.gutter))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = Space.gutter, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        result.title.ifBlank { result.id },
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!result.label.isNullOrBlank()) {
                        Spacer(Modifier.width(Space.xs))
                        StatusBadge(result.label, Tone.ACCENT)
                    }
                }
                if (!result.description.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        result.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Space.s))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SearchResultSkeleton() {
    Column(Modifier.fillMaxWidth()) {
        Hairline(Modifier.padding(horizontal = Space.gutter))
        Column(Modifier.padding(horizontal = Space.gutter, vertical = Space.s)) {
            SkeletonText(MaterialTheme.typography.titleSmall, widths = listOf(0.55f))
            Spacer(Modifier.height(2.dp))
            SkeletonText(MaterialTheme.typography.bodySmall, lines = 2, widths = listOf(0.85f, 0.38f))
        }
    }
}
