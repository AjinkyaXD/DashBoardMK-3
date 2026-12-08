package com.mk.dashboard.core.vehicle

import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleStatusTrackerTest {
    private val enter = 8f
    private fun VehicleStatusTracker.at(t: Long, speed: Float, lean: Float? = null, gps: Boolean = true) =
        update(t, speed, gps, lean, enter).motion

    @Test fun startsStopped() { assertEquals(Motion.STOPPED, VehicleStatusTracker().at(0, 0f)) }

    @Test fun driveNeedsSustainedSpeed() {
        val v = VehicleStatusTracker()
        assertEquals(Motion.STOPPED, v.at(0, 20f))
        assertEquals(Motion.STOPPED, v.at(1_000, 20f))
        assertEquals(Motion.DRIVE, v.at(1_600, 20f))
    }

    @Test fun briefSpeedBlipsDoNotFlicker() {
        val v = VehicleStatusTracker()
        for (i in 0 until 40) assertEquals(Motion.STOPPED, v.at(i * 400L, if (i % 2 == 0) 20f else 0f))
    }

    @Test fun leavingDriveNeedsThreeSecondsOfLowSpeed() {
        val v = VehicleStatusTracker()
        v.at(0, 30f); v.at(2_000, 30f)                    // DRIVE
        assertEquals(Motion.DRIVE, v.at(3_000, 0f))
        assertEquals(Motion.DRIVE, v.at(5_000, 0f))
        assertEquals(Motion.STOPPED, v.at(6_100, 0f))
    }

    @Test fun parkedNeedsStandstillPlusLeanForThreeSeconds() {
        val v = VehicleStatusTracker()
        assertEquals(Motion.STOPPED, v.at(0, 0f, lean = 12f))
        assertEquals(Motion.STOPPED, v.at(2_000, 0f, lean = 12f))
        assertEquals(Motion.PARKED, v.at(3_100, 0f, lean = 12f))
    }

    @Test fun leanWithoutCalibrationNeverParks() {
        val v = VehicleStatusTracker()
        for (i in 0..20) assertEquals(Motion.STOPPED, v.at(i * 1_000L, 0f, lean = null))
    }

    @Test fun parkedHasLeanHysteresis() {
        val v = VehicleStatusTracker()
        v.at(0, 0f, 12f); v.at(3_100, 0f, 12f)            // PARKED
        assertEquals(Motion.PARKED, v.at(10_000, 0f, 6f)) // 6 >= 8 - 3: still parked
        assertEquals(Motion.PARKED, v.at(14_000, 0f, 6f))
        v.at(15_000, 0f, 3f)
        assertEquals(Motion.STOPPED, v.at(18_100, 0f, 3f))
    }

    @Test fun movingOffTheStandDrives() {
        val v = VehicleStatusTracker()
        v.at(0, 0f, 12f); v.at(3_100, 0f, 12f)            // PARKED
        v.at(4_000, 25f, 2f)
        assertEquals(Motion.DRIVE, v.at(5_600, 25f, 2f))
    }

    @Test fun gpsLossWhileDrivingKeepsDriveForSafety() {
        val v = VehicleStatusTracker()
        v.at(0, 30f); v.at(2_000, 30f)
        for (i in 3..30) assertEquals(Motion.DRIVE, v.at(i * 1_000L, 0f, gps = false))
    }
}
