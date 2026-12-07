package kurumi.unshackle.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.GlassChip
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.StandardPageHeader
import kurumi.unshackle.feature.downloads.DownloadsScreen
import kurumi.unshackle.feature.history.HistoryScreen
import kurumi.unshackle.feature.tracking.TrackingScreen

private const val TAB_DOWNLOADS = 0
private const val TAB_HISTORY = 1
private const val TAB_TRACKING = 2

private data class LibraryTab(val index: Int, val labelRes: Int)

private val LIBRARY_TABS = listOf(
    LibraryTab(TAB_DOWNLOADS, R.string.library_tab_downloads),
    LibraryTab(TAB_HISTORY, R.string.library_tab_history),
    LibraryTab(TAB_TRACKING, R.string.library_tab_tracking),
)

private fun initialTabIndex(tab: String?): Int =
    when (tab) {
        "history" -> TAB_HISTORY
        "tracking" -> TAB_TRACKING
        else -> TAB_DOWNLOADS
    }

@Composable
fun LibraryScreen(
    onOpenDetails: (service: String, titleId: String) -> Unit,
    initialTab: String? = null,
) {
    var selected by rememberSaveable {
        mutableIntStateOf(initialTabIndex(initialTab))
    }
    LaunchedEffect(initialTab) {
        initialTab?.let { selected = initialTabIndex(it) }
    }

    Column(Modifier.fillMaxSize()) {
        StandardPageHeader(title = stringResource(R.string.library_title))
        LazyRow(
            modifier = Modifier
                .padding(horizontal = Space.gutter)
                .padding(top = Space.m),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(LIBRARY_TABS, key = { it.index }) { tab ->
                GlassChip(
                    text = stringResource(tab.labelRes),
                    selected = tab.index == selected,
                    onClick = { selected = tab.index },
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxSize()) {
            when (selected) {
                TAB_HISTORY -> HistoryScreen(
                    embedded = true,
                )

                TAB_TRACKING -> TrackingScreen(
                    onOpenDetails = onOpenDetails,
                    onOpenDownloads = { selected = TAB_DOWNLOADS },
                    embedded = true,
                )

                else -> DownloadsScreen(
                    embedded = true,
                )
            }
        }
    }
}
