package com.quranengine.model.qurankit

enum class Reading(val value: Int) {
    HAFS_1405(0),
    HAFS_1440(1),
    TAJWEED(2),
    HAFS_1421(3),
    HAFS_1441(4);

    val quran: Quran
        get() = when (this) {
            HAFS_1405 -> Quran.hafsMadani1405
            HAFS_1440 -> Quran.hafsMadani1440
            HAFS_1421 -> Quran.hafsMadani1440
            HAFS_1441 -> Quran.hafsMadani1440
            TAJWEED -> Quran.hafsMadani1440
        }

    /**
     * The King Fahd Complex's own pages, shown as printed: the frame, juz,
     * sura names and page number are part of the picture. Dark themes only show
     * it with light and dark swapped; the file itself is never changed. The ayah positions are Mizan's own (mizan-app
     * `scripts/cdn/mushaf_1441`): one box per ayah and line, not per word.
     * Mirrors quran-ios `Reading.usesPrintedPages`.
     */
    val usesPrintedPages: Boolean
        get() = this == HAFS_1441

    /**
     * Quran Foundation's QCF mushafs: the device draws the pages from their page
     * fonts, so there is no picture and the place of every word is known.
     * Mirrors quran-ios `Reading.usesFontPages`.
     */
    val usesFontPages: Boolean
        get() = this == TAJWEED

    val imageFileExtension: String
        get() = if (usesPrintedPages) "webp" else "png"

    companion object {
        val sortedReadings: List<Reading> = listOf(HAFS_1405, HAFS_1441, TAJWEED, HAFS_1421, HAFS_1440)

        fun fromValue(value: Int): Reading? = entries.firstOrNull { it.value == value }
    }
}
