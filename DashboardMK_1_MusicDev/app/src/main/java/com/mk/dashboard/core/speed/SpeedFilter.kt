package com.mk.dashboard.core.speed

/**
 * Turns noisy ~1 Hz GPS speed into a stable value.
 *  1. Stationary clamp: below [stationaryKmh] reads 0 (GPS speed noise at standstill).
 *  2. Rate limit: rejects physically impossible spikes (+[maxAccelKmhPerS] / -[maxDecelKmhPerS] per second).
 *  3. Exponential smoothing with weight [alpha] on the newest sample (low latency).
 * The UI adds a spring animation on top so the dial glides between values.
 */
class SpeedFilter(
    private val alpha: Float = 0.6f,
    private val maxAccelKmhPerS: Float = 20f,
    private val maxDecelKmhPerS: Float = 45f,
    private val stationaryKmh: Float = 3f,
) {
    var current = 0f
        private set
    private var lastMs: Long? = null

    fun reset() { current = 0f; lastMs = null }

    fun update(rawKmh: Float, nowMs: Long): Float {
        val clamped = if (rawKmh < stationaryKmh) 0f else rawKmh
        val last = lastMs
        lastMs = nowMs
        if (last == null) { current = clamped; return current }   // first sample passes straight through

        val dt = ((nowMs - last) / 1000f).coerceIn(0.05f, 3f)
        val target = clamped.coerceIn(current - maxDecelKmhPerS * dt, current + maxAccelKmhPerS * dt)
        var v = current + alpha * (target - current)
        if (v < 0.5f) v = 0f
        current = v
        return v
    }
}
