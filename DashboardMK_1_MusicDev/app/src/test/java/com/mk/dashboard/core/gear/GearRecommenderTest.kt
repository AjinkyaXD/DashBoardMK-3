package com.mk.dashboard.core.gear

import org.junit.Assert.assertEquals
import org.junit.Test

class GearRecommenderTest {
    private val b = listOf(15, 30, 45, 60)

    @Test fun startsInFirst() {
        assertEquals(1, GearRecommender().update(0f, 0, b).gear)
    }

    @Test fun upshiftNeedsHysteresisAndDwell() {
        val g = GearRecommender()
        assertEquals(1, g.update(16f, 0, b).gear)      // above 15 but inside the 2 km/h band
        assertEquals(1, g.update(20f, 100, b).gear)    // clear of band, dwell not elapsed
        assertEquals(1, g.update(20f, 600, b).gear)
        val r = g.update(20f, 900, b)
        assertEquals(2, r.gear)
        assertEquals(ShiftChange.UP, r.change)
    }

    @Test fun noFlickerWhenHoveringAtBoundary() {
        val g = GearRecommender()
        var t = 0L
        repeat(60) { i ->
            val speed = if (i % 2 == 0) 18f else 16f   // dips back into the band every 100 ms
            assertEquals(1, g.update(speed, t, b).gear)
            t += 100
        }
    }

    @Test fun downshiftHasHysteresis() {
        val g = GearRecommender()
        g.update(20f, 0, b); g.update(20f, 1000, b)            // now gear 2
        assertEquals(2, g.update(14f, 3000, b).gear)           // 14 is inside 13..17 band
        assertEquals(2, g.update(14f, 6000, b).gear)
        g.update(12f, 7000, b)
        val r = g.update(12f, 7800, b)
        assertEquals(1, r.gear)
        assertEquals(ShiftChange.DOWN, r.change)
    }

    @Test fun canJumpSeveralGears() {
        val g = GearRecommender()
        g.update(70f, 0, b)
        assertEquals(5, g.update(70f, 800, b).gear)
    }

    @Test fun hintExpires() {
        val g = GearRecommender()
        g.update(20f, 0, b); g.update(20f, 800, b)
        assertEquals(ShiftChange.NONE, g.update(20f, 800 + 2600, b).change)
    }

    @Test fun badBoundaryListFallsBackToDefaults() {
        val g = GearRecommender()
        g.update(70f, 0, listOf(1, 2)); 
        assertEquals(5, g.update(70f, 800, listOf(1, 2)).gear)
    }
}
