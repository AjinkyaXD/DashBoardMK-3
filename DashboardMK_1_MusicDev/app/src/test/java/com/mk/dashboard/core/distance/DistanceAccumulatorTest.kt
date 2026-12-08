package com.mk.dashboard.core.distance

import com.mk.dashboard.core.geo.Geo
import com.mk.dashboard.core.gps.GpsFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DistanceAccumulatorTest {
    private val deg = 1.0 / 111_194.9            // degrees of latitude per metre
    private fun fix(t: Long, metresNorth: Double, speed: Float?, acc: Float? = 5f) =
        GpsFix(18.5 + metresNorth * deg, 73.8, speed, acc, null, t)

    @Test fun haversineIsAboutRight() {
        assertEquals(1000.0, Geo.haversineMetres(18.5, 73.8, 18.5 + 1000 * deg, 73.8), 1.0)
    }

    @Test fun integratesSpeedOnAStraightLine() {
        val a = DistanceAccumulator()
        var total = 0.0
        for (i in 0..10) total += a.onFix(fix(i * 1000L, i * 10.0, 10f)).metres
        assertEquals(100.0, total, 0.5)
    }

    @Test fun stationaryJitterAddsNothing() {
        val a = DistanceAccumulator()
        var total = 0.0
        for (i in 0..30) total += a.onFix(fix(i * 1000L, if (i % 2 == 0) 0.0 else 3.0, 0.3f)).metres
        assertEquals(0.0, total, 0.0)
    }

    @Test fun poorAccuracyIsRejected() {
        val a = DistanceAccumulator()
        assertFalse(a.onFix(fix(0, 0.0, 10f, acc = 80f)).accepted)
        assertFalse(a.onFix(fix(0, 0.0, 10f, acc = null)).accepted)
    }

    @Test fun impossibleJumpIsRejectedThenReanchored() {
        val a = DistanceAccumulator()
        a.onFix(fix(0, 0.0, 10f))
        for (i in 1..4) {
            val s = a.onFix(fix(i * 1000L, 5_000.0, 0f))
            assertFalse(s.accepted); assertEquals(0.0, s.metres, 0.0)
        }
        val fifth = a.onFix(fix(5_000L, 5_000.0, 0f))
        assertTrue(fifth.accepted); assertEquals(0.0, fifth.metres, 0.0)   // adopted as new anchor, no distance added
        assertEquals(0.0, a.onFix(fix(6_000L, 5_000.0, 0f)).metres, 0.0)
    }

    @Test fun outOfOrderTimestampRejected() {
        val a = DistanceAccumulator()
        a.onFix(fix(1000, 0.0, 10f))
        assertFalse(a.onFix(fix(1000, 10.0, 10f)).accepted)
        assertFalse(a.onFix(fix(500, 10.0, 10f)).accepted)
    }

    @Test fun veryLongGapReanchorsWithoutDistance() {
        val a = DistanceAccumulator()
        a.onFix(fix(0, 0.0, 10f))
        val s = a.onFix(fix(70_000L, 300.0, 10f))
        assertTrue(s.accepted); assertEquals(0.0, s.metres, 0.0)
    }

    @Test fun missingSpeedFallsBackToChord() {
        val a = DistanceAccumulator()
        a.onFix(fix(0, 0.0, null))
        val s = a.onFix(fix(1000, 10.0, null))   // implied 36 km/h
        assertEquals(10.0, s.metres, 0.1)
    }
}
