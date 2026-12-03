package com.clayspeed.tv.network

import com.clayspeed.tv.domain.SpeedSample
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedTestServer
import com.clayspeed.tv.domain.TestErrorType
import com.clayspeed.tv.domain.TestPhase

data class SpeedTestProgress(
    val phase: TestPhase,
    val server: SpeedTestServer? = null,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val liveGaugeMbps: Double? = null,
    val loadedLatencyMs: Double? = null,
    val packetRetransmissionPercent: Double? = null,
    val stabilityPercent: Double? = null,
    val downloadSamples: List<SpeedSample> = emptyList(),
    val uploadSamples: List<SpeedSample> = emptyList()
)

sealed class SpeedTestOutcome {
    data class Success(val result: SpeedTestResult) : SpeedTestOutcome()
    data class Failure(val errorType: TestErrorType) : SpeedTestOutcome()
    data object Cancelled : SpeedTestOutcome()
}

interface SpeedTestProvider {
    val providerName: String

    suspend fun discoverServers(): Result<List<SpeedTestServer>>

    suspend fun runSpeedTest(
        preferredMachine: String?,
        dataSaverMode: Boolean,
        connectionType: String,
        onProgress: (SpeedTestProgress) -> Unit
    ): SpeedTestOutcome
}
