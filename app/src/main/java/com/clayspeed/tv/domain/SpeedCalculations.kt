package com.clayspeed.tv.domain

import kotlin.math.abs
import kotlin.math.sqrt

object SpeedCalculations {

    /**
     * Converts actual transferred bytes and monotonic elapsed nanoseconds to Megabits per second (SI: 10^6 bps).
     */
    fun bytesToMbps(bytes: Long, elapsedNanos: Long): Double {
        if (bytes <= 0L || elapsedNanos <= 0L) return 0.0
        val seconds = elapsedNanos / 1_000_000_000.0
        return (bytes * 8.0) / (seconds * 1_000_000.0)
    }

    /**
     * Median RTT in milliseconds from valid positive samples.
     */
    fun computeMedianMs(samplesMs: List<Double>): Double {
        val valid = samplesMs.filter { it > 0.0 && it.isFinite() }.sorted()
        if (valid.isEmpty()) return 0.0
        val mid = valid.size / 2
        return if (valid.size % 2 == 1) {
            valid[mid]
        } else {
            (valid[mid - 1] + valid[mid]) / 2.0
        }
    }

    /**
     * Mean absolute consecutive RTT variation (jitter) in milliseconds.
     */
    fun computeJitterMs(samplesMs: List<Double>): Double {
        val valid = samplesMs.filter { it > 0.0 && it.isFinite() }
        if (valid.size < 2) return 0.0
        var sumDiff = 0.0
        for (i in 1 until valid.size) {
            sumDiff += abs(valid[i] - valid[i - 1])
        }
        return sumDiff / (valid.size - 1)
    }

    /**
     * Connection stability score (0..100%) derived from Coefficient of Variation of steady-state throughput samples.
     * Excludes the initial 1500ms TCP slow-start ramp when sufficient samples exist.
     */
    fun computeStabilityPercent(samples: List<SpeedSample>): Double? {
        val steady = samples.filter { it.elapsedMs >= 1500L && it.mbps > 0.0 }
            .ifEmpty { samples.filter { it.mbps > 0.0 } }
        if (steady.size < 3) return null

        val mean = steady.map { it.mbps }.average()
        if (mean <= 0.0) return null
        val variance = steady.sumOf { (it.mbps - mean) * (it.mbps - mean) } / steady.size
        val cv = sqrt(variance) / mean
        return ((1.0 - cv).coerceIn(0.0, 1.0) * 100.0)
    }

    fun computeRetransmissionPercent(bytesSent: Long, bytesRetrans: Long): Double? {
        if (bytesSent <= 0L || bytesRetrans < 0L) return null
        return ((bytesRetrans.toDouble() / bytesSent.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    /**
     * Transparent, documented capability estimates based on measured TV throughput and latency.
     */
    fun evaluateActivityEstimates(
        downloadMbps: Double,
        uploadMbps: Double,
        pingMs: Double,
        jitterMs: Double
    ): List<ActivityEstimate> {
        val hd = when {
            downloadMbps >= 5.0 -> ActivityEstimate(
                "HD Streaming (1080p)",
                "5+ Mbps download",
                ActivityRating.SMOOTH,
                "Enough headroom for crisp 1080p streaming."
            )
            downloadMbps >= 3.0 -> ActivityEstimate(
                "HD Streaming (1080p)",
                "5+ Mbps download",
                ActivityRating.FAIR,
                "May buffer briefly on high-bitrate streams."
            )
            else -> ActivityEstimate(
                "HD Streaming (1080p)",
                "5+ Mbps download",
                ActivityRating.LIMITED,
                "Below typical 1080p bitrate; 720p is safer."
            )
        }

        val uhd = when {
            downloadMbps >= 25.0 -> ActivityEstimate(
                "4K Ultra HD",
                "25+ Mbps download",
                ActivityRating.SMOOTH,
                "Supports 4K HDR streams comfortably."
            )
            downloadMbps >= 15.0 -> ActivityEstimate(
                "4K Ultra HD",
                "25+ Mbps download",
                ActivityRating.FAIR,
                "Close to 4K minimum; busy household traffic may buffer."
            )
            else -> ActivityEstimate(
                "4K Ultra HD",
                "25+ Mbps download",
                ActivityRating.LIMITED,
                "Better suited for HD (1080p) playback."
            )
        }

        val gaming = when {
            pingMs <= 45.0 && jitterMs <= 15.0 && downloadMbps >= 5.0 && uploadMbps >= 2.0 -> ActivityEstimate(
                "Online & Cloud Gaming",
                "<45 ms ping, <15 ms jitter",
                ActivityRating.SMOOTH,
                "Low delay and steady response for fast gameplay."
            )
            pingMs <= 90.0 && jitterMs <= 30.0 && downloadMbps >= 3.0 -> ActivityEstimate(
                "Online & Cloud Gaming",
                "<45 ms ping, <15 ms jitter",
                ActivityRating.FAIR,
                "Playable for casual titles; slight input lag possible."
            )
            else -> ActivityEstimate(
                "Online & Cloud Gaming",
                "<45 ms ping, <15 ms jitter",
                ActivityRating.LIMITED,
                "High latency or jitter may cause noticeable lag."
            )
        }

        val calls = when {
            downloadMbps >= 8.0 && uploadMbps >= 4.0 && pingMs <= 80.0 -> ActivityEstimate(
                "Video Calls",
                "8 down / 4 up Mbps",
                ActivityRating.SMOOTH,
                "Clear HD video and steady audio."
            )
            downloadMbps >= 3.0 && uploadMbps >= 1.5 && pingMs <= 150.0 -> ActivityEstimate(
                "Video Calls",
                "8 down / 4 up Mbps",
                ActivityRating.FAIR,
                "Adequate for standard calls; keep camera load light."
            )
            else -> ActivityEstimate(
                "Video Calls",
                "8 down / 4 up Mbps",
                ActivityRating.LIMITED,
                "Limited upload or high delay may freeze video."
            )
        }

        val browsing = when {
            downloadMbps >= 3.0 && pingMs <= 150.0 -> ActivityEstimate(
                "General Browsing & Apps",
                "3+ Mbps download",
                ActivityRating.SMOOTH,
                "App stores, thumbnails, and updates load quickly."
            )
            downloadMbps >= 1.0 -> ActivityEstimate(
                "General Browsing & Apps",
                "3+ Mbps download",
                ActivityRating.FAIR,
                "Pages and app menus may load at a moderate pace."
            )
            else -> ActivityEstimate(
                "General Browsing & Apps",
                "3+ Mbps download",
                ActivityRating.LIMITED,
                "Very slow throughput detected on this connection."
            )
        }

        return listOf(hd, uhd, gaming, calls, browsing)
    }

    fun qualitySummary(downloadMbps: Double, uploadMbps: Double, pingMs: Double, jitterMs: Double): Pair<String, String> {
        return when {
            downloadMbps >= 100.0 && uploadMbps >= 20.0 && pingMs <= 40.0 && jitterMs <= 15.0 ->
                "Excellent Connection" to "Your TV has fast throughput and low delay for 4K streaming, cloud gaming, and large app updates."
            downloadMbps >= 30.0 && uploadMbps >= 8.0 && pingMs <= 75.0 ->
                "Good Connection" to "Solid speed and responsiveness for 4K streaming and everyday TV use."
            downloadMbps >= 10.0 && pingMs <= 120.0 ->
                "Fair Connection" to "Comfortable for HD streaming and normal browsing; heavy 4K or multi-device usage may slow down."
            else ->
                "Constrained Connection" to "Speeds or latency are currently limited. Moving closer to your router, using 5 GHz Wi-Fi, or plugging in Ethernet may help."
        }
    }
}
