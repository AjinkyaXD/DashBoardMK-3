package com.mk.dashboard.core.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedFilterTest {
    @Test fun firstSamplePassesThrough() {
        assertEquals(40f, SpeedFilter().update(40f, 0), 0.001f)
    }

    @Test fun lowSpeedNoiseReadsZero() {
        val f = SpeedFilter()
        assertEquals(0f, f.update(2.5f, 0), 0f)
        assertEquals(0f, f.update(1.0f, 1000), 0f)
    }

    @Test fun twentyToFifteenIsASmoothStepNotAJump() {
        val f = SpeedFilter()
        assertEquals(20f, f.update(20f, 0), 0.001f)
        val a = f.update(15f, 1000)
        val b = f.update(15f, 2000)
        val c = f.update(15f, 3000)
        assertEquals(17f, a, 0.01f)
        assertTrue(a > b && b > c && c > 15f)       // monotone approach, never undershoots 15
    }

    @Test fun spikeIsRateLimited() {
        val f = SpeedFilter()
        f.update(40f, 0)
        val v = f.update(100f, 1000)                // GPS glitch
        assertTrue(v <= 52.01f && v > 40f)
    }

    @Test fun hardBrakingIsAllowedButLimited() {
        val f = SpeedFilter()
        f.update(80f, 0)
        assertEquals(53f, f.update(0f, 1000), 0.01f)
    }

    @Test fun resetMakesNextSamplePassThrough() {
        val f = SpeedFilter()
        f.update(60f, 0)
        f.reset()
        assertEquals(30f, f.update(30f, 5000), 0.001f)
    }
}
