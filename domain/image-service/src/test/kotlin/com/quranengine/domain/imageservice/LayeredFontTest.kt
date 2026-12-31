package com.quranengine.domain.imageservice

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class LayeredFontTest {
    // Characters FC41..FC42 are glyphs 1..2 and FC50 is glyph 3. Glyph 1 is
    // drawn as 4 in the text's colour and 5 in 0x80FF1020 (alpha first).
    private val data = font(
        "COLR" to shorts(0, 1, 0, 14, 0, 20, 2, 1, 0, 2, 4, 0xFFFF, 5, 1),
        "CPAL" to shorts(0, 2, 1, 2, 0, 14, 0, 0, 0, 0x2010, 0xFF80),
        "cmap" to shorts(
            0, 1, 3, 1, 0, 12,
            4, 42, 0, 6, 0, 0, 0,
            0xFC42, 0xFC50, 0xFFFF, 0, 0xFC41, 0xFC50, 0xFFFF,
            0x10000 - 0xFC40, 0x10000 - 0xFC4D, 1, 0, 0, 0,
        ),
        "maxp" to shorts(0, 1, 6),
    )

    @Test
    fun `characters are found`() {
        val font = LayeredFont(data)
        assertEquals(listOf(1, 2, 3, 0, 0), listOf('\uFC41', '\uFC42', '\uFC50', '\uFC45', 'a').map(font::glyph))
    }

    @Test
    fun `layers have their colours`() {
        val font = LayeredFont(data)
        assertEquals(
            listOf(LayeredFont.Layer(4, null), LayeredFont.Layer(5, 0x80FF1020.toInt())),
            font.layers(1),
        )
        assertEquals("a glyph without layers is itself", listOf(LayeredFont.Layer(2, null)), font.layers(2))
    }

    @Test
    fun `the drawable copy reaches every glyph by its number and has no colours`() {
        val copy = LayeredFont(LayeredFont(data).drawableFont())
        assertEquals((0..5).toList(), (0..5).map { copy.glyph((LayeredFont.GLYPH_BASE + it).toChar()) })
        assertEquals(0, copy.glyph('\uFC41'))
        val colr = ByteBuffer.wrap(LayeredFont(data).drawableFont())
        assertEquals("COLR length", 0, colr.getInt(12 + 12))
    }

    private fun shorts(vararg values: Int): ByteArray =
        ByteBuffer.allocate(values.size * 2).apply { values.forEach { putShort(it.toShort()) } }.array()

    private fun font(vararg tables: Pair<String, ByteArray>): ByteArray {
        val header = 12 + 16 * tables.size
        val buffer = ByteBuffer.allocate(header + tables.sumOf { it.second.size + 4 })
        buffer.putInt(0x10000).putShort(tables.size.toShort()).position(12)
        var offset = header
        for ((name, content) in tables) {
            buffer.put(name.toByteArray()).putInt(0).putInt(offset).putInt(content.size)
            offset += content.size + 4
        }
        offset = header
        for ((_, content) in tables) {
            buffer.position(offset)
            buffer.put(content)
            offset += content.size + 4
        }
        return buffer.array()
    }
}
