package com.mk.dashboard.core.gps

/** Platform-independent location sample. [elapsedMs] is monotonic (SystemClock.elapsedRealtime based). */
data class GpsFix(
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float?,
    val accuracyM: Float?,
    val bearingDeg: Float?,
    val elapsedMs: Long,
)
