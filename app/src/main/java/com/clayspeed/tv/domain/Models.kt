package com.clayspeed.tv.domain

enum class TestPhase(val label: String) {
    READY("Ready to test"),
    CONNECTING("Finding nearest server..."),
    MEASURING_LATENCY("Measuring ping..."),
    MEASURING_JITTER("Measuring jitter..."),
    MEASURING_DOWNLOAD("Testing download..."),
    MEASURING_UPLOAD("Testing upload..."),
    FINALIZING("Finalizing results..."),
    COMPLETED("Test complete"),
    CANCELLED("Test cancelled"),
    ERROR("Test interrupted");

    val isRunning: Boolean
        get() = this == CONNECTING ||
            this == MEASURING_LATENCY ||
            this == MEASURING_JITTER ||
            this == MEASURING_DOWNLOAD ||
            this == MEASURING_UPLOAD ||
            this == FINALIZING
}

enum class TestErrorType(val title: String, val message: String) {
    NO_INTERNET(
        "No Internet Connection",
        "You're not connected to the internet. Check your Wi-Fi or Ethernet connection and try again."
    ),
    SERVER_UNAVAILABLE(
        "Test Server Unavailable",
        "The measurement server could not be reached right now. Please try again in a moment."
    ),
    TIMEOUT(
        "Connection Timed Out",
        "The test took too long to respond. Your connection may be unstable or congested."
    ),
    NETWORK_CHANGED(
        "Network Changed",
        "Your TV's network connection changed during the test. Run a fresh test on the current connection."
    ),
    CONNECTION_LOST(
        "Connection Lost",
        "The connection to the test server dropped before the test finished."
    ),
    UNKNOWN(
        "Unable to Complete Test",
        "Something interrupted the speed test. Please check your connection and try again."
    )
}

data class SpeedTestServer(
    val machine: String,
    val hostname: String,
    val city: String,
    val country: String,
    val downloadUrl: String,
    val uploadUrl: String,
    val providerName: String = "M-Lab NDT7"
) {
    val displayLocation: String
        get() = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ")
            .ifBlank { hostname }
}

data class SpeedSample(
    val elapsedMs: Long,
    val mbps: Double
)

data class SpeedTestResult(
    val id: Long = 0L,
    val timestampMs: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val loadedLatencyMs: Double? = null,
    val packetRetransmissionPercent: Double? = null,
    val stabilityPercent: Double? = null,
    val connectionType: String,
    val serverLocation: String,
    val serverMachine: String,
    val providerName: String,
    val dataSaverMode: Boolean = false,
    val downloadSamples: List<SpeedSample> = emptyList(),
    val uploadSamples: List<SpeedSample> = emptyList()
)

data class SpeedTestLiveState(
    val phase: TestPhase = TestPhase.READY,
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val liveGaugeMbps: Double? = null,
    val liveGaugeFraction: Float = 0f,
    val loadedLatencyMs: Double? = null,
    val packetRetransmissionPercent: Double? = null,
    val stabilityPercent: Double? = null,
    val activeServer: SpeedTestServer? = null,
    val downloadSeries: List<SpeedSample> = emptyList(),
    val uploadSeries: List<SpeedSample> = emptyList(),
    val error: TestErrorType? = null,
    val hasCompletedAtLeastOne: Boolean = false,
    val isLiveResult: Boolean = false
)

enum class ActivityRating(val label: String) {
    SMOOTH("Smooth"),
    FAIR("Fair"),
    LIMITED("Limited")
}

data class ActivityEstimate(
    val name: String,
    val requirement: String,
    val rating: ActivityRating,
    val detail: String
)

data class NetworkSnapshot(
    val isConnected: Boolean = false,
    val isValidated: Boolean = false,
    val connectionType: String = "Unavailable",
    val wifiSsid: String = "Unavailable",
    val localIpv4: String = "Unavailable",
    val localIpv6: String = "Unavailable",
    val publicIp: String = "Tap Check to load",
    val isPublicIpLoading: Boolean = false,
    val signalStrengthDbm: Int? = null,
    val signalQualityLabel: String = "Unavailable",
    val wifiFrequencyBand: String = "Unavailable",
    val wifiLinkSpeedMbps: Int? = null,
    val dnsServers: String = "Unavailable"
)

data class AppSettings(
    val preferredServerMachine: String? = null, // null = Automatic
    val speedUnit: SpeedUnit = SpeedUnit.MBPS,
    val reduceAnimations: Boolean = false,
    val dataSaverMode: Boolean = false
)
