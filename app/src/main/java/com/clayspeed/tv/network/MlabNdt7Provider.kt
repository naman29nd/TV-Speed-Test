package com.clayspeed.tv.network

import com.clayspeed.tv.BuildConfig
import com.clayspeed.tv.domain.SpeedCalculations
import com.clayspeed.tv.domain.SpeedSample
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedTestServer
import com.clayspeed.tv.domain.TestErrorType
import com.clayspeed.tv.domain.TestPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max

class MlabNdt7Provider(
    private val httpClient: OkHttpClient = defaultClient(),
    private val locateBaseUrl: String = "https://locate.measurementlab.net",
    private val uploadDurationOverrideMs: Long? = null
) : SpeedTestProvider {

    override val providerName: String = "M-Lab NDT7"

    private val activeCall = AtomicReference<Call?>(null)
    private val activeSocket = AtomicReference<WebSocket?>(null)

    override suspend fun discoverServers(): Result<List<SpeedTestServer>> = withContext(Dispatchers.IO) {
        try {
            val url = "$locateBaseUrl/v2/nearest/ndt/ndt7?client_name=clay-tv-speedtest&client_version=${BuildConfig.VERSION_NAME}"
            val request = Request.Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Cache-Control", "no-cache, no-store")
                .header("Pragma", "no-cache")
                .header("User-Agent", "ClayTVSpeedTester/${BuildConfig.VERSION_NAME} (Android TV)")
                .build()

            val call = httpClient.newCall(request)
            activeCall.set(call)
            call.execute().use { response ->
                activeCall.compareAndSet(call, null)
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("Locate HTTP ${response.code}"))
                }
                val body = response.body?.string().orEmpty()
                val servers = parseLocateResponse(body)
                if (servers.isEmpty()) {
                    return@withContext Result.failure(IOException("No NDT7 servers available"))
                }
                Result.success(servers)
            }
        } catch (e: CancellationException) {
            activeCall.getAndSet(null)?.cancel()
            throw e
        } catch (e: Exception) {
            activeCall.compareAndSet(activeCall.get(), null)
            Result.failure(e)
        }
    }

    override suspend fun runSpeedTest(
        preferredMachine: String?,
        dataSaverMode: Boolean,
        connectionType: String,
        onProgress: (SpeedTestProgress) -> Unit
    ): SpeedTestOutcome = withContext(Dispatchers.IO) {
        try {
            onProgress(SpeedTestProgress(phase = TestPhase.CONNECTING))

            val servers = discoverServers().getOrElse { err ->
                return@withContext SpeedTestOutcome.Failure(mapException(err))
            }

            val candidates = if (!preferredMachine.isNullOrBlank()) {
                val chosen = servers.firstOrNull { it.machine == preferredMachine }
                if (chosen != null) listOf(chosen) else servers.take(3)
            } else {
                servers.take(3)
            }

            // Phase 1 & 2: Application-layer HTTPS RTT + Jitter (with automatic server fallback if Auto)
            var server = candidates.first()
            var rtts: List<Double> = emptyList()
            var lastProbeError: Exception? = null
            val probeCount = if (dataSaverMode) 8 else 10

            for (candidate in candidates) {
                try {
                    server = candidate
                    onProgress(SpeedTestProgress(phase = TestPhase.MEASURING_LATENCY, server = server))
                    rtts = measureLatencyAndJitter(
                        hostname = server.hostname,
                        probeCount = probeCount,
                        onLatencySample = { medianSoFar ->
                            onProgress(
                                SpeedTestProgress(
                                    phase = TestPhase.MEASURING_LATENCY,
                                    server = server,
                                    pingMs = medianSoFar
                                )
                            )
                        },
                        onJitterPhase = { medianPing, jitterSoFar ->
                            onProgress(
                                SpeedTestProgress(
                                    phase = TestPhase.MEASURING_JITTER,
                                    server = server,
                                    pingMs = medianPing,
                                    jitterMs = jitterSoFar
                                )
                            )
                        }
                    )
                    lastProbeError = null
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastProbeError = e
                }
            }

            if (lastProbeError != null) {
                throw lastProbeError
            }

            val finalPing = SpeedCalculations.computeMedianMs(rtts)
            val finalJitter = SpeedCalculations.computeJitterMs(rtts)

            // Phase 3: Download Throughput (NDT7 server -> client)
            val downloadMaxMs = if (dataSaverMode) 5_200L else 10_500L
            onProgress(
                SpeedTestProgress(
                    phase = TestPhase.MEASURING_DOWNLOAD,
                    server = server,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    liveGaugeMbps = 0.0
                )
            )
            val downloadMetrics = runDownloadPhase(
                downloadUrl = server.downloadUrl,
                maxDurationMs = downloadMaxMs
            ) { liveMbps, samples, loadedRtt, retransPct ->
                onProgress(
                    SpeedTestProgress(
                        phase = TestPhase.MEASURING_DOWNLOAD,
                        server = server,
                        pingMs = finalPing,
                        jitterMs = finalJitter,
                        downloadMbps = liveMbps,
                        liveGaugeMbps = liveMbps,
                        loadedLatencyMs = loadedRtt,
                        packetRetransmissionPercent = retransPct,
                        downloadSamples = samples
                    )
                )
            }

            // Phase 4: Upload Throughput (client -> NDT7 server)
            val uploadMaxMs = uploadDurationOverrideMs ?: if (dataSaverMode) 5_000L else 10_000L
            onProgress(
                SpeedTestProgress(
                    phase = TestPhase.MEASURING_UPLOAD,
                    server = server,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    downloadMbps = downloadMetrics.finalMbps,
                    liveGaugeMbps = 0.0,
                    loadedLatencyMs = downloadMetrics.loadedLatencyMs,
                    packetRetransmissionPercent = downloadMetrics.retransmissionPercent,
                    downloadSamples = downloadMetrics.samples
                )
            )
            val uploadMetrics = runUploadPhase(
                uploadUrl = server.uploadUrl,
                durationMs = uploadMaxMs
            ) { liveMbps, samples, loadedRtt, retransPct ->
                onProgress(
                    SpeedTestProgress(
                        phase = TestPhase.MEASURING_UPLOAD,
                        server = server,
                        pingMs = finalPing,
                        jitterMs = finalJitter,
                        downloadMbps = downloadMetrics.finalMbps,
                        uploadMbps = liveMbps,
                        liveGaugeMbps = liveMbps,
                        loadedLatencyMs = loadedRtt ?: downloadMetrics.loadedLatencyMs,
                        packetRetransmissionPercent = retransPct ?: downloadMetrics.retransmissionPercent,
                        downloadSamples = downloadMetrics.samples,
                        uploadSamples = samples
                    )
                )
            }

            onProgress(
                SpeedTestProgress(
                    phase = TestPhase.FINALIZING,
                    server = server,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    downloadMbps = downloadMetrics.finalMbps,
                    uploadMbps = uploadMetrics.finalMbps,
                    liveGaugeMbps = downloadMetrics.finalMbps,
                    loadedLatencyMs = uploadMetrics.loadedLatencyMs ?: downloadMetrics.loadedLatencyMs,
                    packetRetransmissionPercent = downloadMetrics.retransmissionPercent ?: uploadMetrics.retransmissionPercent,
                    downloadSamples = downloadMetrics.samples,
                    uploadSamples = uploadMetrics.samples
                )
            )

            val stability = SpeedCalculations.computeStabilityPercent(downloadMetrics.samples)
            val loadedLatency = listOfNotNull(
                downloadMetrics.loadedLatencyMs,
                uploadMetrics.loadedLatencyMs
            ).takeIf { it.isNotEmpty() }?.average()

            val retrans = downloadMetrics.retransmissionPercent ?: uploadMetrics.retransmissionPercent

            val result = SpeedTestResult(
                timestampMs = System.currentTimeMillis(),
                downloadMbps = downloadMetrics.finalMbps,
                uploadMbps = uploadMetrics.finalMbps,
                pingMs = finalPing,
                jitterMs = finalJitter,
                loadedLatencyMs = loadedLatency,
                packetRetransmissionPercent = retrans,
                stabilityPercent = stability,
                connectionType = connectionType,
                serverLocation = server.displayLocation,
                serverMachine = server.machine,
                providerName = providerName,
                dataSaverMode = dataSaverMode,
                downloadSamples = downloadMetrics.samples,
                uploadSamples = uploadMetrics.samples
            )

            SpeedTestOutcome.Success(result)
        } catch (e: CancellationException) {
            cancelActiveNetworkOps()
            SpeedTestOutcome.Cancelled
        } catch (e: Exception) {
            cancelActiveNetworkOps()
            SpeedTestOutcome.Failure(mapException(e))
        }
    }

    fun cancelActiveNetworkOps() {
        activeCall.getAndSet(null)?.cancel()
        activeSocket.getAndSet(null)?.cancel()
    }

    private suspend fun measureLatencyAndJitter(
        hostname: String,
        probeCount: Int,
        onLatencySample: (Double) -> Unit,
        onJitterPhase: (Double, Double) -> Unit
    ): List<Double> {
        val baseProbeUrl = if (hostname.startsWith("http://") || hostname.startsWith("https://")) {
            hostname.trimEnd('/')
        } else {
            "https://$hostname"
        }

        // Warm-up request establishes TCP + TLS socket in OkHttp's pool so subsequent HEAD probes measure 1 RTT.
        executeHeadProbe("$baseProbeUrl/?warmup=${System.nanoTime()}")

        val samples = mutableListOf<Double>()
        val splitPoint = max(4, probeCount / 2)

        for (i in 0 until probeCount) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            val rttMs = executeHeadProbe("$baseProbeUrl/?probe=${System.nanoTime()}")
            samples.add(rttMs)
            val currentMedian = SpeedCalculations.computeMedianMs(samples)
            if (i < splitPoint) {
                onLatencySample(currentMedian)
            } else {
                onJitterPhase(currentMedian, SpeedCalculations.computeJitterMs(samples))
            }
            delay(45L)
        }
        return samples
    }

    private fun executeHeadProbe(url: String): Double {
        val request = Request.Builder()
            .url(url)
            .head()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .build()

        val startNanos = System.nanoTime()
        val call = httpClient.newCall(request)
        activeCall.set(call)
        call.execute().use { response ->
            activeCall.compareAndSet(call, null)
            // Consume/close cleanly to return connection to pool
            if (!response.isSuccessful && response.code != 405 && response.code != 404) {
                throw IOException("Probe HTTP ${response.code}")
            }
        }
        val elapsedNanos = System.nanoTime() - startNanos
        return elapsedNanos / 1_000_000.0
    }

    private data class PhaseMetrics(
        val finalMbps: Double,
        val samples: List<SpeedSample>,
        val loadedLatencyMs: Double?,
        val retransmissionPercent: Double?
    )

    private suspend fun runDownloadPhase(
        downloadUrl: String,
        maxDurationMs: Long,
        onSample: (Double, List<SpeedSample>, Double?, Double?) -> Unit
    ): PhaseMetrics = coroutineScope {
        val totalBytes = AtomicLong(0L)
        val startNanos = AtomicLong(0L)
        val completed = CompletableDeferred<Unit>()
        val lastTcpRttMs = AtomicReference<Double?>(null)
        val lastRetransPct = AtomicReference<Double?>(null)

        val request = Request.Builder()
            .url(downloadUrl)
            .header("Sec-WebSocket-Protocol", NDT7_SUBPROTOCOL)
            .header("User-Agent", "ClayTVSpeedTester/${BuildConfig.VERSION_NAME}")
            .build()

        val ws = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                startNanos.compareAndSet(0L, System.nanoTime())
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                totalBytes.addAndGet(bytes.size.toLong())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseNdt7Measurement(text)?.let { m ->
                    m.rttMs?.let { lastTcpRttMs.set(it) }
                    m.retransPct?.let { lastRetransPct.set(it) }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
                completed.complete(Unit)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                completed.complete(Unit)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (totalBytes.get() > 0L && startNanos.get() > 0L &&
                    (System.nanoTime() - startNanos.get()) >= 3_000_000_000L
                ) {
                    // Server closed stream after delivering sustained data
                    completed.complete(Unit)
                } else {
                    completed.completeExceptionally(t)
                }
            }
        })
        activeSocket.set(ws)

        val samples = mutableListOf<SpeedSample>()
        val recentHistory = ArrayDeque<Pair<Long, Long>>() // (nanos, cumulativeBytes)
        var smoothedGaugeMbps = 0.0

        val samplerJob = launch {
            while (isActive && !completed.isCompleted) {
                delay(200L)
                val t0 = startNanos.get()
                if (t0 <= 0L) continue
                val now = System.nanoTime()
                val elapsedNs = now - t0
                val bytes = totalBytes.get()

                recentHistory.addLast(now to bytes)
                while (recentHistory.size > 10 && (now - recentHistory.first().first) > 2_000_000_000L) {
                    recentHistory.removeFirst()
                }

                val windowMbps = if (recentHistory.size >= 2) {
                    val oldest = recentHistory.first()
                    val dt = now - oldest.first
                    val db = bytes - oldest.second
                    if (dt > 100_000_000L && db >= 0L) {
                        SpeedCalculations.bytesToMbps(db, dt)
                    } else {
                        SpeedCalculations.bytesToMbps(bytes, elapsedNs)
                    }
                } else {
                    SpeedCalculations.bytesToMbps(bytes, elapsedNs)
                }

                // Gentle EMA smoothing keeps the live speedometer needle steady without altering stored accuracy
                smoothedGaugeMbps = if (smoothedGaugeMbps <= 0.0) {
                    windowMbps
                } else {
                    smoothedGaugeMbps * 0.78 + windowMbps * 0.22
                }

                val elapsedMs = elapsedNs / 1_000_000L
                samples.add(SpeedSample(elapsedMs, windowMbps))
                onSample(smoothedGaugeMbps, samples.toList(), lastTcpRttMs.get(), lastRetransPct.get())

                if (elapsedMs >= maxDurationMs) {
                    ws.close(1000, "duration reached")
                    completed.complete(Unit)
                    break
                }
            }
        }

        val timeoutJob = launch {
            delay(maxDurationMs + 4_000L)
            if (!completed.isCompleted) {
                ws.close(1000, "safety timeout")
                if (totalBytes.get() > 0L) {
                    completed.complete(Unit)
                } else {
                    completed.completeExceptionally(SocketTimeoutException("Download timed out"))
                }
            }
        }

        try {
            completed.await()
        } finally {
            samplerJob.cancel()
            timeoutJob.cancel()
            activeSocket.compareAndSet(ws, null)
            ws.cancel()
        }

        val t0 = startNanos.get()
        val finalElapsedNs = if (t0 > 0L) (System.nanoTime() - t0) else 0L
        val finalMbps = SpeedCalculations.bytesToMbps(totalBytes.get(), finalElapsedNs)
        PhaseMetrics(
            finalMbps = finalMbps,
            samples = samples.toList(),
            loadedLatencyMs = lastTcpRttMs.get(),
            retransmissionPercent = lastRetransPct.get()
        )
    }

    private suspend fun runUploadPhase(
        uploadUrl: String,
        durationMs: Long,
        onSample: (Double, List<SpeedSample>, Double?, Double?) -> Unit
    ): PhaseMetrics = coroutineScope {
        val opened = CompletableDeferred<WebSocket>()
        val closed = CompletableDeferred<Unit>()
        val startNanos = AtomicLong(0L)
        val totalQueuedBytes = AtomicLong(0L)
        val serverConfirmedBytes = AtomicLong(0L)
        val serverElapsedUs = AtomicLong(0L)
        val lastTcpRttMs = AtomicReference<Double?>(null)
        val lastRetransPct = AtomicReference<Double?>(null)

        val request = Request.Builder()
            .url(uploadUrl)
            .header("Sec-WebSocket-Protocol", NDT7_SUBPROTOCOL)
            .header("User-Agent", "ClayTVSpeedTester/${BuildConfig.VERSION_NAME}")
            .build()

        val ws = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                startNanos.compareAndSet(0L, System.nanoTime())
                opened.complete(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseNdt7Measurement(text)?.let { m ->
                    m.rttMs?.let { lastTcpRttMs.set(it) }
                    m.retransPct?.let { lastRetransPct.set(it) }
                    if (m.appNumBytes != null && m.appNumBytes > 0L) {
                        serverConfirmedBytes.set(m.appNumBytes)
                    } else if (m.tcpBytesReceived != null && m.tcpBytesReceived > 0L) {
                        serverConfirmedBytes.set(m.tcpBytesReceived)
                    }
                    if (m.appElapsedUs != null && m.appElapsedUs > 0L) {
                        serverElapsedUs.set(m.appElapsedUs)
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
                closed.complete(Unit)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                closed.complete(Unit)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!opened.isCompleted) {
                    opened.completeExceptionally(t)
                }
                if (totalQueuedBytes.get() > 0L && startNanos.get() > 0L &&
                    (System.nanoTime() - startNanos.get()) >= 3_000_000_000L
                ) {
                    closed.complete(Unit)
                } else {
                    closed.completeExceptionally(t)
                }
            }
        })
        activeSocket.set(ws)

        // Single reusable 64 KB buffer; no large memory allocations per frame
        val chunkPayload = ByteString.of(*ByteArray(65_536) { idx -> (idx and 0x7F).toByte() })
        val smallChunk = ByteString.of(*ByteArray(16_384) { idx -> (idx and 0x7F).toByte() })

        val samples = mutableListOf<SpeedSample>()
        val recentHistory = ArrayDeque<Pair<Long, Long>>()
        var smoothedUploadMbps = 0.0

        val socket = try {
            opened.await()
        } catch (e: Exception) {
            activeSocket.compareAndSet(ws, null)
            ws.cancel()
            throw e
        }

        val writerJob = launch {
            val maxQueueBytes = 1_048_576L // 1 MB backpressure cap prevents measuring RAM buffer speed
            var sentFrames = 0
            while (isActive && !closed.isCompleted) {
                val elapsedMs = (System.nanoTime() - startNanos.get()) / 1_000_000L
                if (elapsedMs >= durationMs) break

                if (socket.queueSize() < maxQueueBytes) {
                    val payload = if (sentFrames < 8) smallChunk else chunkPayload
                    if (socket.send(payload)) {
                        totalQueuedBytes.addAndGet(payload.size.toLong())
                        sentFrames++
                    } else {
                        delay(5L)
                    }
                } else {
                    delay(5L)
                }
            }
            socket.close(1000, "upload complete")
        }

        val samplerJob = launch {
            while (isActive && !closed.isCompleted) {
                delay(200L)
                val t0 = startNanos.get()
                if (t0 <= 0L) continue
                val now = System.nanoTime()
                val elapsedNs = now - t0
                val elapsedMs = elapsedNs / 1_000_000L

                val confirmed = serverConfirmedBytes.get()
                val approxWireBytes = (totalQueuedBytes.get() - socket.queueSize()).coerceAtLeast(0L)
                val effectiveBytes = if (confirmed > 0L) confirmed else approxWireBytes

                recentHistory.addLast(now to effectiveBytes)
                while (recentHistory.size > 10 && (now - recentHistory.first().first) > 2_000_000_000L) {
                    recentHistory.removeFirst()
                }

                val windowMbps = if (recentHistory.size >= 2) {
                    val oldest = recentHistory.first()
                    val dt = now - oldest.first
                    val db = effectiveBytes - oldest.second
                    if (dt > 120_000_000L && db > 0L) {
                        SpeedCalculations.bytesToMbps(db, dt)
                    } else {
                        SpeedCalculations.bytesToMbps(effectiveBytes, elapsedNs)
                    }
                } else {
                    SpeedCalculations.bytesToMbps(effectiveBytes, elapsedNs)
                }

                smoothedUploadMbps = if (smoothedUploadMbps <= 0.0) {
                    windowMbps
                } else {
                    smoothedUploadMbps * 0.78 + windowMbps * 0.22
                }

                samples.add(SpeedSample(elapsedMs, windowMbps))
                onSample(smoothedUploadMbps, samples.toList(), lastTcpRttMs.get(), lastRetransPct.get())

                if (elapsedMs >= durationMs + 1_500L) {
                    break
                }
            }
        }

        val timeoutJob = launch {
            delay(durationMs + 4_000L)
            if (!closed.isCompleted) {
                socket.cancel()
                closed.complete(Unit)
            }
        }

        try {
            writerJob.join()
            // Brief window for server's final TCPInfo/AppInfo ack before closing wait finishes
            withContext(Dispatchers.IO) {
                val waitDeadline = System.nanoTime() + 600_000_000L
                while (!closed.isCompleted && System.nanoTime() < waitDeadline) {
                    delay(40L)
                }
            }
        } finally {
            writerJob.cancel()
            samplerJob.cancel()
            timeoutJob.cancel()
            activeSocket.compareAndSet(socket, null)
            socket.cancel()
        }

        val totalElapsedNs = (System.nanoTime() - startNanos.get()).coerceAtLeast(1L)
        val serverBytes = serverConfirmedBytes.get()
        val serverNs = serverElapsedUs.get() * 1_000L

        val finalMbps = if (serverBytes > 0L && serverNs > 500_000_000L) {
            SpeedCalculations.bytesToMbps(serverBytes, serverNs)
        } else {
            val wireBytes = (totalQueuedBytes.get() - socket.queueSize()).coerceAtLeast(0L)
            SpeedCalculations.bytesToMbps(wireBytes, totalElapsedNs)
        }

        PhaseMetrics(
            finalMbps = finalMbps,
            samples = samples.toList(),
            loadedLatencyMs = lastTcpRttMs.get(),
            retransmissionPercent = lastRetransPct.get()
        )
    }

    internal data class Ndt7Measurement(
        val appNumBytes: Long?,
        val appElapsedUs: Long?,
        val tcpBytesReceived: Long?,
        val rttMs: Double?,
        val retransPct: Double?
    )

    internal fun parseNdt7Measurement(jsonText: String): Ndt7Measurement? {
        return try {
            val root = JSONObject(jsonText)
            val appInfo = root.optJSONObject("AppInfo")
            val tcpInfo = root.optJSONObject("TCPInfo")

            val appNumBytes = appInfo?.optLong("NumBytes", -1L)?.takeIf { it >= 0L }
            val appElapsedUs = appInfo?.optLong("ElapsedTime", -1L)?.takeIf { it > 0L }
            val tcpBytesReceived = tcpInfo?.optLong("BytesReceived", -1L)?.takeIf { it >= 0L }

            val rttUs = tcpInfo?.optLong("RTT", -1L)?.takeIf { it > 0L }
            val rttMs = rttUs?.let { it / 1_000.0 }

            val bytesSent = tcpInfo?.optLong("BytesSent", -1L) ?: -1L
            val bytesRetrans = tcpInfo?.optLong("BytesRetrans", -1L) ?: -1L
            val retransPct = SpeedCalculations.computeRetransmissionPercent(bytesSent, bytesRetrans)

            Ndt7Measurement(
                appNumBytes = appNumBytes,
                appElapsedUs = appElapsedUs,
                tcpBytesReceived = tcpBytesReceived,
                rttMs = rttMs,
                retransPct = retransPct
            )
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseLocateResponse(jsonText: String): List<SpeedTestServer> {
        val root = JSONObject(jsonText)
        val results = root.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<SpeedTestServer>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val machine = item.optString("machine")
            val hostname = item.optString("hostname", machine)
            val loc = item.optJSONObject("location")
            val city = loc?.optString("city").orEmpty()
            val country = loc?.optString("country").orEmpty()
            val urls = item.optJSONObject("urls") ?: continue
            val dl = urls.optString("wss:///ndt/v7/download").ifBlank {
                urls.optString("ws:///ndt/v7/download")
            }
            val ul = urls.optString("wss:///ndt/v7/upload").ifBlank {
                urls.optString("ws:///ndt/v7/upload")
            }
            if (machine.isNotBlank() && dl.isNotBlank() && ul.isNotBlank()) {
                list.add(
                    SpeedTestServer(
                        machine = machine,
                        hostname = hostname,
                        city = city,
                        country = country,
                        downloadUrl = dl,
                        uploadUrl = ul,
                        providerName = providerName
                    )
                )
            }
        }
        return list
    }

    private fun mapException(t: Throwable): TestErrorType {
        return when (t) {
            is SocketTimeoutException -> TestErrorType.TIMEOUT
            is UnknownHostException -> TestErrorType.SERVER_UNAVAILABLE
            is IOException -> {
                val msg = t.message.orEmpty().lowercase()
                when {
                    "timeout" in msg -> TestErrorType.TIMEOUT
                    "locate" in msg || "unavailable" in msg -> TestErrorType.SERVER_UNAVAILABLE
                    "reset" in msg || "closed" in msg || "broken pipe" in msg -> TestErrorType.CONNECTION_LOST
                    else -> TestErrorType.SERVER_UNAVAILABLE
                }
            }
            else -> TestErrorType.UNKNOWN
        }
    }

    companion object {
        const val NDT7_SUBPROTOCOL = "net.measurementlab.ndt.v7"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }
}
