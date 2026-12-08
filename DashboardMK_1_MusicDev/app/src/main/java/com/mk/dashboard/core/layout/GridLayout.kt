package com.mk.dashboard.core.layout

/** A rectangle on the dashboard grid, in whole cells. */
data class GridRect(val col: Int, val row: Int, val colSpan: Int, val rowSpan: Int) {
    val endCol: Int get() = col + colSpan
    val endRow: Int get() = row + rowSpan
    fun overlaps(o: GridRect): Boolean =
        col < o.endCol && o.col < endCol && row < o.endRow && o.row < endRow
}

/**
 * Resolution-independent layout grid: positions are cells, so a saved layout works on any screen.
 * 24 x 12 cells (about 38 x 34 dp on a landscape 20:9 phone).
 */
object GridLayout {
    const val COLS = 24
    const val ROWS = 12

    fun fits(r: GridRect, cols: Int = COLS, rows: Int = ROWS): Boolean =
        r.col >= 0 && r.row >= 0 && r.colSpan >= 1 && r.rowSpan >= 1 && r.endCol <= cols && r.endRow <= rows

    fun isFree(r: GridRect, others: List<GridRect>): Boolean = others.none { it.overlaps(r) }

    fun canPlace(r: GridRect, others: List<GridRect>): Boolean = fits(r) && isFree(r, others)

    /** Pulls a rectangle back inside the grid (shrinking spans if needed). Does not check collisions. */
    fun clamp(r: GridRect, cols: Int = COLS, rows: Int = ROWS): GridRect {
        val cs = r.colSpan.coerceIn(1, cols)
        val rs = r.rowSpan.coerceIn(1, rows)
        return GridRect(r.col.coerceIn(0, cols - cs), r.row.coerceIn(0, rows - rs), cs, rs)
    }

    /** First free position (row-major) for a widget of the given size, or null if the page is full. */
    fun findFreeSpot(colSpan: Int, rowSpan: Int, others: List<GridRect>, cols: Int = COLS, rows: Int = ROWS): GridRect? {
        if (colSpan < 1 || rowSpan < 1 || colSpan > cols || rowSpan > rows) return null
        for (row in 0..rows - rowSpan) for (col in 0..cols - colSpan) {
            val candidate = GridRect(col, row, colSpan, rowSpan)
            if (isFree(candidate, others)) return candidate
        }
        return null
    }
}
