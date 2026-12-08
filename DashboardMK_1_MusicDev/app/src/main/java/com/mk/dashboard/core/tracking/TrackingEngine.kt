package com.mk.dashboard.core.tracking

import com.mk.dashboard.core.distance.DistanceAccumulator
import com.mk.dashboard.core.gps.GpsFix
import com.mk.dashboard.core.speed.SpeedFilter

/** Current-ride statistics. All GPS-derived estimates. Average speed is over MOVING time only. */
data class RideStats(
    val started: Boolean = false,
    val distanceM: Double = 0.0,
    val movingMs: Long = 0L,
    val maxKmh: Float = 0f,
) {
    val avgKmh: Float get() = if (movingMs > 0) (distanceM / (movingMs / 1000.0) * 3.6).toFloat() else 0f
}

/**
 * @property speedKmh   corrected + filtered speed to display
 * @property rawKmh     uncorrected GPS speed (for calibration)
 * @property deltaMetres distance to add to counters (distance correction already applied)
 */
data class FixResult(val accepted: Boolean, val speedKmh: Float, val rawKmh: Float, val deltaMetres: Double)

/** Pure, Android-free pipeline: validation -> distance -> speed correction/filter -> ride stats. */
class TrackingEngine {
    private val filter = SpeedFilter()
    private val accumulator = DistanceAccumulator()
    private var lastStatsMs: Long? = null
    private var lastRaw = 0f

    var stats = RideStats()
        private set

    fun startRide() { stats = RideStats(started = true); lastStatsMs = null }

    /** No usable GPS: show 0 / invalid, and let the next fix pass through the filter unthrottled. */
    fun onGpsLost() { filter.reset(); lastRaw = 0f; lastStatsMs = null }

    fun onFix(fix: GpsFix, rideActive: Boolean, speedFactor: Double, distanceFactor: Double): FixResult {
        val step = accumulator.onFix(fix)
        if (!step.accepted) return FixResult(false, filter.current, lastRaw, 0.0)

        val raw = fix.speedMps?.let { it * 3.6f } ?: step.impliedKmh ?: 0f
        lastRaw = raw
        val shown = filter.update((raw * speedFactor).toFloat(), fix.elapsedMs)
        val delta = step.metres * distanceFactor

        if (rideActive) {
            val last = lastStatsMs
            lastStatsMs = fix.elapsedMs
            val dt = if (last == null) 0L else fix.elapsedMs - last
            stats = stats.copy(
                distanceM = stats.distanceM + delta,
                movingMs = stats.movingMs + if (dt in 1..5_000L && shown >= 3f) dt else 0L,
                maxKmh = maxOf(stats.maxKmh, shown),
            )
        }
        return FixResult(true, shown, raw, delta)
    }
}
