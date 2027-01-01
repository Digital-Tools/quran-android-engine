package com.quranengine.ui.theme

import androidx.compose.ui.graphics.Color

private val PLACE_COLORS = listOf(Color(0xFFF59E0B), Color(0xFF34A853), Color(0xFF3B82F6))

/** The colour of a named place: gold, green or blue, in the order of `NamedPlace.Color`. */
fun placeColor(index: Int): Color = PLACE_COLORS[index % PLACE_COLORS.size]
