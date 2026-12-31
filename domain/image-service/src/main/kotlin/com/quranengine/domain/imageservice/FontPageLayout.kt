package com.quranengine.domain.imageservice

import android.util.JsonReader
import java.io.File

/**
 * Which word stands on which line of a mushaf, for pages drawn from fonts.
 *
 * The data comes from Quran Foundation's Content Sync (`mushafs` resources)
 * and has to be refreshed at least every 7 days. Mirrors quran-ios
 * `FontPageLayout`.
 */
class FontPageLayout(val pages: List<Page>) {
    class Page(val words: List<Word>, val lines: List<Line>)

    /**
     * @property line 1-based line on the page.
     * @property verseId 1-based number of the ayah in the whole Quran.
     * @property position 1-based position in the ayah; the last one is the ayah end mark.
     * @property glyphs characters of the page's own font.
     */
    class Word(val line: Int, val verseId: Int, val position: Int, val glyphs: String)

    /** Only the lines that are not justified ayah text; [sura] is 0 unless it is a sura name. */
    class Line(val line: Int, val kind: Kind, val sura: Int)

    enum class Kind { SURA_NAME, BISMILLAH, CENTERED }

    companion object {
        fun read(file: File): FontPageLayout = JsonReader(file.bufferedReader()).use { reader ->
            var pages = emptyList<Page>()
            reader.fields { name ->
                if (name == "pages") pages = reader.list { page() } else reader.skipValue()
            }
            FontPageLayout(pages)
        }

        private fun JsonReader.page(): Page {
            var words = emptyList<Word>()
            var lines = emptyList<Line>()
            fields { name ->
                when (name) {
                    "words" -> words = list { row { Word(nextInt(), nextInt(), nextInt(), nextString()) } }
                    "lines" -> lines = list { row { Line(nextInt(), Kind.entries[nextInt()], nextInt()) } }
                    else -> skipValue()
                }
            }
            return Page(words, lines)
        }

        private fun JsonReader.fields(read: (String) -> Unit) {
            beginObject()
            while (hasNext()) read(nextName())
            endObject()
        }

        private fun <T> JsonReader.list(read: JsonReader.() -> T): List<T> = buildList {
            beginArray()
            while (hasNext()) add(read())
            endArray()
        }

        private fun <T> JsonReader.row(read: JsonReader.() -> T): T {
            beginArray()
            return read().also { endArray() }
        }
    }
}
