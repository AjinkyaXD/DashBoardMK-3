package com.mk.dashboard.core.layout

/** Pure rules for moving and resizing a widget by whole cells while editing. */
object EditorOps {
    /** Moves by [dCols]/[dRows] cells; the result is always kept inside the grid. */
    fun moved(r: GridRect, dCols: Int, dRows: Int): GridRect =
        GridLayout.clamp(r.copy(col = r.col + dCols, row = r.row + dRows))

    /** Grows/shrinks the bottom-right corner, respecting the widget's min/max size and the grid edge. */
    fun resized(r: GridRect, dCols: Int, dRows: Int, minC: Int, minR: Int, maxC: Int, maxR: Int): GridRect {
        val capC = maxOf(minC, minOf(maxC, GridLayout.COLS - r.col))
        val capR = maxOf(minR, minOf(maxR, GridLayout.ROWS - r.row))
        return r.copy(
            colSpan = (r.colSpan + dCols).coerceIn(minC, capC),
            rowSpan = (r.rowSpan + dRows).coerceIn(minR, capR),
        )
    }
}
