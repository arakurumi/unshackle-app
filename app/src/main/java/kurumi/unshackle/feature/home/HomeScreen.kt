package kurumi.unshackle.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.ArtworkBackdrop
import kurumi.unshackle.core.designsystem.CoverImage
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.LocalReduceMotion
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.common.formatDurationMinutes
import kurumi.unshackle.core.designsystem.rememberBlurredArtwork
import kurumi.unshackle.domain.model.DiscoverTitle
import kurumi.unshackle.domain.model.StreamingChart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private val PosterWidth = 112.dp
private val ChartPosterHeight = 58.dp

private val HeroHeight = 492.dp
private val HeroDotsBottom = 22.dp
private val HeroContentBottom = 58.dp

@Composable
fun HomeScreen(
    onOpenDiscoverSearch: () -> Unit,
    onOpenDiscoverTitle: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { viewModel.onScreenVisible() }

    val pager = rememberPagerState(pageCount = { state.hero.size })
    val active = state.hero.getOrNull(pager.currentPage)
    val artwork = rememberBlurredArtwork(active?.backdropUrl ?: active?.posterUrl)

    Box(Modifier.fillMaxSize()) {
        ArtworkBackdrop(artwork)

        val emptyError = state.discoveryError?.takeIf { state.hero.isEmpty() }
        if (emptyError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Space.gutter)
                    .padding(bottom = Dims.navBar + Space.xl),
                contentAlignment = Alignment.Center,
            ) {
                ErrorCentered(error = emptyError, onRetry = viewModel::refresh)
            }
            return@Box
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Dims.navBar + Space.huge),
        ) {
            item(key = "hero") {
                HeroCarousel(
                    pager = pager,
                    items = state.hero,
                    loading = state.discoveryLoading,
                    onOpen = onOpenDiscoverTitle,
                )
            }

            item(key = "discover-search") {
                Column(
                    Modifier
                        .padding(horizontal = Space.gutter)
                        .padding(top = Space.xl),
                ) {
                    HomeSearchEntry(
                        onClick = onOpenDiscoverSearch,
                        loading = state.discoveryLoading,
                    )
                }
            }

            item(key = "trending-movies") {
                PosterSection(
                    title = stringResource(R.string.home_section_trending_movies),
                    items = state.trendingMovies,
                    loading = state.discoveryLoading,
                    onOpen = onOpenDiscoverTitle,
                )
            }
            item(key = "trending-series") {
                PosterSection(
                    title = stringResource(R.string.home_section_trending_series),
                    items = state.trendingSeries,
                    loading = state.discoveryLoading,
                    onOpen = onOpenDiscoverTitle,
                )
            }
            item(key = "streaming-charts") {
                StreamingChartsSection(
                    charts = state.charts,
                    loading = state.discoveryLoading,
                    onOpen = onOpenDiscoverTitle,
                )
            }
        }
    }
}

@Composable
private fun HomeSearchEntry(onClick: () -> Unit, loading: Boolean) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.sm)
    if (loading) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dims.field)
                .clip(shape)
                .background(palette.raised)
                .padding(horizontal = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShimmerBox(Modifier.size(18.dp), CircleShape)
            Spacer(Modifier.width(10.dp))
            SkeletonText(
                MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(0.62f),
            )
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dims.field)
            .clip(shape)
            .background(palette.raised)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = palette.textTertiary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.home_discover_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroCarousel(
    pager: PagerState,
    items: List<DiscoverTitle>,
    loading: Boolean,
    onOpen: (String) -> Unit,
) {
    when {
        items.isEmpty() && loading -> HeroSkeleton()
        items.isEmpty() -> HeroPlaceholder(stringResource(R.string.home_discovery_empty))
        else -> {
            val reduceMotion = LocalReduceMotion.current
            LaunchedEffect(pager, items.size, reduceMotion) {
                if (reduceMotion || items.size < 2) return@LaunchedEffect
                while (true) {
                    delay(HERO_INTERVAL_MS)
                    val next = (pager.currentPage + 1) % items.size
                    try {
                        pager.animateScrollToPage(next)
                    } catch (_: CancellationException) {
                        // A manual swipe superseded the auto-advance.
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(HeroHeight),
            ) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    pageSpacing = 0.dp,
                ) { page ->
                    items.getOrNull(page)?.let { HeroSlide(item = it, onOpen = onOpen) }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = HeroDotsBottom),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.indices.forEach { index ->
                        HeroDot(active = index == pager.currentPage)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroDot(active: Boolean) {
    Box(
        Modifier
            .height(8.dp)
            .width(if (active) 32.dp else 8.dp)
            .clip(CircleShape)
            .background(
                if (active) Color.White else Color.White.copy(alpha = 0.35f),
            ),
    )
}

@Composable
private fun HeroPlaceholder(message: String) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(HeroHeight),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textTertiary,
        )
    }
}

@Composable
private fun HeroSlide(item: DiscoverTitle, onOpen: (String) -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .clickable(role = Role.Button) { onOpen(item.id) },
    ) {
        CoverImage(
            url = item.backdropUrl ?: item.posterUrl,
            modifier = Modifier.fillMaxSize(),
            contentDescription = item.title,
            shape = RectangleShape,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.28f to Color.Transparent,
                        0.44f to palette.canvas.copy(alpha = 0.10f),
                        0.58f to palette.canvas.copy(alpha = 0.26f),
                        0.70f to palette.canvas.copy(alpha = 0.44f),
                        0.82f to palette.canvas.copy(alpha = 0.64f),
                        0.92f to palette.canvas.copy(alpha = 0.84f),
                        1f to palette.canvas,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = Space.xl)
                .padding(bottom = HeroContentBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                item.title,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Space.s))
            HeroMetaRow(item)
            Spacer(Modifier.height(Space.l))
            Surface(
                onClick = { onOpen(item.id) },
                shape = RoundedCornerShape(40.dp),
                color = LocalPalette.current.textPrimary,
                contentColor = LocalPalette.current.canvas,
            ) {
                Text(
                    stringResource(R.string.home_view_details),
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HeroMetaRow(item: DiscoverTitle) {
    val typeLabel = stringResource(
        if (item.isSeries) R.string.home_hero_series else R.string.home_hero_movie,
    )
    val runtime = item.runtime?.takeIf { it > 0 }
        ?.let(::formatDurationMinutes)
    val parts = buildList {
        add(typeLabel)
        item.genres.firstOrNull()?.let(::add)
        runtime?.let(::add)
        item.year?.let { add(it.toString()) }
    }
    Text(
        parts.joinToString("  ·  "),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun StreamingChartsSection(
    charts: List<StreamingChart>,
    loading: Boolean,
    onOpen: (String) -> Unit,
) {
    val palette = LocalPalette.current
    if (charts.isEmpty() && !loading) return
    val pager = rememberPagerState(pageCount = { charts.size.coerceAtLeast(1) })
    Column(Modifier.padding(top = Space.xl)) {
        if (charts.isEmpty()) {
            SkeletonText(
                MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = Space.gutter),
                widths = listOf(0.36f),
            )
        } else {
            Text(
                stringResource(R.string.home_section_charts),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = Space.gutter),
            )
        }
        Spacer(Modifier.height(Space.s))
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = Space.gutter),
            pageSpacing = Space.s,
        ) { page ->
            val chart = charts.getOrNull(page)
            Column(Modifier.fillMaxWidth()) {
                PlatformHeader(
                    name = chart?.packageName,
                    icon = chart?.packageIcon,
                )
                Spacer(Modifier.height(Space.s))
                if (chart == null) {
                    ChartRowSkeleton()
                } else {
                    chart.titles.forEachIndexed { index, item ->
                        ChartTitleCard(item = item, onOpen = onOpen)
                        if (index != chart.titles.lastIndex) {
                            Spacer(Modifier.height(Space.xs))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformHeader(name: String?, icon: String?) {
    val palette = LocalPalette.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon == null) {
            ShimmerBox(Modifier.size(20.dp), RoundedCornerShape(5.dp))
            Spacer(Modifier.width(Space.xs))
        } else {
            CoverImage(
                url = icon,
                modifier = Modifier.size(20.dp),
                shape = RoundedCornerShape(5.dp),
            )
            Spacer(Modifier.width(Space.xs))
        }
        if (name == null) {
            SkeletonText(MaterialTheme.typography.titleMedium, widths = listOf(0.35f))
        } else {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChartTitleCard(
    item: DiscoverTitle,
    onOpen: (String) -> Unit,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.sm)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.raised)
            .clickable(role = Role.Button) { onOpen(item.id) }
            .padding(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverImage(
            url = item.posterUrl,
            modifier = Modifier.height(ChartPosterHeight).aspectRatio(2f / 3f),
            contentDescription = item.title,
            shape = RoundedCornerShape(Radius.xs),
        )
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                item.year?.toString().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ChartRowSkeleton() {
    Column(Modifier.fillMaxWidth()) {
        repeat(3) { index ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(LocalPalette.current.raised)
                    .padding(Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShimmerBox(
                    Modifier.height(ChartPosterHeight).aspectRatio(2f / 3f),
                    RoundedCornerShape(Radius.xs),
                )
                Spacer(Modifier.width(Space.s))
                Column(Modifier.weight(1f)) {
                    SkeletonText(MaterialTheme.typography.bodyMedium, widths = listOf(0.6f))
                    Spacer(Modifier.height(2.dp))
                    SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.18f))
                }
            }
            if (index != 2) Spacer(Modifier.height(Space.xs))
        }
    }
}

@Composable
private fun PosterSection(
    title: String,
    items: List<DiscoverTitle>,
    loading: Boolean,
    onOpen: (String) -> Unit,
) {
    if (items.isEmpty() && !loading) return
    Column(Modifier.padding(top = Space.xl)) {
        if (items.isEmpty()) {
            SkeletonText(
                MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = Space.gutter),
                widths = listOf(0.36f),
            )
        } else {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = LocalPalette.current.textPrimary,
                modifier = Modifier.padding(horizontal = Space.gutter),
            )
        }
        Spacer(Modifier.height(Space.s))
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.gutter),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (items.isEmpty()) {
                items(Skeleton.posterCards) { PosterSkeleton() }
            } else {
                items(items, key = { it.id }) { item ->
                    PosterCard(
                        item = item,
                        onOpen = onOpen,
                        modifier = Modifier.width(PosterWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCard(
    item: DiscoverTitle,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Column(
        modifier.clickable(role = Role.Button) { onOpen(item.id) },
    ) {
        CoverImage(
            url = item.posterUrl,
            modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            contentDescription = item.title,
            shape = RoundedCornerShape(Radius.sm),
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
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
private fun PosterSkeleton() {
    Column(Modifier.width(PosterWidth)) {
        ShimmerBox(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f),
            RoundedCornerShape(Radius.sm),
        )
        Spacer(Modifier.height(Space.xs))
        SkeletonText(MaterialTheme.typography.bodySmall, widths = listOf(0.9f))
        Spacer(Modifier.height(2.dp))
        SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.45f))
    }
}

@Composable
private fun HeroSkeleton() {
    val palette = LocalPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(HeroHeight),
    ) {
        ShimmerBox(Modifier.fillMaxSize(), RectangleShape)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.28f to Color.Transparent,
                        0.44f to palette.canvas.copy(alpha = 0.10f),
                        0.58f to palette.canvas.copy(alpha = 0.26f),
                        0.70f to palette.canvas.copy(alpha = 0.44f),
                        0.82f to palette.canvas.copy(alpha = 0.64f),
                        0.92f to palette.canvas.copy(alpha = 0.84f),
                        1f to palette.canvas,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = Space.xl)
                .padding(bottom = HeroContentBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SkeletonText(
                MaterialTheme.typography.displaySmall,
                modifier = Modifier.fillMaxWidth(0.78f),
            )
            Spacer(Modifier.height(Space.s))
            SkeletonText(
                MaterialTheme.typography.labelLarge,
                modifier = Modifier.width(190.dp),
            )
            Spacer(Modifier.height(Space.l))
            ShimmerBox(Modifier.width(148.dp).height(46.dp), RoundedCornerShape(40.dp))
        }
    }
}

private const val HERO_INTERVAL_MS = 6500L
