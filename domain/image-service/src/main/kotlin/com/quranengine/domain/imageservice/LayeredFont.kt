package com.quranengine.domain.imageservice

import java.nio.ByteBuffer

/**
 * The colour layers of a font (OpenType COLR version 0 and CPAL). Android 7 to
 * 9 were seen to draw such fonts in plain black without any error, so the
 * layers are read here and drawn one by one, the same way on every version.
 *
 * Android can only draw characters, not glyph numbers, before version 12.
 * [drawableFont] is therefore a copy for the screen in which character
 * [GLYPH_BASE] + n is glyph n.
 */
class LayeredFont(private val data: ByteArray) {
    /** @property color ARGB; null is the text's own colour. */
    data class Layer(val glyph: Int, val color: Int?)

    private class Table(val entry: Int, val offset: Int, val length: Int)

    private val buffer: ByteBuffer = ByteBuffer.wrap(data)
    private val tables: Map<String, Table> = (0 until u16(4)).associate { index ->
        val entry = 12 + 16 * index
        String(data, entry, 4, Charsets.US_ASCII) to
            Table(entry, buffer.getInt(entry + 8), buffer.getInt(entry + 12))
    }
    private val glyphCount = u16(table("maxp") + 4)
    private val characterMap = characterMapOffset()
    private val layers: Map<Int, List<Layer>> = readLayers()

    /** The glyph of [character]; 0 if the font does not have it. */
    fun glyph(character: Char): Int {
        val code = character.code
        val segments = u16(characterMap + 6) / 2
        val ends = characterMap + 14
        val starts = ends + 2 * segments + 2
        val deltas = starts + 2 * segments
        val rangeOffsets = deltas + 2 * segments
        val segment = (0 until segments).firstOrNull { code <= u16(ends + 2 * it) } ?: return 0
        val start = u16(starts + 2 * segment)
        if (code < start) return 0
        val delta = u16(deltas + 2 * segment)
        val rangeOffset = u16(rangeOffsets + 2 * segment)
        if (rangeOffset == 0) return (code + delta) and 0xFFFF
        val glyph = u16(rangeOffsets + 2 * segment + rangeOffset + 2 * (code - start))
        return if (glyph == 0) 0 else (glyph + delta) and 0xFFFF
    }

    /** What to draw for [glyph], from back to front. */
    fun layers(glyph: Int): List<Layer> = layers[glyph] ?: listOf(Layer(glyph, null))

    fun drawableFont(): ByteArray {
        check(glyphCount <= 0xF8FF - GLYPH_BASE) { "Too many glyphs: $glyphCount" }
        val start = (data.size + 3) / 4 * 4
        val result = ByteBuffer.wrap(data.copyOf(start + CHARACTER_MAP_SIZE))
        result.position(start)
        // One Windows/Unicode subtable of format 4 with one segment, and the
        // closing one that the format asks for.
        shorts(result, 0, 1, 3, 1, 0, 12)
        shorts(result, 4, 32, 0, 4, 4, 1, 0)
        shorts(result, GLYPH_BASE + glyphCount - 1, 0xFFFF, 0, GLYPH_BASE, 0xFFFF)
        shorts(result, 0x10000 - GLYPH_BASE, 1, 0, 0)
        val characterMapEntry = tables.getValue("cmap").entry
        result.putInt(characterMapEntry + 8, start)
        result.putInt(characterMapEntry + 12, CHARACTER_MAP_SIZE)
        // Without its colour tables every version draws the plain layers.
        for (name in listOf("COLR", "CPAL")) {
            tables[name]?.let { result.putInt(it.entry + 12, 0) }
        }
        return result.array()
    }

    private fun characterMapOffset(): Int {
        val map = table("cmap")
        return (0 until u16(map + 2))
            .map { map + buffer.getInt(map + 4 + 8 * it + 4) }
            .firstOrNull { u16(it) == 4 }
            ?: error("No character map of format 4")
    }

    private fun readLayers(): Map<Int, List<Layer>> {
        if ("COLR" !in tables || "CPAL" !in tables) return emptyMap()
        val colr = table("COLR")
        check(u16(colr) == 0) { "COLR version ${u16(colr)} is not supported" }
        val bases = colr + buffer.getInt(colr + 4)
        val records = colr + buffer.getInt(colr + 8)
        val cpal = table("CPAL")
        // The first palette is the one for light pages.
        val colors = cpal + buffer.getInt(cpal + 8) + 4 * u16(cpal + 12)
        return (0 until u16(colr + 2)).associate { index ->
            val base = bases + 6 * index
            val first = u16(base + 2)
            u16(base) to (first until first + u16(base + 4)).map { layer ->
                val colorIndex = u16(records + 4 * layer + 2)
                Layer(
                    glyph = u16(records + 4 * layer),
                    color = if (colorIndex == 0xFFFF) null else argb(colors + 4 * colorIndex),
                )
            }
        }
    }

    /** Stored as blue, green, red, alpha. */
    private fun argb(offset: Int): Int = Integer.reverseBytes(buffer.getInt(offset))

    private fun table(name: String): Int = tables[name]?.offset ?: error("No $name table")

    private fun u16(offset: Int): Int = buffer.getShort(offset).toInt() and 0xFFFF

    companion object {
        /** The start of Unicode's private use area. */
        const val GLYPH_BASE = 0xE000
        private const val CHARACTER_MAP_SIZE = 44

        private fun shorts(target: ByteBuffer, vararg values: Int) {
            values.forEach { target.putShort(it.toShort()) }
        }
    }
}
