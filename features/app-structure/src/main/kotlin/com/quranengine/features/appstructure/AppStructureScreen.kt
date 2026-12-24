package com.quranengine.features.appstructure

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quranengine.features.advancedaudio.AdvancedAudioOptionsViewModel
import com.quranengine.features.advancedaudio.AdvancedAudioOptionsScreen
import com.quranengine.features.audiodownloads.AudioDownloadsScreen
import com.quranengine.features.audiodownloads.AudioDownloadsViewModel
import com.quranengine.features.audiobanner.AudioBannerViewModel
import com.quranengine.features.bookmarks.BookmarksScreen
import com.quranengine.features.bookmarks.BookmarksViewModel
import com.quranengine.features.home.HomeScreen
import com.quranengine.features.home.HomeViewModel
import com.quranengine.features.home.HomeViewType
import com.quranengine.features.notes.NotesScreen
import com.quranengine.features.notes.NotesViewModel
import com.quranengine.features.quranview.QuranViewRoute
import com.quranengine.features.quranview.QuranViewViewModel
import com.quranengine.features.reciterlist.ReciterListViewModel
import com.quranengine.features.reciterlist.StandaloneReciterListScreen
import com.quranengine.features.search.SearchScreen
import com.quranengine.features.search.SearchViewModel
import com.quranengine.features.settings.MushafPickerScreen
import com.quranengine.features.settings.MushafPickerViewModel
import com.quranengine.features.settings.SettingsScreen
import com.quranengine.features.settings.SettingsViewModel
import com.quranengine.features.translations.TranslationsListScreen
import com.quranengine.features.translations.TranslationsListViewModel
import com.quranengine.ui.components.KhitmaProgress
import com.quranengine.ui.components.KhitmaReading
import com.quranengine.ui.components.KhitmaToast
import com.quranengine.ui.theme.QuranTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/**
 * Main app scaffold with bottom navigation and navigation host.
 *
 * Each screen obtains its own ViewModel via [hiltViewModel], removing the need
 * for callers to supply ViewModel instances or callback lambdas.
 */
@Composable
fun AppStructureScreen(
    navController: NavHostController = rememberNavController(),
    deepLinkHandler: DeepLinkHandler? = null,
    initialDeepLinkUri: String? = null,
    incomingDeepLinks: Flow<String>? = null,
    onOpenPrayerSheet: () -> Unit = {},
) {
    val audioBannerViewModel: AudioBannerViewModel = hiltViewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // Mushaf / advanced audio must draw under status + nav bars so chrome can fuse
    // with the system strips (iOS-style). Tab screens keep Scaffold insets.
    val isImmersiveReader = currentRoute?.startsWith("quran/") == true ||
        currentRoute?.startsWith("advanced_audio") == true

    LaunchedEffect(deepLinkHandler, initialDeepLinkUri) {
        if (deepLinkHandler == null || initialDeepLinkUri == null) return@LaunchedEffect
        navController.navigateFromDeepLink(deepLinkHandler, initialDeepLinkUri)
    }
    LaunchedEffect(deepLinkHandler, incomingDeepLinks) {
        if (deepLinkHandler == null || incomingDeepLinks == null) return@LaunchedEffect
        incomingDeepLinks.collectLatest { uriString ->
            navController.navigateFromDeepLink(deepLinkHandler, uriString)
        }
    }

    // Back on a tab after the mushaf (not on a screen opened from it, such as
    // the audio options): show what was read.
    var inMushafVisit by remember { mutableStateOf(false) }
    var khitmaToast by remember { mutableStateOf<KhitmaProgress?>(null) }
    LaunchedEffect(currentRoute) {
        if (currentRoute?.startsWith("quran/") == true) {
            inMushafVisit = true
            khitmaToast = null
        } else if (inMushafVisit && AppTab.entries.any { navBackStackEntry?.destination.matchesTabRoute(it.route) }) {
            inMushafVisit = false
            khitmaToast = KhitmaReading.leave()
        }
    }

    Scaffold(
        containerColor = QuranTheme.colors.background,
        contentWindowInsets = if (isImmersiveReader) {
            WindowInsets(0, 0, 0, 0)
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        bottomBar = {
            AppBottomBar(navController = navController)
        },
        snackbarHost = {
            KhitmaToast(
                progress = khitmaToast,
                onDone = { khitmaToast = null },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = if (isImmersiveReader) {
                Modifier.fillMaxSize()
            } else {
                Modifier.padding(padding)
            },
        ) {
            composable(AppRoute.Home.route) {
                val viewModel: HomeViewModel = hiltViewModel()
                val viewType by viewModel.viewType.collectAsState()
                val sortOrder by viewModel.sortOrder.collectAsState()
                val lastPages by viewModel.lastPages.collectAsState()

                val khitma by KhitmaReading.progress.collectAsState()
                val khitmaSmallDay by KhitmaReading.smallDay.collectAsState()
                val context = LocalContext.current

                HomeScreen(
                    khitma = khitma,
                    isKhitmaSmall = khitma?.day == khitmaSmallDay,
                    onKhitmaSmallChange = { KhitmaReading.setCardSmall(context, it) },
                    viewType = viewType,
                    sortOrder = sortOrder,
                    lastPages = lastPages,
                    suras = viewModel.suras,
                    // Only the Juz tab lists them.
                    quarters = if (viewType == HomeViewType.JUZS) viewModel.quarters else emptyList(),
                    onViewTypeChange = viewModel::setViewType,
                    onToggleSortOrder = viewModel::toggleSortOrder,
                    onSelectPage = { page ->
                        navController.navigate(AppRoute.QuranView(page.pageNumber).route)
                    },
                    onSelectSura = { sura ->
                        navController.navigateToSura(sura)
                    },
                    onSelectQuarter = { quarter ->
                        navController.navigateToQuarter(quarter.quarter)
                    },
                )
            }

            composable(AppRoute.Bookmarks.route) {
                val viewModel: BookmarksViewModel = hiltViewModel()
                BookmarksScreen(
                    viewModel = viewModel,
                    onNavigateToPage = { bookmark ->
                        navController.navigate(AppRoute.QuranView(bookmark.page.pageNumber).route)
                    },
                )
            }

            composable(AppRoute.Notes.route) {
                val viewModel: NotesViewModel = hiltViewModel()
                NotesScreen(
                    viewModel = viewModel,
                    onNavigateToAyah = { ayah ->
                        navController.navigateToAyah(ayah)
                    },
                )
            }

            composable(
                route = AppRoute.Search.ROUTE_PATTERN,
                arguments = listOf(
                    navArgument(AppRoute.Search.QUERY_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { backStackEntry ->
                val viewModel: SearchViewModel = hiltViewModel()
                val initialQuery = backStackEntry.arguments?.getString(AppRoute.Search.QUERY_ARG)
                SearchScreen(
                    viewModel = viewModel,
                    initialQuery = initialQuery,
                    onNavigateToAyah = { ayah ->
                        navController.navigateToAyah(ayah)
                    },
                )
            }

            composable(AppRoute.Settings.route) {
                val viewModel: SettingsViewModel = hiltViewModel()
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateToReciters = {
                        navController.navigate(AppRoute.ReciterList.route)
                    },
                    onNavigateToAudioDownloads = {
                        navController.navigate(AppRoute.AudioDownloads.route)
                    },
                    onNavigateToTranslations = {
                        navController.navigate(AppRoute.TranslationsList.route)
                    },
                    onNavigateToMushafPicker = {
                        navController.navigate(AppRoute.MushafPicker.route)
                    },
                )
            }

            composable(
                route = AppRoute.QuranView.ROUTE_PATTERN,
                arguments = listOf(
                    navArgument("page") { type = NavType.IntType },
                ),
            ) { backStackEntry ->
                val viewModel: QuranViewViewModel = hiltViewModel(backStackEntry)
                QuranViewRoute(
                    viewModel = viewModel,
                    audioBannerViewModel = audioBannerViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToAdvancedAudio = { from, to ->
                        navController.navigateToAdvancedAudio(from, to)
                    },
                    onNavigateToTranslations = {
                        navController.navigate(AppRoute.TranslationsList.route)
                    },
                    onOpenPrayerSheet = onOpenPrayerSheet,
                )
            }

            composable(AppRoute.ReciterList.route) {
                val viewModel: ReciterListViewModel = hiltViewModel()
                StandaloneReciterListScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                )
            }

            composable(AppRoute.AudioDownloads.route) {
                val viewModel: AudioDownloadsViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()
                AudioDownloadsScreen(
                    uiState = uiState,
                    onDownload = { viewModel.download(it.reciter) },
                    onCancel = { viewModel.cancel(it.reciter) },
                    onDelete = { viewModel.delete(it.reciter) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(AppRoute.MushafPicker.route) {
                val viewModel: MushafPickerViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()
                MushafPickerScreen(
                    uiState = uiState,
                    onSelect = viewModel::select,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(AppRoute.TranslationsList.route) {
                val viewModel: TranslationsListViewModel = hiltViewModel()
                val uiState by viewModel.uiState.collectAsState()
                TranslationsListScreen(
                    uiState = uiState,
                    onRefresh = viewModel::refresh,
                    onDownload = viewModel::download,
                    onDelete = viewModel::delete,
                    onSelect = viewModel::select,
                    onDeselect = viewModel::deselect,
                    onMoveSelected = viewModel::moveSelectedTranslation,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = AppRoute.AdvancedAudio.ROUTE_PATTERN,
                arguments = listOf(
                    navArgument("fromSura") { type = NavType.IntType },
                    navArgument("fromAyah") { type = NavType.IntType },
                    navArgument("toSura") { type = NavType.IntType },
                    navArgument("toAyah") { type = NavType.IntType },
                ),
            ) { backStackEntry ->
                val viewModel: AdvancedAudioOptionsViewModel = hiltViewModel(backStackEntry)
                val dismissed by viewModel.dismissed.collectAsState()
                val playRequest by viewModel.playRequest.collectAsState()

                LaunchedEffect(dismissed) {
                    if (dismissed) {
                        navController.popBackStack()
                    }
                }
                LaunchedEffect(playRequest) {
                    playRequest?.let { request ->
                        audioBannerViewModel.setPlaybackRate(request.playbackRate)
                        audioBannerViewModel.play(
                            from = request.start,
                            to = request.end,
                            verseRuns = request.verseRuns,
                            listRuns = request.listRuns,
                        )
                        navController.popBackStack()
                    }
                }

                AdvancedAudioOptionsScreen(
                    viewModel = viewModel,
                    onNavigateToReciterList = {
                        navController.navigate(AppRoute.ReciterList.route)
                    },
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Only show bottom bar on tab destinations
    val isTabDestination = AppTab.entries.any { tab ->
        currentDestination.matchesTabRoute(tab.route)
    }
    if (!isTabDestination && currentDestination != null) return

    NavigationBar(
        containerColor = QuranTheme.colors.background,
        contentColor = QuranTheme.colors.text,
    ) {
        AppTab.entries.forEach { tab ->
            val selected = currentDestination.matchesTabRoute(tab.route)
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title,
                    )
                },
                // Like the iOS tab bar: one line at the normal size, cut
                // with "…" when it doesn't fit ("Bookmarks" used to wrap
                // its last letters onto a second line).
                label = {
                    Text(
                        text = tab.title,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = QuranTheme.mizanGold,
                    selectedTextColor = QuranTheme.mizanGold,
                    indicatorColor = QuranTheme.mizanGold.copy(alpha = 0.14f),
                    unselectedIconColor = QuranTheme.colors.secondaryText,
                    unselectedTextColor = QuranTheme.colors.secondaryText,
                ),
            )
        }
    }
}

private fun androidx.navigation.NavDestination?.matchesTabRoute(route: String): Boolean {
    return this?.hierarchy?.any { destination ->
        val destinationRoute = destination.route ?: return@any false
        destinationRoute == route || destinationRoute.substringBefore("?") == route
    } == true
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = QuranTheme.colors.secondaryText,
        )
    }
}
