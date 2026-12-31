package com.quranengine.domain.imageservice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections

class FontPageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val loaded = Collections.synchronizedList(mutableListOf<String>())
    private val font = ByteArray(2000).also { it[1] = 1 }
    private var wifi = true

    private fun store(answer: ByteArray = font): FontPageStore {
        File(folder.root, FontPageStore.LAYOUT_FILE).apply { parentFile!!.mkdirs(); writeText("{}") }
        return FontPageStore(folder.root, CoroutineScope(Dispatchers.IO), { wifi }, { error("not used") }, prefetchPauseMillis = 0) { url ->
            loaded += url.substringAfterLast('/')
            answer
        }
    }

    @Test
    fun `a justified line fills the page from right to left`() {
        val places = FontPageRenderer.placeWords(listOf(500f, 400f, 300f), justified = true)
        assertEquals(1584f, places.first().endInclusive, 0.01f)
        assertEquals(16f, places.last().start, 0.01f)
        assertEquals(places[0].start - places[1].endInclusive, places[1].start - places[2].endInclusive, 0.01f)
    }

    @Test
    fun `a centred line stands in the middle without gaps`() {
        val places = FontPageRenderer.placeWords(listOf(300f, 200f), justified = false)
        assertEquals(1600f, places.first().endInclusive + places.last().start, 0.01f)
        assertEquals(places[0].start, places[1].endInclusive, 0.01f)
    }

    @Test
    fun `a font is loaded once and kept`() = runBlocking {
        val store = store()
        store.fontFile("p3.ttf")
        store.fontFile("p3.ttf")
        assertEquals(listOf("p3.ttf"), loaded)
    }

    @Test
    fun `an answer that is not a font is not kept`() = runBlocking {
        val store = store(answer = "<html>".toByteArray())
        assertTrue(runCatching { store.fontFile("p3.ttf") }.isFailure)
        assertFalse(File(folder.root, "fonts/p3.ttf").exists())
    }

    @Test
    fun `the other pages follow on wifi, nearest first`() = runBlocking {
        val store = store()
        store.startPrefetch(from = 300)!!.join()
        assertEquals(604, loaded.toSet().size)
        assertEquals(setOf("p300.ttf", "p299.ttf", "p301.ttf"), loaded.take(3).toSet())
        assertNull("everything is there", store.startPrefetch(from = 1))
    }

    @Test
    fun `nothing is loaded ahead on mobile data`() {
        wifi = false
        assertNull(store().startPrefetch(from = 1))
        assertTrue(loaded.isEmpty())
    }

    @Test
    fun `a removed mushaf does not come back`() = runBlocking {
        val store = store()
        File(folder.root, FontPageStore.LAYOUT_FILE).delete()
        store.startPrefetch(from = 1)!!.join()
        assertFalse(File(folder.root, "fonts").exists())
    }
}
