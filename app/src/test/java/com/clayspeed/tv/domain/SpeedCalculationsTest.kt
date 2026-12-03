package com.clayspeed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedCalculationsTest {

    @Test
    fun bytesToMbps_calculatesExactSiMegabitsPerSecond() {
        // 12,500,000 bytes in 1 second = 100,000,000 bits/s = 100.0 Mbps
        val mbps = SpeedCalculations.bytesToMbps(12_500_000L, 1_000_000_000L)
        assertEquals(100.0, mbps, 1e-6)

        // Zero or negative inputs safely return 0.0
        assertEquals(0.0, SpeedCalculations.bytesToMbps(0L, 1_000_000_000L), 1e-6)
        assertEquals(0.0, SpeedCalculations.bytesToMbps(1_000L, 0L), 1e-6)
        assertEquals(0.0, SpeedCalculations.bytesToMbps(-50L, 1_000_000L), 1e-6)
    }

    @Test
    fun computeMedianMs_handlesOddEvenAndOutliers() {
        assertEquals(12.0, SpeedCalculations.computeMedianMs(listOf(40.0, 10.0, 12.0)), 1e-6)
        assertEquals(13.0, SpeedCalculations.computeMedianMs(listOf(10.0, 12.0, 14.0, 99.0)), 1e-6)
        assertEquals(0.0, SpeedCalculations.computeMedianMs(listOf(-1.0, Double.NaN)), 1e-6)
    }

    @Test
    fun computeJitterMs_computesMeanConsecutiveAbsoluteDiff() {
        // |15-10| + |11-15| + |17-11| = 5 + 4 + 6 = 15 / 3 = 5.0 ms
        val jitter = SpeedCalculations.computeJitterMs(listOf(10.0, 15.0, 11.0, 17.0))
        assertEquals(5.0, jitter, 1e-6)
        assertEquals(0.0, SpeedCalculations.computeJitterMs(listOf(10.0)), 1e-6)
    }

    @Test
    fun computeStabilityPercent_ignoresSlowStartAndScoresSteadyHigh() {
        val samples = listOf(
            SpeedSample(500L, 12.0), // slow start
            SpeedSample(1000L, 45.0), // slow start
            SpeedSample(1600L, 100.0),
            SpeedSample(2000L, 101.0),
            SpeedSample(2400L, 99.0),
            SpeedSample(2800L, 100.0)
        )
        val stability = SpeedCalculations.computeStabilityPercent(samples)
        assertNotNull(stability)
        assertTrue(stability!! > 98.0)

        assertNull(SpeedCalculations.computeStabilityPercent(listOf(SpeedSample(2000L, 50.0))))
    }

    @Test
    fun computeRetransmissionPercent_boundsAndValidates() {
        assertEquals(1.5, SpeedCalculations.computeRetransmissionPercent(10_000L, 150L)!!, 1e-6)
        assertNull(SpeedCalculations.computeRetransmissionPercent(0L, 10L))
        assertNull(SpeedCalculations.computeRetransmissionPercent(100L, -1L))
    }

    @Test
    fun evaluateActivityEstimates_distinguishesFastVsConstrained() {
        val fast = SpeedCalculations.evaluateActivityEstimates(248.0, 212.0, 12.0, 3.0)
        assertTrue(fast.all { it.rating == ActivityRating.SMOOTH })

        val slow = SpeedCalculations.evaluateActivityEstimates(2.0, 0.8, 180.0, 45.0)
        assertEquals(ActivityRating.LIMITED, slow.first { it.name.contains("4K") }.rating)
        assertEquals(ActivityRating.LIMITED, slow.first { it.name.contains("Gaming") }.rating)
    }
}
