package kurumi.unshackle.feature.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.CoverImage
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassSearchBar
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.TopBar
import kurumi.unshackle.domain.model.DiscoverTitle

@Composable
fun DiscoverSearchScreen(
    onBack: () -> Unit,
    onOpenTitle: (String) -> Unit,
    viewModel: DiscoverSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(R.string.discover_search_title),
            onBack = onBack,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.gutter)
                .padding(top = Space.xs, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassSearchBar(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = stringResource(R.string.discover_search_placeholder),
                modifier = Modifier.weight(1f),
                onSearch = viewModel::search,
            )
            Spacer(Modifier.width(Space.xs))
            GlassButton(
                text = stringResource(R.string.discover_search_action),
                icon = Icons.Rounded.Search,
                onClick = viewModel::search,
                enabled = state.query.isNotBlank() && !state.searching,
                loading = state.searching,
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val error = state.error
            val results = state.results
            when {
                state.searching -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(
                        start = Space.gutter,
                        end = Space.gutter,
                        top = Space.s,
                        bottom = Space.xxl,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    items(Skeleton.gridCards, key = { "skeleton-$it" }) { DiscoverCardSkeleton() }
                }
                error != null -> ErrorCentered(
                    error = error,
                    onRetry = viewModel::retry,
                    modifier = Modifier.padding(Space.gutter),
                )
                results == null -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.discover_search_title),
                        description = stringResource(R.string.discover_search_subtitle),
                        icon = Icons.Rounded.Search,
                    )
                }
                results.isEmpty() -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.discover_search_empty_title),
                        description = stringResource(R.string.discover_search_empty_body),
                        icon = Icons.Rounded.Search,
                    )
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize().imePadding(),
                    contentPadding = PaddingValues(
                        start = Space.gutter,
                        end = Space.gutter,
                        top = Space.s,
                        bottom = Space.xxl,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    items(results, key = { it.id }) { item ->
                        DiscoverGridCard(item = item, onOpen = onOpenTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverGridCard(item: DiscoverTitle, onOpen: (String) -> Unit) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .clickable(role = androidx.compose.ui.semantics.Role.Button) { onOpen(item.id) },
    ) {
        CoverImage(
            url = item.posterUrl,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            contentDescription = item.title,
            shape = RoundedCornerShape(Radius.sm),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            item.year?.toString() ?: item.genres.firstOrNull().orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DiscoverCardSkeleton() {
    Column {
        ShimmerBox(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            RoundedCornerShape(Radius.sm),
        )
        Spacer(Modifier.height(6.dp))
        SkeletonText(MaterialTheme.typography.bodySmall, widths = listOf(0.92f))
        SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.42f))
    }
}
