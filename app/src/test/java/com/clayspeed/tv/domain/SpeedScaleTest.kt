package com.clayspeed.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedScaleTest {

    @Test
    fun mbpsToFraction_isMonotonicAndBounded() {
        val points = listOf(0.0, 2.0, 10.0, 25.0, 50.0, 120.0, 248.0, 500.0, 1000.0, 3000.0)
        val fractions = points.map { SpeedScale.mbpsToFraction(it) }

        assertEquals(0f, fractions.first(), 1e-6f)
        assertEquals(1f, fractions.last(), 1e-6f)
        for (i in 1 until fractions.size) {
            assertTrue("Expected monotonic increase at $i", fractions[i] >= fractions[i - 1])
        }
    }

    @Test
    fun speedUnit_formatsConsistently() {
        assertEquals("248", SpeedUnit.MBPS.formatValue(248.4))
        assertEquals("45.3", SpeedUnit.MBPS.formatValue(45.28))
        assertEquals("4.50", SpeedUnit.MBPS.formatValue(4.5))
        assertEquals("0.25", SpeedUnit.GBPS.formatValue(248.0))
        assertEquals("31.0", SpeedUnit.MB_PER_SEC.formatValue(248.0))
    }
}
