package com.quranengine.ui.quran

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * Swaps light and dark and keeps the hue: an inversion followed by half a turn
 * of the hue, so a pale green turns into a deep green, not into purple.
 */
internal val darkPageColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.574f, -1.430f, -0.144f, 0f, 255f,
            -0.426f, -0.430f, -0.144f, 0f, 255f,
            -0.426f, -1.430f, 0.856f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

private val darkPagePaint = Paint().apply { colorFilter = darkPageColorFilter }

/**
 * Lays out a printed page so that [visibleWidth] (fractions of the page's
 * width; beyond 0..1 is blank space) fills the available width, and shows the
 * page and the highlights on it dark when [isDark]. Mirrors quran-ios
 * `AdaptiveImageScrollView`.
 */
fun Modifier.printedPage(visibleWidth: ClosedFloatingPointRange<Float>, isDark: Boolean): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val width = (constraints.maxWidth / (visibleWidth.endInclusive - visibleWidth.start)).roundToInt()
        val page = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, page.height) {
            page.place(x = (-visibleWidth.start * width).roundToInt(), y = 0)
        }
    }.drawWithContent {
        if (isDark) {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, size.width, size.height), darkPagePaint)
                drawContent()
                canvas.restore()
            }
        } else {
            drawContent()
        }
    }
