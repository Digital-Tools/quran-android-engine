package com.quranengine.data.batchdownloader

import com.quranengine.core.utilities.features.RelativeFilePath
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumeAfterRestartTest {
    @Test
    fun `a download saved as running is started again after a restart`() = runBlocking {
        val request = DownloadRequest("https://example.org/mushaf.zip", RelativeFilePath("mushaf.zip"))
        // What the database holds when the app is closed mid-download.
        val saved = DownloadBatch(1, listOf(Download(taskId = 1, request = request, batchId = 1)))
        val persistence = object : DownloadsPersistence {
            override suspend fun retrieveAll() = listOf(saved)
            override suspend fun insert(batch: DownloadBatchRequest) = error("not used")
            override suspend fun update(downloads: List<Download>) = Unit
            override suspend fun delete(batchIds: List<Long>) = Unit
        }
        val started = mutableListOf<DownloadRequest>()

        DownloadBatchDataController(maxSimultaneousDownloads = 1, persistence).start {
            started += it
            7 to OkHttpClient().newCall(Request.Builder().url(it.url).build())
        }

        assertEquals(listOf(request), started)
    }
}
