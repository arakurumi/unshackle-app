package kurumi.unshackle.feature.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import kurumi.unshackle.R

object AppRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SEARCH_PATTERN = "search?service={service}&query={query}"
    const val LIBRARY = "library"
    const val LIBRARY_PATTERN = "library?tab={tab}"
    const val SETTINGS = "settings"
    const val PROFILES = "profiles"

    const val DOWNLOADS = "library/downloads"
    const val HISTORY = "library/history"
    const val TRACKING = "library/tracking"

    const val TAB_DOWNLOADS = "downloads"
    const val TAB_HISTORY = "history"
    const val TAB_TRACKING = "tracking"

    const val DISCOVER_TITLE = "discover/title/{id}"

    const val DISCOVER_SEARCH = "discover/search?query={query}"

    const val DETAILS = "details/{service}/{titleId}?profile={profile}&proxy={proxy}&noProxy={noProxy}"

    fun details(
        service: String,
        titleId: String,
        profile: String? = null,
        proxy: String? = null,
        noProxy: Boolean = false,
    ): String =
        "details/${Uri.encode(service)}/${Uri.encode(titleId)}" +
            "?profile=${Uri.encode(profile.orEmpty())}" +
            "&proxy=${Uri.encode(proxy.orEmpty())}" +
            "&noProxy=$noProxy"

    fun discoverTitle(id: String): String = "discover/title/${Uri.encode(id)}"

    fun library(tab: String? = null): String =
        if (tab.isNullOrBlank()) LIBRARY else "$LIBRARY?tab=${Uri.encode(tab)}"

    fun discoverSearch(query: String? = null): String =
        if (query.isNullOrBlank()) "discover/search"
        else "discover/search?query=${Uri.encode(query)}"

    fun search(service: String? = null, query: String? = null): String {
        val params = buildList {
            if (!query.isNullOrBlank()) add("query=${Uri.encode(query)}")
            if (!service.isNullOrBlank()) add("service=${Uri.encode(service)}")
        }
        return if (params.isEmpty()) SEARCH else "$SEARCH?${params.joinToString("&")}"
    }
}

data class TopDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

val TOP_DESTINATIONS = listOf(
    TopDestination(AppRoutes.HOME, R.string.nav_home, Icons.Rounded.Home),
    TopDestination(AppRoutes.SEARCH, R.string.nav_search, Icons.Rounded.Search),
    TopDestination(AppRoutes.LIBRARY, R.string.nav_library, Icons.Rounded.VideoLibrary),
    TopDestination(AppRoutes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
)

private val TOP_ROUTES = setOf(
    AppRoutes.HOME,
    AppRoutes.LIBRARY,
    AppRoutes.SETTINGS,
)

fun isTopRoute(route: String?): Boolean =
    route != null &&
        (route in TOP_ROUTES || isSearchRoute(route) || isLibraryRoute(route))

fun isSearchRoute(route: String?): Boolean = route?.startsWith(AppRoutes.SEARCH) == true

fun isLibraryRoute(route: String?): Boolean = route?.startsWith(AppRoutes.LIBRARY) == true
