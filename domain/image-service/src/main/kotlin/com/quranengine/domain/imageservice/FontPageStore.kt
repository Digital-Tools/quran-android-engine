package com.quranengine.domain.imageservice

import android.graphics.Typeface
import com.quranengine.model.qurankit.Page
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * The page fonts of Quran Foundation's mushafs. Each one is loaded from their
 * own address when its page is first opened and then kept; the other pages
 * follow quietly while [mayPrefetch] (Wi-Fi), so that the mushaf also works
 * offline. Mirrors quran-ios `FontPageStore`.
 *
 * @param directory the mushaf's own folder; see [LAYOUT_FILE].
 */
class FontPageStore(
    private val directory: File,
    private val scope: CoroutineScope,
    private val mayPrefetch: () -> Boolean,
    private val prefetchPauseMillis: Long = 400,
    private val load: (String) -> ByteArray = ::download,
) {
    private val layoutFile = File(directory, LAYOUT_FILE)
    private val fontsDirectory = File(directory, "fonts")
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val layoutLock = Mutex()
    private var layout: Pair<Long, FontPageLayout>? = null
    private var prefetch: Job? = null

    suspend fun render(page: Page, renderer: FontPageRenderer): FontPageRenderer.Result =
        withContext(Dispatchers.IO) {
            val fonts = FontPageRenderer.Fonts(
                page = pageFont(page.pageNumber),
                firstPage = pageFont(1),
                suraNames = Typeface.createFromFile(fontFile(SURA_NAMES)),
            )
            val result = renderer.render(page, layout(), fonts)
            startPrefetch(from = page.pageNumber)
            result
        }

    @Synchronized
    fun startPrefetch(from: Int): Job? {
        if (prefetch?.isActive == true) return prefetch
        // The pages around the open one first.
        val missing = (1..PAGE_COUNT).sortedBy { abs(it - from) }.map(::pageFontName).filter { !file(it).isFile }
        if (missing.isEmpty() || !mayPrefetch()) return null
        return scope.launch(Dispatchers.IO) {
            for (name in missing) {
                // Another mushaf was chosen: this one's folder is gone.
                if (!mayPrefetch() || !layoutFile.isFile) return@launch
                try {
                    fontFile(name)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Tried again when the next page is opened.
                    Timber.w(e, "Quran fonts: stopped loading at %s", name)
                    return@launch
                }
                delay(prefetchPauseMillis)
            }
        }.also { prefetch = it }
    }

    private suspend fun layout(): FontPageLayout = layoutLock.withLock {
        val modified = layoutFile.lastModified()
        layout?.takeIf { it.first == modified }?.second
            ?: FontPageLayout.read(layoutFile).also { layout = modified to it }
    }

    private suspend fun pageFont(page: Int): FontPageRenderer.PageFont {
        val font = LayeredFont(fontFile(pageFontName(page)).readBytes())
        // Android 7 can only read a font from a file; it stays readable to the
        // typeface after the file is deleted.
        val file = File.createTempFile("page", ".ttf", fontsDirectory)
        try {
            file.writeBytes(font.drawableFont())
            return FontPageRenderer.PageFont(font, Typeface.createFromFile(file))
        } finally {
            file.delete()
        }
    }

    internal suspend fun fontFile(name: String): File = locks.getOrPut(name) { Mutex() }.withLock {
        val file = file(name)
        if (file.isFile) return@withLock file
        val data = load(if (name == SURA_NAMES) "$HOST/surah-names/v1/$name" else "$HOST/hafs/v4/colrv1/ttf/$name")
        if (!isFont(data)) throw IOException("Not a font: $name")
        if (!layoutFile.isFile) throw IOException("The mushaf was removed")
        fontsDirectory.mkdirs()
        val part = File(fontsDirectory, "$name.part")
        part.writeBytes(data)
        if (!part.renameTo(file)) throw IOException("Could not save $name")
        file
    }

    private fun file(name: String) = File(fontsDirectory, name)

    companion object {
        const val LAYOUT_FILE = "images_1280/layout.json"
        private const val HOST = "https://verses.quran.foundation/fonts/quran"
        private const val SURA_NAMES = "sura_names.ttf"
        private const val PAGE_COUNT = 604

        private fun pageFontName(page: Int) = "p$page.ttf"

        /** TrueType files start with 00 01 00 00. */
        private fun isFont(data: ByteArray): Boolean =
            data.size > 1000 && data[0].toInt() == 0 && data[1].toInt() == 1 && data[2].toInt() == 0 && data[3].toInt() == 0

        private fun download(url: String): ByteArray {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            try {
                if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode} for $url")
                val expected = connection.contentLength
                val data = connection.inputStream.use { it.readBytes() }
                if (expected > 0 && data.size != expected) throw IOException("Cut short: $url")
                return data
            } finally {
                connection.disconnect()
            }
        }
    }
}
