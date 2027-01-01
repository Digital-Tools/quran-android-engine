package com.quranengine.features.bookmarks

import android.text.format.DateUtils
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.quranengine.core.localization.tr
import com.quranengine.core.localization.trf
import com.quranengine.domain.qurantextkit.englishName
import com.quranengine.domain.qurantextkit.plainArabicName
import com.quranengine.model.quranannotations.NamedPlace
import com.quranengine.model.quranannotations.PageBookmark
import com.quranengine.model.qurankit.Page
import com.quranengine.ui.components.DataUnavailableView
import com.quranengine.ui.components.NoorAccessory
import com.quranengine.ui.components.NoorListItem
import com.quranengine.ui.components.NoorSection
import com.quranengine.ui.components.PlaceNameDialog
import com.quranengine.ui.theme.QuranTheme
import com.quranengine.ui.theme.placeColor
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    viewModel: BookmarksViewModel,
    onNavigateToPage: (Page) -> Unit,
    onNavigateToNotes: (() -> Unit)? = null,
) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val places by viewModel.places.collectAsState()
    val error by viewModel.error.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it.localizedMessage ?: "An error occurred")
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("Bookmarks"),
                        color = QuranTheme.colors.text,
                    )
                },
                actions = {
                    if (onNavigateToNotes != null) {
                        IconButton(onClick = onNavigateToNotes) {
                            Icon(
                                imageVector = Icons.Outlined.StickyNote2,
                                contentDescription = tr("Notes"),
                                tint = QuranTheme.colors.secondaryText,
                            )
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        IconButton(onClick = { viewModel.deleteAllBookmarks() }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = tr("Delete all bookmarks"),
                                tint = QuranTheme.colors.secondaryText,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = QuranTheme.colors.background,
                ),
            )
        },
        containerColor = QuranTheme.colors.background,
    ) { padding ->
        if (bookmarks.isEmpty() && places.isEmpty()) {
            DataUnavailableView(
                title = tr("No Bookmarks"),
                message = tr("Pages you bookmark will appear here.") + "\n\n" + tr(PLACES_HINT),
                modifier = Modifier.padding(padding),
                image = {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        tint = QuranTheme.colors.secondaryText,
                        modifier = Modifier.size(64.dp),
                    )
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                NoorSection(
                    items = places,
                    title = tr("Places"),
                    footer = tr(PLACES_HINT),
                ) { place ->
                    PlaceItem(
                        place = place,
                        onRename = { viewModel.renamePlace(place, it) },
                        onDelete = { viewModel.deletePlace(place) },
                        onClick = { onNavigateToPage(place.page) },
                    )
                }
                if (bookmarks.isNotEmpty()) {
                    NoorSection(
                        items = bookmarks,
                        title = tr("Saved Pages"),
                    ) { bookmark ->
                        SwipeToDeleteBookmarkItem(
                            bookmark = bookmark,
                            onDelete = { viewModel.deleteBookmark(bookmark) },
                            onClick = { onNavigateToPage(bookmark.page) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteBookmarkItem(
    bookmark: PageBookmark,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = when (dismissState.targetValue) {
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                    else -> Color.Transparent
                },
                label = "swipe-bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = tr("Delete"),
                        tint = MaterialTheme.colorScheme.onError,
                    )
                }
            }
        },
        enableDismissFromStartToEnd = false,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val sura = bookmark.page.startSura
        NoorListItem(
            title = "${sura.englishName()}  ${sura.plainArabicName()}",
            subtitle = trf("Juz %s · %s", bookmark.page.startJuz.juzNumber, relativeTime(bookmark.creationDate)),
            accessory = NoorAccessory.TextAccessory(trf("Page %s", bookmark.page.pageNumber)),
            image = {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = QuranTheme.bookmark,
                )
            },
            onClick = onClick,
        )
    }
}

@Composable
private fun PlaceItem(
    place: NamedPlace,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        NoorListItem(
            title = place.name,
            modifier = Modifier.weight(1f),
            subtitle = place.page.startSura.englishName(),
            accessory = NoorAccessory.TextAccessory(trf("Page %s", place.page.pageNumber)),
            image = {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = placeColor(place.color.ordinal),
                )
            },
            onClick = onClick,
        )
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = tr("More"),
                    tint = QuranTheme.colors.secondaryText,
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(tr("Rename")) },
                    onClick = {
                        showMenu = false
                        showRename = true
                    },
                )
                DropdownMenuItem(
                    text = { Text(tr("Delete")) },
                    onClick = {
                        showMenu = false
                        onDelete()
                    },
                )
            }
        }
    }
    if (showRename) {
        PlaceNameDialog(
            title = tr("Rename"),
            initialName = place.name,
            onSave = onRename,
            onDismiss = { showRename = false },
        )
    }
}

private const val PLACES_HINT =
    "Keep up to three places, each with its own name. While reading, hold the bookmark button to add one or to move it to the page you are on."

/** "Just now", "5 minutes ago", "Yesterday", or the date for older bookmarks, like iOS `timeAgo()`. */
private fun relativeTime(instant: Instant): String {
    val now = System.currentTimeMillis()
    if (now - instant.toEpochMilli() < DateUtils.MINUTE_IN_MILLIS) return tr("Just now")
    return DateUtils.getRelativeTimeSpanString(instant.toEpochMilli(), now, DateUtils.MINUTE_IN_MILLIS).toString()
}
