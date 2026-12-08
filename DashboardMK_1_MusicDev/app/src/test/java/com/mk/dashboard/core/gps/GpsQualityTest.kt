package com.mk.dashboard.core.gps

import org.junit.Assert.assertEquals
import org.junit.Test

class GpsQualityTest {
    @Test fun mapsAccuracyToBars() {
        assertEquals(0, GpsQuality.bars(null))
        assertEquals(1, GpsQuality.bars(80f))
        assertEquals(2, GpsQuality.bars(30f))
        assertEquals(3, GpsQuality.bars(15f))
        assertEquals(4, GpsQuality.bars(5f))
    }
}
