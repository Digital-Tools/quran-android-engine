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
 * Printed pages have a wide outer margin for the hizb and sajda signs. The same
 * blank space is left on the inner side, so the page's frame stands in the
 * middle and is equally large on every page. In pixels of the 1920 px wide
 * pages: the frame is 1628 px wide and starts 16 px from the inner edge.
 * Mirrors quran-ios `ContentImageViewModel.visibleWidth`.
 */
fun printedPageVisibleWidth(page: Page): ClosedFloatingPointRange<Float> {
    if (page.pageNumber <= 2) return 0f..1f
    val center = if (page.pageNumber % 2 == 1) 830f else 1090f
    val halfWidth = 1066f
    return (center - halfWidth) / 1920f..(center + halfWidth) / 1920f
}
