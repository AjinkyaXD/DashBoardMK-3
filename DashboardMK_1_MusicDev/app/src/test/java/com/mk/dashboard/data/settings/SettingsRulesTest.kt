package com.mk.dashboard.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRulesTest {

    @Test fun defaultEfficiencyIsRangeOverCapacity() {
        assertEquals(66.0, DashboardSettings().efficiencyKmPerLitre, 1e-9)
    }

    @Test fun capacityIsNotDerivedFromRange() {
        val s = DashboardSettings(tankCapacityLitres = 10.0, fullTankRangeKm = 500.0)
        assertEquals(10.0, s.tankCapacityLitres, 0.0)
        assertEquals(50.0, s.efficiencyKmPerLitre, 1e-9)
    }

    @Test fun parsesValidGearBoundaries() {
        assertEquals(listOf(15, 30, 45, 60), SettingsRules.parseGearBoundaries("15,30,45,60"))
        assertEquals(listOf(10, 25, 40, 55), SettingsRules.parseGearBoundaries(" 10, 25 ,40,55 "))
    }

    @Test fun rejectsInvalidGearBoundaries() {
        assertNull(SettingsRules.parseGearBoundaries("15,30,45"))
        assertNull(SettingsRules.parseGearBoundaries("15,30,45,60,70"))
        assertNull(SettingsRules.parseGearBoundaries("15,30,30,60"))
        assertNull(SettingsRules.parseGearBoundaries("15,x,45,60"))
        assertNull(SettingsRules.parseGearBoundaries("0,30,45,60"))
    }

    @Test fun sanitizeClampsOutOfRangeValues() {
        val s = SettingsRules.sanitize(
            DashboardSettings(
                tankCapacityLitres = 500.0, fullTankRangeKm = 1.0,
                disconnectGraceSeconds = 0, speedometerMaxKmh = 999,
                brightnessOverride = 5f, gearBoundariesKmh = listOf(50, 40, 30, 20),
            )
        )
        assertEquals(30.0, s.tankCapacityLitres, 0.0)
        assertEquals(50.0, s.fullTankRangeKm, 0.0)
        assertEquals(10, s.disconnectGraceSeconds)
        assertEquals(200, s.speedometerMaxKmh)
        assertEquals(1f, s.brightnessOverride!!, 0f)
        assertEquals(SettingsRules.DEFAULT_GEAR_BOUNDARIES, s.gearBoundariesKmh)
    }

    @Test fun defaultSpeedCorrectionIsFivePercentAndDistanceIsZero() {
        val d = DashboardSettings()
        assertEquals(5.0, d.speedCorrectionPercent, 0.0)
        assertEquals(0.0, d.distanceCorrectionPercent, 0.0)
    }

    @Test fun correctionsAreClamped() {
        val s = SettingsRules.sanitize(DashboardSettings(speedCorrectionPercent = 90.0, distanceCorrectionPercent = -50.0))
        assertEquals(25.0, s.speedCorrectionPercent, 0.0)
        assertEquals(-10.0, s.distanceCorrectionPercent, 0.0)
    }

    @Test fun parkedLeanThresholdIsClamped() {
        assertEquals(3.0, SettingsRules.sanitize(DashboardSettings(parkedLeanDeg = 0.5)).parkedLeanDeg, 0.0)
        assertEquals(30.0, SettingsRules.sanitize(DashboardSettings(parkedLeanDeg = 80.0)).parkedLeanDeg, 0.0)
        assertEquals(8.0, DashboardSettings().parkedLeanDeg, 0.0)
    }
}
