package com.quranengine.features.quranimage

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.quranengine.ui.components.LoadingView
import com.quranengine.ui.quran.*
import com.quranengine.ui.theme.QuranColors
import com.quranengine.ui.theme.QuranTheme
import com.quranengine.model.qurankit.AyahNumber
import com.quranengine.model.qurangeometry.WordFrame
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun ContentImageView(
    state: ContentImageState,
    modifier: Modifier = Modifier,
    selectedAyahs: List<AyahNumber> = emptyList(),
    onTap: () -> Unit = {},
    onAyahSelectionStarted: (AyahNumber, Offset) -> Unit = { _, _ -> },
    onAyahSelectionChanged: (AyahNumber) -> Unit = {},
    onAyahSelectionEnded: () -> Unit = {},
) {
    if (state.isLoading) {
        LoadingView(modifier = modifier)
        return
    }

    val bitmap = state.bitmap ?: return

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var imageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val selectedHighlights = remember(selectedAyahs, state.wordFramesByAyah) {
        selectedAyahs.flatMap { ayah ->
            state.wordFramesByAyah[ayah].orEmpty().toLineHighlights(QuranColors.wordHighlight)
        }
    }

    AdaptiveImageScrollView(
        // The printed page is a solid sheet: the screen around it has the same colour.
        modifier = if (state.usesPrintedPages) {
            modifier.background(if (QuranTheme.isDark) Color.Black else Color.White)
        } else {
            modifier
        },
        header = {
            if (state.usesPrintedPages) {
                // The juz and sura names are printed on the page. The line is there
                // on every page, so that the page keeps its place.
                Text(
                    text = state.quarterName,
                    modifier = Modifier.padding(vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = QuranTheme.colors.secondaryText,
                    minLines = 1,
                )
            } else {
                QuranPageHeader(
                    quarterName = state.quarterName,
                    suraNames = state.suraNames,
                    decoratedSuraName = state.decoratedSuraName,
                )
            }
        },
        footer = {
            if (!state.usesPrintedPages) {
                QuranPageFooter(pageNumber = state.pageNumber)
            }
        },
    ) { containerSize ->
        Box(
            modifier = Modifier
                .then(
                    if (state.usesPrintedPages) {
                        Modifier
                            .padding(LocalPageCenterPadding.current)
                            .printedPage(
                                fittedVisibleWidth(
                                    narrow = state.visibleWidth,
                                    roomy = state.roomyVisibleWidth,
                                    imageSize = Size(bitmap.width.toFloat(), bitmap.height.toFloat()),
                                    availableSize = containerSize,
                                ),
                                QuranTheme.isDark,
                            )
                    } else {
                        Modifier
                    },
                )
                .fillMaxWidth()
                .onSizeChanged { viewSize = it }
                .onGloballyPositioned { imageCoords = it }
                // Tap-or-long-press-then-drag, as ONE gesture detector. Two separate
                // pointerInput blocks each racing on the same raw touch stream (the
                // previous approach) can double-fire and leave selection state
                // inconsistent — see the multi-verse-selection long-press bug.
                .pointerInput(viewSize, state.decorations.imageSize) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var cancelled = false
                        val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            waitForUpOrCancellation().also { if (it == null) cancelled = true }
                        }

                        if (up != null) {
                            // Released within the long-press window — a normal tap.
                            // Consume it so the reader's background `clickable`
                            // doesn't toggle the bars a second time (net no-op).
                            up.consume()
                            onTap()
                        } else if (!cancelled) {
                            // Still down once the long-press threshold elapsed — start selection.
                            val ayah = resolveAyahAtOffset(down.position, viewSize.toSize(), state)
                            val root = imageCoords?.takeIf { it.isAttached }?.localToRoot(down.position)
                            if (ayah != null && root != null) {
                                onAyahSelectionStarted(ayah, root)
                            }
                            drag(down.id) { change ->
                                change.consume()
                                val dragAyah = resolveAyahAtOffset(change.position, viewSize.toSize(), state)
                                if (dragAyah != null) {
                                    onAyahSelectionChanged(dragAyah)
                                }
                            }
                            onAyahSelectionEnded()
                        }
                    }
                },
        ) {
            QuranThemedImage(
                bitmap = bitmap,
                contentDescription = "Quran page ${state.pageNumber}",
                modifier = Modifier.fillMaxWidth(),
                renderMode = state.renderMode,
            )

            if (viewSize != IntSize.Zero) {
                ImageDecorationsView(
                    decorations = state.decorations.copy(
                        wordHighlights = state.decorations.wordHighlights + selectedHighlights,
                    ),
                    viewSize = viewSize.toSize(),
                    blendMode = if (state.usesPrintedPages) BlendMode.Multiply else BlendMode.SrcOver,
                )
            }
        }
    }
}

private fun resolveAyahAtOffset(
    offset: Offset,
    viewSize: Size,
    state: ContentImageState
): AyahNumber? {
    val imageSize = state.decorations.imageSize
    if (viewSize == Size.Zero || imageSize == Size.Zero) return null

    val x = offset.x * (imageSize.width / viewSize.width)
    val y = offset.y * (imageSize.height / viewSize.height)

    val frames = state.wordFramesByAyah.values.flatten()
    if (frames.isEmpty()) return null

    frames.firstOrNull { it.rect.contains(x, y) }?.let { return it.word.verse }

    // Presses land between words far more often than inside one, so fall back to
    // the closest word on the touched line instead of reporting no verse.
    return frames
        .filter { y >= it.minY && y <= it.maxY }
        .minByOrNull { it.horizontalDistanceTo(x) }
        ?.word
        ?.verse
}

private fun WordFrame.horizontalDistanceTo(x: Float): Float = when {
    x < minX -> minX - x
    x > maxX -> x - maxX
    else -> 0f
}
