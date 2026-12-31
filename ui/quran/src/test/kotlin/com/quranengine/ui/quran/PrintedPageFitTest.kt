package com.quranengine.ui.quran

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class PrintedPageFitTest {
    private val page = Size(1920f, 2753f)
    private val narrow = -12f / 1920f..1672f / 1920f
    private val roomy = -236f / 1920f..1896f / 1920f

    private fun fit(width: Float, height: Float) = fittedVisibleWidth(narrow, roomy, page, Size(width, height))

    @Test
    fun `phones show the frame alone`() {
        assertEquals(narrow, fit(440f, 956f))
        assertEquals(narrow, fit(375f, 667f))
        assertEquals(narrow, fit(320f, 693f))
    }

    @Test
    fun `landscape and large tablets show the margin with the signs`() {
        assertEquals(roomy, fit(956f, 440f))
        assertEquals(roomy, fit(1032f, 1376f))
    }
}
