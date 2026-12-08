package com.mk.dashboard.core.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorOpsTest {
    @Test fun moveKeepsWidgetInsideGrid() {
        assertEquals(GridRect(6, 3, 4, 2), EditorOps.moved(GridRect(5, 2, 4, 2), 1, 1))
        assertEquals(GridRect(0, 0, 4, 2), EditorOps.moved(GridRect(1, 1, 4, 2), -9, -9))
        assertEquals(GridRect(20, 10, 4, 2), EditorOps.moved(GridRect(10, 5, 4, 2), 50, 50))
    }

    @Test fun resizeRespectsMinAndMax() {
        val r = GridRect(2, 2, 6, 2)
        assertEquals(3, EditorOps.resized(r, -10, 0, 3, 1, 12, 6).colSpan)
        assertEquals(12, EditorOps.resized(r, 50, 0, 3, 1, 12, 6).colSpan)
        assertEquals(1, EditorOps.resized(r, 0, -10, 3, 1, 12, 6).rowSpan)
        assertEquals(6, EditorOps.resized(r, 0, 50, 3, 1, 12, 6).rowSpan)
    }

    @Test fun resizeStopsAtTheGridEdge() {
        val r = GridRect(20, 10, 3, 1)
        val out = EditorOps.resized(r, 10, 10, 2, 1, 24, 12)
        assertEquals(4, out.colSpan)     // 20 + 4 = 24
        assertEquals(2, out.rowSpan)     // 10 + 2 = 12
        assertEquals(20, out.col); assertEquals(10, out.row)
    }
}
