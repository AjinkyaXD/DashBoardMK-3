package com.mk.dashboard.core.tracking

import com.mk.dashboard.core.gps.GpsFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingEngineTest {
    private val deg = 1.0 / 111_194.9
    private fun fix(t: Long, metresNorth: Double, mps: Float) = GpsFix(18.5 + metresNorth * deg, 73.8, mps, 5f, 0f, t)

    @Test fun appliesSpeedCorrectionAndReportsRaw() {
        val e = TrackingEngine()
        val r = e.onFix(fix(0, 0.0, 10f), false, 1.05, 1.0)       // 36 km/h raw
        assertEquals(36f, r.rawKmh, 0.01f)
        assertEquals(37.8f, r.speedKmh, 0.01f)
    }

    @Test fun distanceCorrectionAffectsDeltaAndRideStats() {
        val e = TrackingEngine()
        e.startRide()
        e.onFix(fix(0, 0.0, 10f), true, 1.0, 1.02)
        val r = e.onFix(fix(1000, 10.0, 10f), true, 1.0, 1.02)
        assertEquals(10.2, r.deltaMetres, 0.05)
        assertEquals(10.2, e.stats.distanceM, 0.05)
    }

    @Test fun rideStatsOnlyChangeWhileARideIsActive() {
        val e = TrackingEngine()
        e.onFix(fix(0, 0.0, 10f), false, 1.0, 1.0)
        e.onFix(fix(1000, 10.0, 10f), false, 1.0, 1.0)
        assertEquals(0.0, e.stats.distanceM, 0.0)
    }

    @Test fun averageSpeedUsesMovingTimeOnly() {
        val e = TrackingEngine()
        e.startRide()
        // 5 s at 10 m/s (36 km/h = 50 m), then 30 s standing still
        for (i in 0..5) e.onFix(fix(i * 1000L, i * 10.0, 10f), true, 1.0, 1.0)
        for (i in 6..35) e.onFix(fix(i * 1000L, 50.0, 0f), true, 1.0, 1.0)
        // Over total time this would be ~5 km/h. Over moving time it stays near the cruising speed.
        assertTrue(e.stats.avgKmh in 22f..36f)
    }
}
