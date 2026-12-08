package com.mk.dashboard.core.distance

import com.mk.dashboard.core.geo.Geo
import com.mk.dashboard.core.gps.GpsFix

/**
 * Validates consecutive GPS fixes and converts them into travelled distance.
 *
 * - Fixes with poor accuracy, out-of-order timestamps or physically implausible jumps are rejected.
 * - If jumps persist ([reanchorAfterRejects] in a row) the new position is adopted as the anchor (no distance added).
 * - Stationary jitter adds nothing: distance only counts when GPS speed is above [stationaryKmh].
 * - Distance is the trapezoid integral of Doppler speed (immune to position noise, accurate round curves);
 *   it falls back to the straight-line chord only when speed is missing or the gap is long (e.g. tunnel).
 */
class DistanceAccumulator(
    private val maxAccuracyM: Float = 40f,
    private val maxPlausibleMps: Double = 70.0,
    private val stationaryKmh: Float = 3f,
    private val reanchorAfterRejects: Int = 5,
    private val maxIntegrateDtMs: Long = 5_000L,
    private val maxGapMs: Long = 60_000L,
) {
    data class Step(val accepted: Boolean, val metres: Double, val impliedKmh: Float?)

    private var prev: GpsFix? = null
    private var rejects = 0

    fun reset() { prev = null; rejects = 0 }

    fun onFix(f: GpsFix): Step {
        val acc = f.accuracyM
        if (acc == null || acc > maxAccuracyM) return Step(false, 0.0, null)

        val p = prev
        if (p == null) { prev = f; rejects = 0; return Step(true, 0.0, null) }

        val dtMs = f.elapsedMs - p.elapsedMs
        if (dtMs <= 0L) return Step(false, 0.0, null)
        val dtS = dtMs / 1000.0

        val chord = Geo.haversineMetres(p.latitude, p.longitude, f.latitude, f.longitude)
        val impliedMps = chord / dtS
        val impliedKmh = (impliedMps * 3.6).toFloat()

        if (dtMs > maxGapMs) { prev = f; rejects = 0; return Step(true, 0.0, impliedKmh) }

        val ps = p.speedMps
        val cs = f.speedMps
        val speedKnown = ps != null && cs != null

        var jump = impliedMps > maxPlausibleMps
        if (!jump && speedKnown) {
            val expected = (ps!! + cs!!) / 2.0 * dtS
            val tolerance = (p.accuracyM ?: acc) + acc + 10.0
            jump = chord > expected * 2.0 + tolerance
        }
        if (jump) {
            rejects++
            if (rejects >= reanchorAfterRejects) { prev = f; rejects = 0; return Step(true, 0.0, null) }
            return Step(false, 0.0, null)
        }

        rejects = 0
        prev = f

        val movingKmh = if (speedKnown) maxOf(ps!!, cs!!) * 3.6f else impliedKmh
        if (movingKmh < stationaryKmh) return Step(true, 0.0, impliedKmh)

        val metres = if (speedKnown && dtMs <= maxIntegrateDtMs) (ps!! + cs!!) / 2.0 * dtS else chord
        return Step(true, metres, impliedKmh)
    }
}
