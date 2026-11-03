package com.quranengine.core.localization

import java.util.Locale

/**
 * The host app's own language for the reader's words. Mizan passes its in-app
 * language with the intent that opens the reader (QuranHostContract), so the
 * reader follows the app rather than the phone (a Kiswahili app on an English
 * phone shows a Kiswahili reader). English unless the host says otherwise.
 */
object AppLanguage {
    @Volatile
    var code: String = "en"
}

/**
 * The reader's UI words are written in English in the code; [tr] gives them in
 * the host's language when there is a translation, else the English. Keys are
 * the English text itself, so an untranslated word simply stays English.
 */
fun tr(english: String): String = when (AppLanguage.code) {
    "sw" -> swahiliText[english] ?: english
    else -> english
}

/** [tr] for a format pattern ("Juz %s"), then filled in. */
fun trf(englishPattern: String, vararg args: Any): String =
    String.format(Locale.US, tr(englishPattern), *args)
