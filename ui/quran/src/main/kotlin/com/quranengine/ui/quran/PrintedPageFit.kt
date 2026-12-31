package com.quranengine.ui.quran

import androidx.compose.ui.geometry.Size

/** The roomy width may cost at most this much of the text size. */
private const val SMALLEST_ROOMY_SCALE = 0.88f

/**
 * How much of a printed page's width to show. A phone shows the page's frame
 * alone, as large as it can be. A landscape screen or a tablet has room for the
 * margin with the hizb and sajda signs, at almost the same text size. Mirrors
 * quran-ios `PrintedPageFit`.
 */
fun fittedVisibleWidth(
    narrow: ClosedFloatingPointRange<Float>,
    roomy: ClosedFloatingPointRange<Float>,
    imageSize: Size,
    availableSize: Size,
): ClosedFloatingPointRange<Float> {
    if (availableSize.width > availableSize.height) return roomy
    fun scale(visible: ClosedFloatingPointRange<Float>) = minOf(
        availableSize.width / (imageSize.width * (visible.endInclusive - visible.start)),
        availableSize.height / imageSize.height,
    )
    return if (scale(roomy) >= scale(narrow) * SMALLEST_ROOMY_SCALE) roomy else narrow
}
