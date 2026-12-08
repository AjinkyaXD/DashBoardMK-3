package com.mk.dashboard.core.gear

enum class ShiftChange { NONE, UP, DOWN }

/** [change] is non-NONE for a short time after the recommendation moved, so the UI can flash a hint. */
data class GearRecommendation(val gear: Int = 1, val change: ShiftChange = ShiftChange.NONE)

/**
 * Speed-based gear RECOMMENDATION (not the real gear; the phone cannot know that).
 *
 * boundaries[i] is the speed where gear i+1 hands over to gear i+2 (4 values for a 5-speed).
 * Anti-flicker: a hysteresis band around each boundary, plus a dwell time the new target must persist.
 */
class GearRecommender(
    private val hysteresisKmh: Float = 2f,
    private val dwellMs: Long = 700L,
    private val hintMs: Long = 2500L,
) {
    private var gear = 1
    private var pending: Int? = null
    private var pendingSince = 0L
    private var lastChange = ShiftChange.NONE
    private var lastChangeAt = 0L

    fun reset() {
        gear = 1; pending = null; lastChange = ShiftChange.NONE
    }

    fun update(speedKmh: Float, nowMs: Long, boundaries: List<Int>): GearRecommendation {
        val b = if (boundaries.size == GEAR_COUNT - 1) boundaries else DEFAULT_BOUNDARIES
        var target = gear
        // Up: must clear the boundary by the hysteresis. Down: must drop below it by the hysteresis.
        while (target < GEAR_COUNT && speedKmh >= b[target - 1] + hysteresisKmh) target++
        while (target > 1 && speedKmh < b[target - 2] - hysteresisKmh) target--

        if (target == gear) {
            pending = null
        } else {
            if (pending != target) { pending = target; pendingSince = nowMs }
            if (nowMs - pendingSince >= dwellMs) {
                lastChange = if (target > gear) ShiftChange.UP else ShiftChange.DOWN
                lastChangeAt = nowMs
                gear = target
                pending = null
            }
        }
        val change = if (lastChange != ShiftChange.NONE && nowMs - lastChangeAt < hintMs) lastChange else ShiftChange.NONE
        return GearRecommendation(gear, change)
    }

    companion object {
        const val GEAR_COUNT = 5
        val DEFAULT_BOUNDARIES = listOf(15, 30, 45, 60)
    }
}
