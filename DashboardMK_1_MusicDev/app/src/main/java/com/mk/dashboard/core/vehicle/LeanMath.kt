package com.mk.dashboard.core.vehicle

import kotlin.math.atan2
import kotlin.math.sqrt

data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = Vec3(x * k, y * k, z * k)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun norm() = sqrt(dot(this))
    fun normalized(): Vec3 { val n = norm(); return if (n < 1e-9) this else this * (1.0 / n) }
    fun toCsv() = "$x,$y,$z"

    companion object {
        fun parse(csv: String?): Vec3? {
            val p = csv?.split(',')?.map { it.trim().toDoubleOrNull() ?: return null } ?: return null
            return if (p.size == 3) Vec3(p[0], p[1], p[2]) else null
        }
    }
}

/**
 * Sideways lean of the bike from a phone in a handlebar holder.
 *
 * The phone is calibrated once with the bike upright, giving the reference gravity vector [upright] in the phone's own
 * axes. The roll axis is taken as the horizontal part of the screen normal (the screen faces the rider, i.e. points
 * along the bike's length). Lean is the angle gravity has rotated about that axis since calibration.
 * Pitch (parking facing uphill / downhill) rotates gravity about a different axis, so it does not count as lean.
 *
 * Returns signed degrees, or null when unusable (phone lying flat, bad vectors).
 */
object LeanMath {
    private val SCREEN_NORMAL = Vec3(0.0, 0.0, 1.0)

    fun leanDegrees(gravity: Vec3, upright: Vec3): Double? {
        if (upright.norm() < 1e-6 || gravity.norm() < 1e-6) return null
        val g0 = upright.normalized()
        val axisRaw = SCREEN_NORMAL - g0 * SCREEN_NORMAL.dot(g0)
        if (axisRaw.norm() < 0.3) return null            // screen normal almost vertical: no usable roll axis
        val axis = axisRaw.normalized()
        val g = gravity.normalized()
        val gp = g - axis * g.dot(axis)                  // gravity projected onto the plane the bike rolls in
        if (gp.norm() < 1e-6) return null
        return Math.toDegrees(atan2(g0.cross(gp).dot(axis), g0.dot(gp)))
    }
}
