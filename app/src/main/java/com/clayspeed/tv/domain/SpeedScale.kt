package com.clayspeed.tv.domain

import kotlin.math.roundToInt

enum class SpeedUnit(val label: String) {
    MBPS("Mbps"),
    GBPS("Gbps"),
    MB_PER_SEC("MB/s");

    fun formatValue(mbps: Double): String {
        if (mbps <= 0.0) return "0"
        return when (this) {
            MBPS -> when {
                mbps >= 100.0 -> mbps.roundToInt().toString()
                mbps >= 10.0 -> String.format(java.util.Locale.US, "%.1f", mbps)
                else -> String.format(java.util.Locale.US, "%.2f", mbps)
            }
            GBPS -> String.format(java.util.Locale.US, "%.2f", mbps / 1000.0)
            MB_PER_SEC -> {
                val mbs = mbps / 8.0
                if (mbs >= 100.0) mbs.roundToInt().toString()
                else String.format(java.util.Locale.US, "%.1f", mbs)
            }
        }
    }
}

/**
 * Adaptive piecewise-linear scale for the 270-degree speedometer arc.
 * Represents slow (1-10 Mbps), typical (10-250 Mbps), and gigabit (250-1000+ Mbps)
 * connections cleanly without squashing low speeds or clipping high speeds.
 * Note: Numerical readout ALWAYS reflects actual measured Mbps regardless of arc scale.
 */
object SpeedScale {
    fun mbpsToFraction(mbps: Double): Float {
        if (mbps <= 0.0) return 0f
        val f = when {
            mbps <= 10.0 -> (mbps / 10.0) * 0.25
            mbps <= 50.0 -> 0.25 + ((mbps - 10.0) / 40.0) * 0.25
            mbps <= 250.0 -> 0.50 + ((mbps - 50.0) / 200.0) * 0.28
            mbps <= 1000.0 -> 0.78 + ((mbps - 250.0) / 750.0) * 0.18
            else -> 0.96 + (((mbps - 1000.0).coerceAtMost(1500.0)) / 1500.0) * 0.04
        }
        return f.toFloat().coerceIn(0f, 1f)
    }

    fun latencyMsToFraction(ms: Double): Float {
        if (ms <= 0.0) return 0f
        // Inverted/bounded scale just for subtle activity pulse during ping/jitter
        return (1.0 - (ms / 250.0)).toFloat().coerceIn(0.12f, 0.85f)
    }
}
