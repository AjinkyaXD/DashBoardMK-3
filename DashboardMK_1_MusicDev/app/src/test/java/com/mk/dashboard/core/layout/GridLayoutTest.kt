package com.mk.dashboard.core.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLayoutTest {
    @Test fun overlapDetection() {
        val a = GridRect(0, 0, 4, 2)
        assertTrue(a.overlaps(GridRect(3, 1, 2, 2)))
        assertFalse(a.overlaps(GridRect(4, 0, 2, 2)))   // touching edges is not overlapping
        assertFalse(a.overlaps(GridRect(0, 2, 4, 1)))
    }

    @Test fun fitsRespectsGridBounds() {
        assertTrue(GridLayout.fits(GridRect(20, 10, 4, 2)))
        assertFalse(GridLayout.fits(GridRect(21, 10, 4, 2)))
        assertFalse(GridLayout.fits(GridRect(-1, 0, 2, 2)))
        assertFalse(GridLayout.fits(GridRect(0, 0, 0, 2)))
    }

    @Test fun clampPullsRectBackInside() {
        assertEquals(GridRect(20, 10, 4, 2), GridLayout.clamp(GridRect(23, 11, 4, 2)))
        assertEquals(GridRect(0, 0, 24, 12), GridLayout.clamp(GridRect(-3, -3, 99, 99)))
    }

    @Test fun findFreeSpotSkipsOccupiedCells() {
        val others = listOf(GridRect(0, 0, 12, 12))
        assertEquals(GridRect(12, 0, 6, 2), GridLayout.findFreeSpot(6, 2, others))
    }

    @Test fun findFreeSpotReturnsNullWhenFull() {
        assertNull(GridLayout.findFreeSpot(2, 2, listOf(GridRect(0, 0, 24, 12))))
        assertNull(GridLayout.findFreeSpot(25, 2, emptyList()))
    }
}
