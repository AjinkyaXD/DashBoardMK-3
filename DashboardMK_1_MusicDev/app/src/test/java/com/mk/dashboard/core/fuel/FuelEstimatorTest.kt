package com.mk.dashboard.core.fuel

import org.junit.Assert.assertEquals
import org.junit.Test

class FuelEstimatorTest {
    @Test fun neverSetAssumesFullTank() {
        val e = FuelEstimator.estimate(anchorL = -1.0, fuelKm = 0.0, capacityL = 10.0, efficiencyKmPerL = 66.0)
        assertEquals(10.0, e.litres, 1e-9); assertEquals(660, e.rangeKm); assertEquals(1f, e.fraction, 1e-6f)
    }

    @Test fun distanceConsumesFuelAtTheConfiguredEfficiency() {
        val e = FuelEstimator.estimate(10.0, 100.0, 10.0, 66.0)
        assertEquals(10.0 - 100.0 / 66.0, e.litres, 1e-9)
        assertEquals(560, e.rangeKm)
    }

    @Test fun neverBelowZeroOrAboveCapacity() {
        assertEquals(0.0, FuelEstimator.estimate(5.0, 10_000.0, 10.0, 66.0).litres, 0.0)
        assertEquals(10.0, FuelEstimator.estimate(99.0, 0.0, 10.0, 66.0).litres, 0.0)
    }

    @Test fun partialFillAddsButIsCappedAtCapacity() {
        assertEquals(7.0, FuelEstimator.afterRefuel(4.0, 3.0, false, 10.0), 1e-9)
        assertEquals(10.0, FuelEstimator.afterRefuel(8.0, 5.0, false, 10.0), 1e-9)
    }

    @Test fun fullTankSetsCapacityRegardlessOfLitres() {
        assertEquals(10.0, FuelEstimator.afterRefuel(2.0, 3.0, true, 10.0), 1e-9)
    }

    @Test fun zeroEfficiencyIsTreatedAsOneKmPerLitreNotDivideByZero() {
        assertEquals(5.0, FuelEstimator.estimate(10.0, 5.0, 10.0, 0.0).litres, 1e-9)
    }
}
