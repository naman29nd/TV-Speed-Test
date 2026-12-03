package com.clayspeed.tv.network

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.ByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MlabNdt7ProviderTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private lateinit var provider: MlabNdt7Provider

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient()
        provider = MlabNdt7Provider(
            httpClient = client,
            locateBaseUrl = server.url("").toString().trimEnd('/'),
            uploadDurationOverrideMs = 900L
        )
    }

    @After
    fun tearDown() {
        client.dispatcher.cancelAll()
        client.connectionPool.evictAll()
        client.dispatcher.executorService.shutdownNow()
        runCatching { server.shutdown() }
    }

    @Test
    fun parseLocateResponse_extractsServersAndUrls() {
        val json = """
            {
              "results": [
                {
                  "machine": "mlab1-bom04.measurement-lab.org",
                  "hostname": "ndt-mlab1-bom04.measurement-lab.org",
                  "location": { "city": "Mumbai", "country": "IN" },
                  "urls": {
                    "wss:///ndt/v7/download": "wss://example.org/dl?token=abc",
                    "wss:///ndt/v7/upload": "wss://example.org/ul?token=abc"
                  }
                }
              ]
            }
        """.trimIndent()
        val servers = provider.parseLocateResponse(json)
        assertEquals(1, servers.size)
        assertEquals("Mumbai, IN", servers[0].displayLocation)
        assertEquals("wss://example.org/dl?token=abc", servers[0].downloadUrl)
        assertEquals("wss://example.org/ul?token=abc", servers[0].uploadUrl)
    }

    @Test
    fun parseNdt7Measurement_extractsTcpAndAppInfo() {
        val json = """
            {
              "AppInfo": { "ElapsedTime": 1000000, "NumBytes": 12500000 },
              "TCPInfo": { "RTT": 14500, "BytesSent": 1000000, "BytesRetrans": 5000, "BytesReceived": 12400000 }
            }
        """.trimIndent()
        val parsed = provider.parseNdt7Measurement(json)!!
        assertEquals(12_500_000L, parsed.appNumBytes)
        assertEquals(1_000_000L, parsed.appElapsedUs)
        assertEquals(14.5, parsed.rttMs!!, 1e-6)
        assertEquals(0.5, parsed.retransPct!!, 1e-6)
    }

    @Test
    fun runSpeedTest_executesLocateLatencyDownloadUploadAndHandlesCancel() = runBlocking {
        val baseHttp = server.url("").toString().trimEnd('/')
        val wsBase = baseHttp.replace("http://", "ws://")

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/v2/nearest/ndt/ndt7") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "results": [{
                                "machine": "mlab1-test",
                                "hostname": "$baseHttp",
                                "location": { "city": "TestCity", "country": "US" },
                                "urls": {
                                  "ws:///ndt/v7/download": "$wsBase/ndt/v7/download",
                                  "ws:///ndt/v7/upload": "$wsBase/ndt/v7/upload"
                                }
                              }]
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/?warmup") || path.startsWith("/?probe") ->
                        MockResponse().setResponseCode(200)
                    path.startsWith("/ndt/v7/download") -> MockResponse().withWebSocketUpgrade(
                        object : WebSocketListener() {
                            override fun onOpen(webSocket: WebSocket, response: Response) {
                                val payload = ByteString.of(*ByteArray(32_768) { 1 })
                                repeat(40) { webSocket.send(payload) }
                                webSocket.send("""{"TCPInfo":{"RTT":12000,"BytesSent":100000,"BytesRetrans":100}}""")
                                webSocket.close(1000, "done")
                            }
                        }
                    )
                    path.startsWith("/ndt/v7/upload") -> MockResponse().withWebSocketUpgrade(
                        object : WebSocketListener() {
                            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                                webSocket.send("""{"AppInfo":{"ElapsedTime":1000000,"NumBytes":2500000}}""")
                            }

                            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                                webSocket.close(code, reason)
                            }
                        }
                    )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val phases = mutableListOf<String>()
        val outcome = provider.runSpeedTest(
            preferredMachine = null,
            dataSaverMode = true,
            connectionType = "Ethernet"
        ) { progress ->
            phases.add(progress.phase.name)
        }

        assertTrue("Expected Success outcome, got $outcome", outcome is SpeedTestOutcome.Success)
        val result = (outcome as SpeedTestOutcome.Success).result
        assertTrue(result.downloadMbps > 0.0)
        assertTrue(result.uploadMbps > 0.0)
        assertTrue(result.pingMs > 0.0)
        assertEquals("TestCity, US", result.serverLocation)
        assertTrue(phases.contains("CONNECTING"))
        assertTrue(phases.contains("MEASURING_LATENCY"))
        assertTrue(phases.contains("MEASURING_DOWNLOAD"))
        assertTrue(phases.contains("MEASURING_UPLOAD"))

        // Verify cancellation leaves no hanging jobs
        val job = launch {
            provider.runSpeedTest(null, false, "Wi-Fi") {}
        }
        delay(80L)
        provider.cancelActiveNetworkOps()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
    }
}
