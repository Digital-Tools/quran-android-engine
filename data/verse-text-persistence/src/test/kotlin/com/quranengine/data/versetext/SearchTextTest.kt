package com.quranengine.data.versetext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun dropsAccentsTashkeelAndPunctuation() {
        assertEquals("hunayn", " \u1E24unayn, ".searchNormalized())
        assertEquals("in allauh almahfuz", "in  Al-Lauh Al-Mahfuz!".searchNormalized())
        assertEquals("أولئك كتاب", "أُولَٰئِكَ كتـــاب".searchNormalized())
        assertEquals("swala ya ijumaa", "Swala ya Ijumaa.".searchNormalized())
    }

    @Test
    fun underscoreStandsForOneLetter() {
        assertTrue("الحمد لله".containsSearchPattern("_لحمد"))
        assertFalse("الحمد".containsSearchPattern("_الحمد"))
        assertFalse("abc".containsSearchPattern(""))
    }
}
