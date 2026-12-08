package com.mk.dashboard.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class CompassTest {
    @Test fun labelsEightPoints() {
        assertEquals("N", headingLabel(0f))
        assertEquals("N", headingLabel(359f))
        assertEquals("NE", headingLabel(45f))
        assertEquals("E", headingLabel(90f))
        assertEquals("S", headingLabel(180f))
        assertEquals("NW", headingLabel(315f))
    }
    @Test fun wrapsNegativeAndLargeValues() {
        assertEquals("W", headingLabel(-90f))
        assertEquals("E", headingLabel(450f))
    }
}
