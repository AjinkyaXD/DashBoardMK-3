package com.mk.dashboard.core.format

private val POINTS = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

/** 0..360 degrees (any value, wrapped) to an 8-point compass label. */
fun headingLabel(degrees: Float): String {
    val d = ((degrees % 360f) + 360f) % 360f
    return POINTS[((d + 22.5f) / 45f).toInt() % 8]
}
