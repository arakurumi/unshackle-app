package kurumi.unshackle.feature.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kurumi.unshackle.R
import kurumi.unshackle.core.designsystem.AppBackground
import kurumi.unshackle.core.designsystem.Dims
import kurumi.unshackle.core.designsystem.GlassSurface
import kurumi.unshackle.core.designsystem.LocalBackdrop
import kurumi.unshackle.core.designsystem.LocalBackdropSamplingBlocked
import kurumi.unshackle.core.designsystem.LocalChromeCollapsed
import kurumi.unshackle.core.designsystem.LocalPalette
import kurumi.unshackle.core.designsystem.Space
import kurumi.unshackle.core.designsystem.appBackdropSource
import kurumi.unshackle.core.designsystem.rememberAppBackdrop
import kurumi.unshackle.feature.details.DetailsScreen
import kurumi.unshackle.feature.discover.DiscoverSearchScreen
import kurumi.unshackle.feature.discover.DiscoverTitleScreen
import kurumi.unshackle.feature.home.HomeScreen
import kurumi.unshackle.feature.library.LibraryScreen
import kurumi.unshackle.feature.profiles.ProfilesScreen
import kurumi.unshackle.feature.search.SearchScreen
import kurumi.unshackle.feature.settings.SettingsScreen
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AppNavigation() {

    val reduceMotion = remember { !ValueAnimator.areAnimatorsEnabled() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showChrome = isTopRoute(route)

    val backdrop = rememberAppBackdrop()
    val chromeCollapsed = remember { mutableStateOf(false) }
    LaunchedEffect(route) { chromeCollapsed.value = false }
    val density = LocalDensity.current
    val chromeScroll = remember(route, density) {
        val threshold = with(density) { 40.dp.toPx() }
        var travelled = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                travelled = (travelled + consumed.y).coerceAtMost(0f)
                if (available.y > 0f) travelled = 0f
                when {
                    travelled < -threshold -> chromeCollapsed.value = true
                    travelled >= 0f -> chromeCollapsed.value = false
                }
                return Offset.Zero
            }
        }
    }
    val swipeBetweenTabs = remember(navController, showChrome) {
        if (!showChrome) {
            Modifier
        } else {
            Modifier.pointerInput(navController) {
                val threshold = 72.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var travelX = 0f
                    var travelY = 0f
                    var takenByContent = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.isConsumed }) {
                            takenByContent = true
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.positionChange()
                        travelX += delta.x
                        travelY += delta.y
                    }
                    if (takenByContent) return@awaitEachGesture
                    if (abs(travelX) < abs(travelY) * 1.5f) return@awaitEachGesture
                    if (abs(travelX) < threshold) return@awaitEachGesture
                    val current = navController.currentBackStackEntry?.destination?.route
                    val index = TOP_DESTINATIONS.indexOfFirst {
                        isDestinationSelected(it.route, current)
                    }
                    if (index < 0) return@awaitEachGesture
                    val target = if (travelX < 0f) index + 1 else index - 1
                    if (target in TOP_DESTINATIONS.indices) {
                        navController.openTop(TOP_DESTINATIONS[target].route)
                    }
                }
            }
        }
    }
    AppBackground {
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            CompositionLocalProvider(LocalChromeCollapsed provides chromeCollapsed) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(LocalPalette.current.canvas)
                            .appBackdropSource(backdrop),
                    ) {
                        CompositionLocalProvider(LocalBackdropSamplingBlocked provides true) {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        ) { padding ->
                Row(Modifier.fillMaxSize()) {
                    if (wide && showChrome) {
                        AppNavigationRail(
                            route = route,
                            onSelect = { navController.openTop(it) },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(padding)
                            .nestedScroll(chromeScroll)
                            .then(swipeBetweenTabs)
                            .then(
                                if (wide || !showChrome) Modifier.navigationBarsPadding()
                                else Modifier,
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME,
                            modifier = Modifier
                                .widthIn(max = 1080.dp)
                                .fillMaxHeight()
                                .fillMaxWidth(),
                            enterTransition = {
                                if (reduceMotion) EnterTransition.None
                                else fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 24 }
                            },
                            exitTransition = {
                                if (reduceMotion) ExitTransition.None else fadeOut(tween(140))
                            },
                            popEnterTransition = {
                                if (reduceMotion) EnterTransition.None else fadeIn(tween(180))
                            },
                            popExitTransition = {
                                if (reduceMotion) ExitTransition.None
                                else fadeOut(tween(140)) + slideOutHorizontally(tween(200)) { it / 24 }
                            },
                        ) {
                            composable(AppRoutes.HOME) {
                                HomeScreen(
                                    onOpenDiscoverSearch = {
                                        navController.navigate(AppRoutes.discoverSearch(null))
                                    },
                                    onOpenDiscoverTitle = { id ->
                                        navController.navigate(AppRoutes.discoverTitle(id))
                                    },
                                )
                            }
                            composable(
                                route = AppRoutes.SEARCH_PATTERN,
                                arguments = listOf(
                                    navArgument("service") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("query") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                ),
                            ) { entry ->
                                SearchScreen(
                                    onOpenDetails = { service, titleId, profile, proxy, noProxy ->
                                        navController.navigate(
                                            AppRoutes.details(service, titleId, profile, proxy, noProxy),
                                        )
                                    },
                                    initialService = entry.arguments?.getString("service"),
                                    initialQuery = entry.arguments?.getString("query"),
                                )
                            }
                            composable(
                                route = AppRoutes.LIBRARY,
                                arguments = listOf(
                                    navArgument("tab") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                ),
                            ) { entry ->
                                LibraryScreen(
                                    onOpenDetails = { service, titleId ->
                                        navController.navigate(
                                            AppRoutes.details(service, titleId),
                                        )
                                    },
                                    initialTab = entry.arguments?.getString("tab"),
                                )
                            }
                            composable(AppRoutes.SETTINGS) {
                                SettingsScreen()
                            }
                            composable(AppRoutes.PROFILES) {
                                ProfilesScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenSettings = { navController.openTop(AppRoutes.SETTINGS) },
                                )
                            }
                            composable(
                                route = AppRoutes.DISCOVER_SEARCH,
                                arguments = listOf(
                                    navArgument("query") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                ),
                            ) {
                                DiscoverSearchScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenTitle = { id ->
                                        navController.navigate(AppRoutes.discoverTitle(id))
                                    },
                                )
                            }
                            composable(
                                route = AppRoutes.DISCOVER_TITLE,
                                arguments = listOf(navArgument("id") { type = NavType.StringType }),
                            ) {
                                DiscoverTitleScreen(
                                    onBack = { navController.popBackStack() },
                                    onSearchOnUnshackle = { title ->
                                        navController.navigate(AppRoutes.search(query = title))
                                    },
                                )
                            }
                            composable(
                                route = AppRoutes.DETAILS,
                                arguments = listOf(
                                    navArgument("service") { type = NavType.StringType },
                                    navArgument("titleId") { type = NavType.StringType },
                                    navArgument("profile") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("proxy") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    },
                                    navArgument("noProxy") {
                                        type = NavType.BoolType
                                        defaultValue = false
                                    },
                                ),
                            ) {
                                DetailsScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenDownloads = {
                                        navController.openTop(
                                            AppRoutes.library(AppRoutes.TAB_DOWNLOADS),
                                        )
                                    },
                                    onOpenTracking = {
                                        navController.openTop(
                                            AppRoutes.library(AppRoutes.TAB_TRACKING),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    }
                        }
                        }
                    }
                    CompositionLocalProvider(LocalBackdropSamplingBlocked provides false) {
                        if (!wide && showChrome) {
                            AppBottomBar(
                                route = route,
                                onSelect = { navController.openTop(it) },
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

private fun NavHostController.openTop(route: String) {
    if (route == AppRoutes.HOME) {
        if (!popBackStack(AppRoutes.HOME, inclusive = false)) {
            navigate(AppRoutes.HOME) {
                popUpTo(graph.id) { saveState = true }
                launchSingleTop = true
            }
        }
        return
    }
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AppBottomBar(route: String?, onSelect: (String) -> Unit) {
    val collapsed = LocalChromeCollapsed.current.value
    val labelFraction by animateFloatAsState(
        targetValue = if (collapsed) 0f else 1f,
        animationSpec = tween(260),
        label = "navLabelFraction",
    )
    val trackHeight = NavTrackHeightCollapsed + NavLabelGrowth * labelFraction
    val sidePadding = lerp(
        NavSidePaddingExpanded,
        NavSidePaddingCollapsed,
        1f - labelFraction,
    )
    val selectedIndex = TOP_DESTINATIONS.indexOfFirst {
        isDestinationSelected(it.route, route)
    }
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = sidePadding)
                .padding(bottom = Space.s),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                Modifier
                    .widthIn(max = NavMaxWidth)
                    .fillMaxWidth(),
            ) {
                val availableWidth = maxWidth
                val trackWidth = lerp(
                    NavTrackCollapsed,
                    availableWidth,
                    labelFraction,
                )
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .width(trackWidth)
                        .height(trackHeight),
                ) {
                GlassSurface(
                    modifier = Modifier.matchParentSize(),
                    shape = CircleShape,
                    blurRadius = 34.dp,
                    tintAlpha = if (LocalPalette.current.isDark) 0.30f else 0.52f,
                ) {}
                BoxWithConstraints(Modifier.matchParentSize()) {
                    val inset = NavPillInset
                    val fraction = if (availableWidth > 0.dp) {
                        ((trackWidth - NavTrackCollapsed) / (availableWidth - NavTrackCollapsed))
                            .coerceIn(0f, 1f)
                    } else {
                        labelFraction
                    }
                    val tabWidthDp = (maxWidth - inset * 2) / TOP_DESTINATIONS.size
                    val palette = LocalPalette.current
                    val density = LocalDensity.current
                    val tabPx = with(density) { tabWidthDp.toPx() }
                    val insetPx = with(density) { inset.toPx() }
                    val contentHeight = NavIconSize + NavLabelHeight * fraction
                    val pillWidth = lerp(
                        NavPillCollapsedWidth,
                        tabWidthDp - inset * 2,
                        fraction,
                    )
                    val pillHeight = lerp(
                        NavIconSize + NavPillInset * 2.5f,
                        contentHeight + NavPillInset * 2,
                        fraction,
                    )
                    val pillWidthPx = with(density) { pillWidth.toPx() }
                    val pillTopPx = with(density) { ((trackHeight - pillHeight) / 2).toPx() }
                    val indicatorFraction by animateFloatAsState(
                        targetValue = selectedIndex.coerceAtLeast(0).toFloat(),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                        label = "navIndicator",
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = (insetPx + tabPx * indicatorFraction +
                                        (tabPx - pillWidthPx) / 2f).roundToInt(),
                                    y = pillTopPx.roundToInt(),
                                )
                            }
                            .width(pillWidth)
                            .height(pillHeight)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.16f)),
                    )
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = inset),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TOP_DESTINATIONS.forEach { destination ->
                            NavigationItem(
                                destination = destination,
                                selected = isDestinationSelected(destination.route, route),
                                labelFraction = fraction,
                                onClick = { onSelect(destination.route) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun AppNavigationRail(route: String?, onSelect: (String) -> Unit) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .background(palette.canvas)
                .padding(horizontal = Space.s, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.xxs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TOP_DESTINATIONS.forEach { destination ->
                NavigationItem(
                    destination = destination,
                    selected = isDestinationSelected(destination.route, route),
                    onClick = { onSelect(destination.route) },
                    modifier = Modifier.width(96.dp),
                )
            }
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(palette.hairline))
    }
}

@Composable
private fun NavigationItem(
    destination: TopDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelFraction: Float = 1f,
) {
    val palette = LocalPalette.current
    val label = stringResource(destination.labelRes)
    val color = if (selected) palette.accent else palette.textTertiary
    Box(
        modifier = modifier
            .heightIn(min = NavTouchTarget)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(NavIconSize)) {
                Icon(
                    destination.icon,
                    contentDescription = if (labelFraction > 0.5f) null else label,
                    tint = color,
                    modifier = Modifier.size(NavIconSize),
                )
            }
            Box(
                modifier = Modifier
                    .height(NavLabelHeight * labelFraction)
                    .fillMaxWidth()
                    .clipToBounds()
                    .alpha(labelFraction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = color,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )
            }
        }
    }
}

private fun isDestinationSelected(destination: String, route: String?): Boolean = when {
    destination == route -> true
    destination == AppRoutes.SEARCH -> isSearchRoute(route)
    destination == AppRoutes.LIBRARY -> isLibraryRoute(route)
    else -> false
}

private val NavTrackHeightCollapsed = 48.dp
private val NavLabelGrowth = 16.dp
private val NavMaxWidth = 400.dp
private val NavPillInset = 4.dp
private val NavSidePaddingExpanded = 28.dp
private val NavSidePaddingCollapsed = 24.dp
private val NavPillCollapsedWidth = 44.dp
private val NavTrackCollapsed =
    (NavPillCollapsedWidth + NavPillInset * 2) * 4 + NavPillInset * 2
private val NavIconSize = 28.dp
private val NavLabelHeight = 16.dp
private val NavTouchTarget = 48.dp


