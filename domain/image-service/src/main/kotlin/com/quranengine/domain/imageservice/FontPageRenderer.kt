package com.quranengine.domain.imageservice

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.quranengine.domain.wordframeservice.WordFrameProcessor
import com.quranengine.model.qurangeometry.WordFrame
import com.quranengine.model.qurangeometry.WordFrameCollection
import com.quranengine.model.qurankit.Page
import com.quranengine.model.qurankit.Word
import java.util.Locale

/**
 * Draws a mushaf page from its own font: every page of the QCF mushafs has a
 * font whose characters are the words of that page, exactly as printed.
 * Mirrors quran-ios `FontPageRenderer`.
 */
class FontPageRenderer(private val suraHeader: Bitmap?) {
    /**
     * @property firstPage the font of page 1, for the bismillah.
     * @property suraNames turns a sura number such as 004 into its name.
     */
    class Fonts(val page: PageFont, val firstPage: PageFont, val suraNames: Typeface)

    /** @property typeface made from [LayeredFont.drawableFont]. */
    class PageFont(val layers: LayeredFont, val typeface: Typeface)

    class Result(val image: Bitmap, val wordFrames: WordFrameCollection)

    fun render(page: Page, layout: FontPageLayout, fonts: Fonts): Result {
        val content = layout.pages[page.pageNumber - 1]
        val special = content.lines.associateBy { it.line }
        val words = content.words.groupBy { it.line }
        val verses = page.quran.verses

        // The opening pages have fewer lines; they stand in the middle.
        val lineCount = maxOf(content.words.maxOfOrNull { it.line } ?: 0, content.lines.maxOfOrNull { it.line } ?: 0)
        val firstSlot = if (lineCount <= OPENING_PAGE_LINES) (LINES_PER_PAGE - lineCount) / 2 else 0

        val paint = paint(fonts.page.typeface, 1000f)
        val widestLine = words.filterKeys { it !in special }.values
            .maxOfOrNull { line -> line.sumOf { width(it.glyphs, fonts.page, paint).toDouble() }.toFloat() }
            ?: (FULL_LINE_WIDTH * 1000)
        val fontSize = minOf(1000 * TEXT_WIDTH / widestLine, MAX_FONT_SIZE)
        paint.textSize = fontSize

        val image = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val frames = mutableListOf<WordFrame>()

        for (number in 1..lineCount) {
            val top = (firstSlot + number - 1) * LINE_HEIGHT
            val baseline = top + LINE_HEIGHT * BASELINE_POSITION
            val line = special[number]
            when (line?.kind) {
                FontPageLayout.Kind.SURA_NAME -> drawSuraName(line.sura, top, fonts.suraNames, canvas)
                FontPageLayout.Kind.BISMILLAH -> {
                    val glyphs = layout.pages[0].words.filter { it.verseId == 1 }.dropLast(1).map { it.glyphs }
                    draw(glyphs, false, baseline, fonts.firstPage, paint(fonts.firstPage.typeface, fontSize), canvas)
                }
                FontPageLayout.Kind.CENTERED, null -> {
                    val lineWords = words[number].orEmpty()
                    val positions = draw(lineWords.map { it.glyphs }, line == null, baseline, fonts.page, paint, canvas)
                    lineWords.zip(positions) { word, position ->
                        frames += WordFrame(
                            line = number,
                            word = Word(verses[word.verseId - 1], word.position),
                            minX = position.start.toInt(),
                            maxX = position.endInclusive.toInt(),
                            minY = top.toInt(),
                            maxY = (top + LINE_HEIGHT).toInt(),
                        )
                    }
                }
            }
        }
        return Result(image, WordFrameProcessor().processWordFrames(frames))
    }

    private fun draw(
        words: List<String>,
        justified: Boolean,
        baseline: Float,
        font: PageFont,
        paint: Paint,
        canvas: Canvas,
    ): List<ClosedFloatingPointRange<Float>> {
        val positions = placeWords(words.map { width(it, font, paint) }, justified)
        words.zip(positions) { word, position ->
            var x = position.endInclusive
            for (character in word) {
                val glyph = font.layers.glyph(character)
                x -= paint.measureText(drawable(glyph))
                for (layer in font.layers.layers(glyph)) {
                    paint.color = layer.color ?: Color.BLACK
                    canvas.drawText(drawable(layer.glyph), x, baseline, paint)
                }
            }
        }
        return positions
    }

    private fun width(word: String, font: PageFont, paint: Paint): Float =
        word.sumOf { paint.measureText(drawable(font.layers.glyph(it))).toDouble() }.toFloat()

    private fun drawable(glyph: Int): String = (LayeredFont.GLYPH_BASE + glyph).toChar().toString()

    private fun drawSuraName(sura: Int, top: Float, font: Typeface, canvas: Canvas) {
        val center = top + LINE_HEIGHT / 2
        suraHeader?.let {
            val height = TEXT_WIDTH * it.height / it.width
            val rect = RectF(MARGIN, center - height / 2, PAGE_WIDTH - MARGIN, center + height / 2)
            canvas.drawBitmap(it, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val paint = paint(font, LINE_HEIGHT * 0.5f)
        val text = String.format(Locale.ROOT, "%03d", sura)
        val bounds = Rect().also { paint.getTextBounds(text, 0, text.length, it) }
        canvas.drawText(text, PAGE_WIDTH / 2f - bounds.exactCenterX(), center - bounds.exactCenterY(), paint)
    }

    private fun paint(font: Typeface, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = font
        textSize = size
        color = Color.BLACK
    }

    companion object {
        // The proportions of the 1405 pages, so that every mushaf looks at
        // home in the reader.
        private const val PAGE_WIDTH = 1600
        private const val PAGE_HEIGHT = 2588
        private const val MARGIN = 16f
        private const val TEXT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        private const val LINES_PER_PAGE = 15
        private const val OPENING_PAGE_LINES = 8
        private const val LINE_HEIGHT = PAGE_HEIGHT / LINES_PER_PAGE.toFloat()
        private const val BASELINE_POSITION = 0.68f
        private const val FULL_LINE_WIDTH = 16.3f
        private const val MAX_FONT_SIZE = 104f

        /** Where words of these widths stand, from right to left. */
        internal fun placeWords(widths: List<Float>, justified: Boolean): List<ClosedFloatingPointRange<Float>> {
            val space = TEXT_WIDTH - widths.sum()
            val gap = if (justified && widths.size > 1) space / (widths.size - 1) else 0f
            var right = PAGE_WIDTH - MARGIN - if (justified) 0f else space / 2
            return widths.map { width ->
                val position = right - width..right
                right -= width + gap
                position
            }
        }
    }
}
