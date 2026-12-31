package com.quranengine.features.quranimage

import android.graphics.Bitmap
import android.graphics.RectF
import com.quranengine.ui.quran.ImageDecorations
import com.quranengine.ui.quran.QuranImageRenderMode
import com.quranengine.model.qurankit.AyahNumber
import com.quranengine.model.qurankit.Page
import com.quranengine.model.qurangeometry.WordFrame

data class ContentImageState(
    val bitmap: Bitmap? = null,
    val renderMode: QuranImageRenderMode = QuranImageRenderMode.TINTED,
    /** The page has its own juz, sura names and number; see `Reading.usesPrintedPages`. */
    val usesPrintedPages: Boolean = false,
    /**
     * The part of the page's width that fills the screen, as fractions; beyond
     * 0..1 it leaves blank space. See `printedPageVisibleWidth`.
     */
    val visibleWidth: ClosedFloatingPointRange<Float> = 0f..1f,
    /** Used instead where there is room for it; see `fittedVisibleWidth`. */
    val roomyVisibleWidth: ClosedFloatingPointRange<Float> = visibleWidth,
    val decorations: ImageDecorations = ImageDecorations(),
    val quarterName: String = "",
    val suraNames: String = "",
    val decoratedSuraName: String = "",
    val pageNumber: String = "",
    val isLoading: Boolean = true,
    val error: Throwable? = null,
    val wordFramesByAyah: Map<AyahNumber, List<WordFrame>> = emptyMap(),
)

/**
 * The printed page's frame, which fills the width of a phone. In pixels of the
 * 1920 px wide pages: the frame is 1628 px wide and starts 16 px from the inner
 * edge; the hizb and sajda signs start 50 px outside it.
 * Mirrors quran-ios `ContentImageViewModel.visibleWidth`.
 */
fun printedPageVisibleWidth(page: Page): ClosedFloatingPointRange<Float> = printedPageWidth(page, 842f)

/**
 * The frame with its outer margin, where the hizb and sajda signs are, and the
 * same blank space on the inner side, so the frame stands in the middle.
 */
fun printedPageRoomyVisibleWidth(page: Page): ClosedFloatingPointRange<Float> = printedPageWidth(page, 1066f)

private fun printedPageWidth(page: Page, halfWidth: Float): ClosedFloatingPointRange<Float> {
    if (page.pageNumber <= 2) return 0f..1f
    val center = if (page.pageNumber % 2 == 1) 830f else 1090f
    return (center - halfWidth) / 1920f..(center + halfWidth) / 1920f
}
