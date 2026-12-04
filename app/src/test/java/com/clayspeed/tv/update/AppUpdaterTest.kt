package com.clayspeed.tv.update

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class AppUpdaterTest {

    private lateinit var server: MockWebServer
    private lateinit var updater: AppUpdater
    private lateinit var tempCacheDir: File

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        updater = AppUpdater(
            httpClient = OkHttpClient(),
            apiBaseUrl = server.url("").toString().trimEnd('/')
        )
        tempCacheDir = createTempDirectory("updater-test").toFile()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
        tempCacheDir.deleteRecursively()
    }

    @Test
    fun isNewerVersion_handlesSemverAndPrefixes() {
        assertTrue(AppUpdater.isNewerVersion("v1.1.0", "1.0.0"))
        assertTrue(AppUpdater.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(AppUpdater.isNewerVersion("V2.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("v1.1.0", "1.1.0-debug"))
        assertFalse(AppUpdater.isNewerVersion("v1.0.0", "1.1.0"))
        assertFalse(AppUpdater.isNewerVersion("invalid", "1.0.0"))
    }

    @Test
    fun checkForUpdate_andDownloadApk_streamAndCleanPartFiles() = runBlocking {
        val baseUrl = server.url("").toString().trimEnd('/')
        val fakeApkBytes = ByteArray(65_536) { (it and 0x7F).toByte() }

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/repos/naman29nd/TV-Speed-Test/releases/latest" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "tag_name": "v1.2.0",
                              "name": "TV Speed Test v1.2.0",
                              "draft": false,
                              "body": "- Added top update banner\n- Fixed popup D-pad focus trap",
                              "assets": [
                                {
                                  "name": "other-file.zip",
                                  "size": 100,
                                  "browser_download_url": "$baseUrl/other.zip"
                                },
                                {
                                  "name": "tv-speed-test.apk",
                                  "size": ${fakeApkBytes.size},
                                  "browser_download_url": "$baseUrl/download/tv-speed-test.apk"
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    "/download/tv-speed-test.apk" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(Buffer().write(fakeApkBytes))
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        // Same or newer local version returns null
        assertNull(updater.checkForUpdate("1.2.0"))

        // Older local version returns full AppUpdateInfo preferring tv-speed-test.apk
        val info = updater.checkForUpdate("1.1.0")
        assertNotNull(info)
        assertEquals("1.2.0", info!!.versionName)
        assertEquals("TV Speed Test v1.2.0", info.releaseTitle)
        assertTrue(info.changelog.contains("Fixed popup D-pad focus trap"))

        val progressUpdates = mutableListOf<Int>()
        val downloaded = updater.downloadApk(info, tempCacheDir) { pct ->
            progressUpdates.add(pct)
        }
        assertTrue(downloaded.exists())
        assertEquals(fakeApkBytes.size.toLong(), downloaded.length())
        assertEquals(100, progressUpdates.last())
        assertFalse(File(downloaded.parentFile, downloaded.name + ".part").exists())
    }
}
