package kurumi.unshackle.feature.discover

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kurumi.unshackle.R
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.formatDurationMinutes
import kurumi.unshackle.core.designsystem.CoverImage
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.ErrorState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassBottomSheet
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.GroupSurface
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.data.repository.DiscoveryRepository
import kurumi.unshackle.core.designsystem.InsetHairline
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.SectionOverline
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StatusBadge
import kurumi.unshackle.domain.model.DiscoverOffer
import kurumi.unshackle.domain.model.Tone
import kurumi.unshackle.domain.model.DiscoverTitle
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DiscoverTitleScreen(
    onBack: () -> Unit,
    onSearchOnUnshackle: (String) -> Unit,
    viewModel: DiscoverTitleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val detail = state.detail

    Column(Modifier.fillMaxSize()) {
        when {
            detail == null && !state.loading -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                ErrorCentered(
                    error = state.error ?: AppError.Unknown(),
                    onRetry = viewModel::retry,
                )
            }
            detail == null -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                DiscoverTitleSkeleton()
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                item(key = "backdrop") {
                    HeroBackdrop(url = detail.title.backdropUrl ?: detail.title.posterUrl)
                }
                item(key = "info") {
                    TitleInfo(
                        title = detail.title,
                        onSearchOnUnshackle = onSearchOnUnshackle,
                        onBack = onBack,
                    )
                }
                item(key = "offers") {
                    OffersBlock(
                        offers = detail.offers,
                        loading = state.offersLoading,
                        watchHeader = {
                            WatchRegionHeader(
                                region = state.region,
                                loading = state.offersLoading,
                                onSelectRegion = viewModel::setRegion,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBackdrop(url: String?) {
    val palette = LocalPalette.current
    Box(Modifier.fillMaxWidth().height(300.dp)) {
        CoverImage(
            url = url,
            modifier = Modifier.fillMaxSize(),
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
    }
}

@Composable
private fun TitleInfo(
    title: DiscoverTitle,
    onSearchOnUnshackle: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalPalette.current
    val runtime = title.runtime?.takeIf { it > 0 }
        ?.let(::formatDurationMinutes)
    val typeLabel = stringResource(
        if (title.isSeries) R.string.home_hero_series else R.string.home_hero_movie,
    )
    val meta = listOfNotNull(typeLabel, runtime, title.year?.toString()).joinToString(" · ")

    Column(Modifier.padding(horizontal = Space.gutter)) {
        Text(
            title.title,
            style = MaterialTheme.typography.displaySmall,
            color = palette.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(meta, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        if (title.genres.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(
                title.genres.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
        }
        Spacer(Modifier.height(Space.l))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton(
                text = stringResource(R.string.discover_title_search_unshackle),
                icon = Icons.Rounded.Search,
                onClick = { onSearchOnUnshackle(title.title) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Space.xs))
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.size(Dims.button),
            )
        }
        title.synopsis?.let { synopsis ->
            Spacer(Modifier.height(Space.xl))
            SectionOverline(stringResource(R.string.discover_title_synopsis))
            Spacer(Modifier.height(Space.xs))
            Text(
                synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        if (title.productionCountries.isNotEmpty()) {
            Spacer(Modifier.height(Space.xl))
            SectionOverline(stringResource(R.string.discover_title_production_country))
            Spacer(Modifier.height(Space.xs))
            Text(
                title.productionCountries.map(::countryName).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
        Spacer(Modifier.height(Space.xl))
    }
}

private fun countryName(code: String): String {
    val country = runCatching { Locale.Builder().setRegion(code).build() }.getOrNull() ?: return code
    val system = country.getDisplayCountry()
    if (system.isNotBlank() && system != code) return system
    return country.getDisplayCountry(Locale.ENGLISH).ifBlank { code }
}

@Composable
private fun OffersBlock(
    offers: List<DiscoverOffer>,
    loading: Boolean,
    watchHeader: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    Column(Modifier.padding(horizontal = Space.gutter)) {
        watchHeader()
        Spacer(Modifier.height(Space.xs))
        when {
            loading -> GroupSurface {
                repeat(Skeleton.sample) { index ->
                    if (index > 0) InsetHairline(leading = 64.dp)
                    OfferRowSkeleton()
                }
            }
            offers.isEmpty() -> Text(
                stringResource(R.string.discover_title_no_offers),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
            else -> GroupSurface {
                offers.sortedBy { it.packageName.lowercase() }.forEachIndexed { index, offer ->
                    if (index > 0) InsetHairline()
                    OfferRow(offer = offer)
                }
            }
        }
        Spacer(Modifier.height(Space.xl))
    }
}

@Composable
private fun WatchRegionHeader(
    region: String,
    loading: Boolean,
    onSelectRegion: (String) -> Unit,
) {
    val palette = LocalPalette.current
    var open by rememberSaveable { mutableStateOf(false) }
    val label = DiscoverRegions.firstOrNull { it.first == region }?.second ?: region

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.discover_title_watch),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Space.s))
        if (loading) {
            ShimmerBox(
                Modifier.width(REGION_CHIP_WIDTH).height(Dims.chip),
                RoundedCornerShape(percent = 50),
            )
        } else {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(palette.raised)
                    .border(1.dp, palette.hairline, RoundedCornerShape(percent = 50))
                    .clickable(role = Role.DropdownList) { open = true }
                    .heightIn(min = Dims.chip)
                    .padding(horizontal = Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 132.dp),
                )
                Icon(
                    Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = palette.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (open) {
        GlassBottomSheet(onDismiss = { open = false }) {
            Text(
                stringResource(R.string.discover_region_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(bottom = Space.xs),
            )
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(DiscoverRegions, key = { it.first }) { pair ->
                    val code = pair.first
                    val name = pair.second
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.sm))
                            .clickable(role = Role.Button) {
                                onSelectRegion(code)
                                open = false
                            }
                            .padding(horizontal = Space.s, vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (code == region) palette.accent else palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            code,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                            ),
                            color = palette.textTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferRow(offer: DiscoverOffer) {
    val palette = LocalPalette.current
    var expanded by rememberSaveable(offer.packageId) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { expanded = !expanded },
    ) {
        Row(
            Modifier.padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = offer.iconUrl
            if (icon != null) {
                AsyncImage(
                    model = icon,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(palette.raised))
            }
            Spacer(Modifier.width(Space.s))
            Column(Modifier.weight(1f)) {
                Text(
                    offer.packageName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    offerDetailLine(offer),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            OfferDetails(offer = offer)
        }
        Hairline(Modifier.padding(horizontal = Space.m))
    }
}

@Composable
private fun OfferDetails(offer: DiscoverOffer) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    var copied by remember(offer.url) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1200)
            copied = false
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Hairline(Modifier.padding(horizontal = Space.m))
        Column(Modifier.padding(horizontal = Space.m).padding(top = Space.s)) {
            OfferDetailRow(
                label = stringResource(R.string.discover_offer_video_quality),
                values = DiscoveryRepository.sortVideoQualities(offer.videoQualities),
            )
            OfferDetailRow(
                label = stringResource(R.string.discover_offer_audio_quality),
                values = offer.audioQualities,
            )
            OfferDetailRow(
                label = stringResource(R.string.discover_offer_audio_languages),
                values = offer.audioLanguages.map(::languageName).sorted(),
            )
            OfferDetailRow(
                label = stringResource(R.string.discover_offer_subtitle_languages),
                values = offer.subtitleLanguages.map(::languageName).sorted(),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.m, vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OfferActionButton(
                text = stringResource(
                    if (copied) R.string.action_copied else R.string.discover_offer_copy_link,
                ),
                icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                container = if (palette.isDark) palette.raised else palette.elevated,
                contentColor = if (copied) palette.success else palette.textPrimary,
                onClick = {
                    context.copyToClipboard(offer.url, offer.packageName)
                    copied = true
                },
                modifier = Modifier.weight(1f),
            )
            OfferActionButton(
                text = stringResource(R.string.discover_offer_open),
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                container = palette.accent,
                contentColor = palette.onAccent,
                onClick = { openUrl(context, offer.url) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OfferActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .background(container)
            .border(1.dp, LocalPalette.current.hairlineStrong, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.s),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfferDetailRow(label: String, values: List<String>) {
    val cleaned = values.map(String::trim).filter(String::isNotEmpty).distinct()
    if (cleaned.isEmpty()) return
    val palette = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textTertiary,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            cleaned.forEach { value ->
                StatusBadge(text = value, tone = Tone.NEUTRAL)
            }
        }
    }
}

private fun offerDetailLine(offer: DiscoverOffer): String = buildList {
    addAll(offer.monetization.map { monetizationLabelValue(it) })
    offer.price?.let(::add)
}.joinToString(" · ")

private fun monetizationLabelValue(value: String): String = when (value) {
    "FLATRATE" -> "Subscription"
    "FREE" -> "Free"
    "ADS" -> "Ads"
    "RENT" -> "Rent"
    "BUY" -> "Buy"
    "CINEMA" -> "Cinema"
    else -> value.lowercase().replaceFirstChar { it.uppercase() }
}

private fun languageName(code: String): String {
    val locale = runCatching { Locale.Builder().setLanguage(code).build() }.getOrNull()
        ?: return code.uppercase(Locale.ROOT)
    val system = locale.getDisplayLanguage()
    if (system.isNotBlank() && system != code) return system
    return locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { code.uppercase(Locale.ROOT) }
}

private fun Context.copyToClipboard(text: String, label: String) {
    val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}

private val REGION_CHIP_WIDTH = 104.dp

@Composable
private fun OfferRowSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.m, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(Modifier.size(32.dp), RoundedCornerShape(8.dp))
        Spacer(Modifier.width(Space.s))
        Column(Modifier.weight(1f)) {
            SkeletonText(MaterialTheme.typography.bodyLarge, widths = listOf(0.45f))
            Spacer(Modifier.height(2.dp))
            SkeletonText(MaterialTheme.typography.labelSmall, widths = listOf(0.3f))
        }
        Spacer(Modifier.width(Space.s))
        ShimmerBox(Modifier.size(16.dp), RoundedCornerShape(Radius.xs))
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // No browser or app can handle this link.
    }
}

@Composable
private fun DiscoverTitleSkeleton() {
    val shape = RoundedCornerShape(Radius.xs)
    val typography = MaterialTheme.typography
    val palette = LocalPalette.current
    Column {
        Box(Modifier.fillMaxWidth().height(300.dp)) {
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
        }
        Column(Modifier.padding(horizontal = Space.gutter)) {
            SkeletonText(typography.displaySmall, widths = listOf(0.66f))
            Spacer(Modifier.height(4.dp))
            SkeletonText(typography.bodyMedium, widths = listOf(0.34f))
            Spacer(Modifier.height(2.dp))
            SkeletonText(typography.bodySmall, widths = listOf(0.46f))
            Spacer(Modifier.height(Space.l))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(
                    Modifier.weight(1f).height(Dims.button),
                    RoundedCornerShape(percent = 50),
                )
                Spacer(Modifier.width(Space.xs))
                ShimmerBox(Modifier.size(Dims.button), CircleShape)
            }
            Spacer(Modifier.height(Space.xl))
            SkeletonText(typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(Space.xs))
            SkeletonText(typography.bodyMedium, lines = 3, widths = listOf(1f, 1f, 0.62f))
            Spacer(Modifier.height(Space.xl))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonText(
                    typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    widths = listOf(0.62f),
                )
                Spacer(Modifier.width(Space.s))
                ShimmerBox(Modifier.width(104.dp).height(Dims.chip), RoundedCornerShape(percent = 50))
            }
            Spacer(Modifier.height(Space.xs))
        }
        Column(Modifier.padding(horizontal = Space.gutter)) {
            GroupSurface {
                repeat(Skeleton.sample) { index ->
                    if (index > 0) InsetHairline(leading = 64.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.m, vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShimmerBox(Modifier.size(32.dp), RoundedCornerShape(8.dp))
                        Spacer(Modifier.width(Space.s))
                        Column(Modifier.weight(1f)) {
                            SkeletonText(typography.bodyLarge, widths = listOf(0.45f))
                            Spacer(Modifier.height(2.dp))
                            SkeletonText(typography.labelSmall, widths = listOf(0.3f))
                        }
                        Spacer(Modifier.width(Space.s))
                        ShimmerBox(Modifier.size(16.dp), shape)
                    }
                }
            }
            Spacer(Modifier.height(Space.xl))
        }
    }
}
