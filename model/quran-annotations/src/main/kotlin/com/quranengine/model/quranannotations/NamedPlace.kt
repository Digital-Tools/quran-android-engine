package com.quranengine.model.quranannotations

import com.quranengine.model.qurankit.Page

/** A bookmark with a name of its own that moves with the reader: "Khitma", "Review". */
data class NamedPlace(
    val id: String,
    val name: String,
    val color: Color,
    val page: Page,
) {
    enum class Color { GOLD, GREEN, BLUE }
}
