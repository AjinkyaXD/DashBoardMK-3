package com.mk.dashboard.core.vehicle

enum class Motion { DRIVE, STOPPED, PARKED }

data class VehicleStatus(
    val motion: Motion = Motion.STOPPED,
    val gpsAvailable: Boolean = false,
    /** Absolute sideways lean in degrees, or null if the phone has not been calibrated / no sensor. */
    val leanDeg: Float? = null,
)

/**
 * Debounced Drive / Stopped / Parked classifier.
 *  - DRIVE: GPS speed at/above [driveEnterKmh] (stays DRIVE until it falls below [driveExitKmh]).
 *  - PARKED: not driving and the phone leans sideways past the threshold (bike on its side stand).
 *  - STOPPED: not driving, not leaning.
 * Every change must hold for a dwell time first, so sensor noise cannot flip the state.
 * With no GPS the state never leaves DRIVE (fail safe: editing stays locked).
 */
class VehicleStatusTracker(
    private val driveEnterKmh: Float = 5f,
    private val driveExitKmh: Float = 2f,
    private val driveEnterMs: Long = 1_500L,
    private val leaveDriveMs: Long = 3_000L,
    private val parkChangeMs: Long = 3_000L,
    private val leanExitMarginDeg: Float = 3f,
) {
    private var motion = Motion.STOPPED
    private var candidate: Motion? = null
    private var candidateSince = 0L

    fun reset() { motion = Motion.STOPPED; candidate = null }

    fun update(nowMs: Long, speedKmh: Float, gpsOk: Boolean, leanAbsDeg: Float?, leanEnterDeg: Float): VehicleStatus {
        fun lowSpeedState(): Motion = when {
            leanAbsDeg == null -> Motion.STOPPED
            motion == Motion.PARKED -> if (leanAbsDeg >= leanEnterDeg - leanExitMarginDeg) Motion.PARKED else Motion.STOPPED
            else -> if (leanAbsDeg >= leanEnterDeg) Motion.PARKED else Motion.STOPPED
        }

        val desired = when {
            !gpsOk -> if (motion == Motion.DRIVE) Motion.DRIVE else lowSpeedState()
            motion == Motion.DRIVE -> if (speedKmh >= driveExitKmh) Motion.DRIVE else lowSpeedState()
            speedKmh >= driveEnterKmh -> Motion.DRIVE
            else -> lowSpeedState()
        }

        if (desired == motion) {
            candidate = null
        } else {
            if (candidate != desired) { candidate = desired; candidateSince = nowMs }
            val needed = when (desired) {
                Motion.DRIVE -> driveEnterMs
                Motion.STOPPED -> if (motion == Motion.DRIVE) leaveDriveMs else parkChangeMs
                Motion.PARKED -> parkChangeMs
            }
            if (nowMs - candidateSince >= needed) { motion = desired; candidate = null }
        }
        return VehicleStatus(motion, gpsOk, leanAbsDeg)
    }
}
