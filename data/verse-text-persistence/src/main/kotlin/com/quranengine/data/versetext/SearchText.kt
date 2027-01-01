package com.quranengine.data.versetext

import java.text.Normalizer

/**
 * Text as search compares it: lower case, without accents, tashkeel, tatweel or
 * punctuation ("Ḥunayn" is "hunayn", "Al-Lauh" is "allauh"). Arabic letters keep their hamza.
 */
internal fun String.searchNormalized(): String {
    val text = when {
        all { it.code < 0x80 || it in ARABIC } -> this
        any { it in ARABIC } -> Normalizer.normalize(this, Normalizer.Form.NFKC)
        else -> Normalizer.normalize(this, Normalizer.Form.NFKD)
    }
    val result = StringBuilder(text.length)
    var needsSpace = false
    for (char in text) {
        when {
            char == TATWEEL -> Unit
            char.isLetterOrDigit() || char == WILDCARD -> {
                if (needsSpace && result.isNotEmpty()) result.append(' ')
                needsSpace = false
                result.append(char.lowercaseChar())
            }
            char.isWhitespace() || Character.isSpaceChar(char) -> needsSpace = true
        }
    }
    return result.toString()
}

/** Whether this normalized text has [pattern] in it, where "_" stands for any one letter. */
internal fun String.containsSearchPattern(pattern: String): Boolean {
    if (pattern.isEmpty()) return false
    if (WILDCARD !in pattern) return contains(pattern)
    return (0..length - pattern.length).any { start ->
        pattern.indices.all { pattern[it] == WILDCARD || pattern[it] == this[start + it] }
    }
}

private const val TATWEEL = '\u0640'
private const val WILDCARD = '_'
private val ARABIC = '\u0600'..'\u06FF'
