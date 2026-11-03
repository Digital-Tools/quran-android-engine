package com.quranengine.features.appstructure

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.quranengine.core.localization.tr

enum class AppTab(
    val route: String,
    val title: String,
    val icon: ImageVector,
) {
    HOME(
        route = AppRoute.Home.route,
        title = tr("Home"),
        icon = Icons.Default.Home,
    ),
    NOTES(
        route = AppRoute.Notes.route,
        title = tr("Notes"),
        icon = Icons.Outlined.StickyNote2,
    ),
    BOOKMARKS(
        route = AppRoute.Bookmarks.route,
        title = tr("Bookmarks"),
        icon = Icons.Default.Bookmark,
    ),
    SEARCH(
        route = AppRoute.Search().route,
        title = tr("Search"),
        icon = Icons.Default.Search,
    ),
    SETTINGS(
        route = AppRoute.Settings.route,
        title = tr("Settings"),
        icon = Icons.Default.Settings,
    ),
}
