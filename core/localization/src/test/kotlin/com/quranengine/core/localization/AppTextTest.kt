package com.quranengine.core.localization

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test

class AppTextTest {
    @After
    fun reset() {
        AppLanguage.code = "en"
    }

    @Test
    fun englishByDefault() {
        assertThat(tr("Bookmarks")).isEqualTo("Bookmarks")
        assertThat(trf("Juz %s", 3)).isEqualTo("Juz 3")
    }

    @Test
    fun kiswahiliWhenTheHostSaysSo() {
        AppLanguage.code = "sw"
        assertThat(tr("Bookmarks")).isEqualTo("Alamisho")
        assertThat(trf("Juz %s", 3)).isEqualTo("Juzuu 3")
        assertThat(trf("Page %s", 12)).isEqualTo("Ukurasa 12")
    }

    @Test
    fun anUntranslatedWordStaysEnglish() {
        AppLanguage.code = "sw"
        assertThat(tr("Some new label")).isEqualTo("Some new label")
    }
}
