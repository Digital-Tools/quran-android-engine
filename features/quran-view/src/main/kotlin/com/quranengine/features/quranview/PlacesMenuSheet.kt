package com.quranengine.features.quranview

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import com.quranengine.core.localization.tr
import com.quranengine.core.localization.trf
import com.quranengine.domain.annotationservice.NamedPlaceService
import com.quranengine.model.quranannotations.NamedPlace
import com.quranengine.ui.theme.placeColor

/** The named places, opened by holding the reader's bookmark button. */
@Composable
fun PlacesMenuSheet(
    places: List<NamedPlace>,
    visiblePages: List<Int>,
    onMoveHere: (NamedPlace) -> Unit,
    onNewPlace: () -> Unit,
    onDismiss: () -> Unit,
    anchorInRoot: Offset? = null,
) {
    ReaderMenuPopover(anchorInRoot = anchorInRoot, onDismiss = onDismiss) {
        ReaderMenuTitle(tr("Places"))
        places.forEach { place ->
            val isHere = place.page.pageNumber in visiblePages
            ReaderMenuItem(
                icon = Icons.Outlined.Bookmark,
                iconTint = placeColor(place.color.ordinal),
                label = trf(if (isHere) "“%s” is here now" else "Move “%s” here", place.name),
                subtitle = if (isHere) null else place.page.pageNumber.toString(),
                onClick = {
                    if (!isHere) onMoveHere(place)
                    onDismiss()
                },
            )
        }
        if (places.size < NamedPlaceService.MAX_PLACES) {
            ReaderMenuItem(
                icon = Icons.Outlined.Add,
                label = tr("New place"),
                onClick = {
                    onDismiss()
                    onNewPlace()
                },
            )
        }
    }
}
