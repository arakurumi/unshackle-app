@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package kurumi.unshackle.feature.profiles

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kurumi.unshackle.R
import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.designsystem.ButtonVariant
import kurumi.unshackle.core.designsystem.EmptyState
import kurumi.unshackle.core.designsystem.ErrorCentered
import kurumi.unshackle.core.designsystem.GlassButton
import kurumi.unshackle.core.designsystem.GlassIconButton
import kurumi.unshackle.core.designsystem.Hairline
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.Radius
import kurumi.unshackle.core.designsystem.ShimmerBox
import kurumi.unshackle.core.designsystem.Skeleton
import kurumi.unshackle.core.designsystem.SkeletonText
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.TopBar

@Composable
fun ProfilesScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalPalette.current

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(R.string.profiles_title),
            subtitle = stringResource(R.string.profiles_subtitle),
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    onClick = viewModel::refresh,
                    enabled = !state.refreshing,
                )
            },
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.gutter)
                .padding(top = Space.m, bottom = Space.l),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Rounded.Key,
                contentDescription = null,
                tint = palette.textTertiary,
                modifier = Modifier.size(15.dp).padding(top = 2.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    stringResource(R.string.profiles_info_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.profiles_info_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
            }
        }

        when {
            state.loading && state.profiles.isEmpty() -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                items(Skeleton.sample, key = { "skeleton-$it" }) {
                    ProfileSkeleton()
                    Hairline(Modifier.padding(horizontal = Space.gutter))
                }
            }

            state.error != null && state.profiles.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ErrorCentered(
                        error = state.error!!,
                        onRetry = viewModel::refresh,
                    )
                    if (state.error is AppError.NotConfigured) {
                        GlassButton(
                            text = stringResource(R.string.action_open_settings),
                            onClick = onOpenSettings,
                            variant = ButtonVariant.SECONDARY,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.gutter),
                        )
                    }
                }
            }

            state.profiles.isEmpty() -> Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.profiles_empty_title),
                    description = stringResource(R.string.profiles_empty_body),
                    icon = Icons.Rounded.ManageAccounts,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                items(state.profiles.entries.toList(), key = { it.key }) { entry ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.gutter)
                            .padding(vertical = Space.s),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.key,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                pluralStringResource(
                                    R.plurals.profiles_count,
                                    entry.value.size,
                                    entry.value.size,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textTertiary,
                            )
                        }
                        Spacer(Modifier.height(Space.xs))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            entry.value.sorted().forEach { profile ->
                                val isDefault = profile == "default"
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(Radius.xs))
                                        .background(palette.raised)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        profile,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isDefault) palette.accent else palette.textSecondary,
                                    )
                                    if (isDefault) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            stringResource(R.string.profiles_default),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textTertiary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Hairline(Modifier.padding(horizontal = Space.gutter))
                }
            }
        }
    }
}

@Composable
private fun ProfileSkeleton() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter)
            .padding(vertical = Space.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonText(
                MaterialTheme.typography.titleSmall,
                modifier = Modifier.width(148.dp).weight(1f, fill = false),
            )
            Spacer(Modifier.weight(1f))
            SkeletonText(MaterialTheme.typography.labelSmall, modifier = Modifier.width(58.dp))
        }
        Spacer(Modifier.height(Space.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(62.dp, 78.dp, 54.dp).forEach { width ->
                ShimmerBox(Modifier.width(width).height(24.dp), RoundedCornerShape(Radius.xs))
            }
        }
    }
}
