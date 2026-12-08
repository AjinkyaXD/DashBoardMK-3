package com.mk.dashboard.core.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class LeanMathTest {
    private val g = 9.81
    private val upright = Vec3(0.0, -g, 0.0)          // phone upright, screen facing the rider

    private fun rolled(deg: Double): Vec3 {            // gravity after rolling about the screen-normal (z) axis
        val a = Math.toRadians(deg)
        return Vec3(g * sin(a), -g * cos(a), 0.0)
    }

    @Test fun uprightIsZero() { assertEquals(0.0, LeanMath.leanDegrees(upright, upright)!!, 0.01) }

    @Test fun rollIsMeasuredBothDirections() {
        assertEquals(10.0, abs(LeanMath.leanDegrees(rolled(10.0), upright)!!), 0.01)
        assertEquals(10.0, abs(LeanMath.leanDegrees(rolled(-10.0), upright)!!), 0.01)
        assertEquals(-LeanMath.leanDegrees(rolled(12.0), upright)!!, LeanMath.leanDegrees(rolled(-12.0), upright)!!, 0.01)
    }

    @Test fun pitchDoesNotCountAsLean() {
        val a = Math.toRadians(20.0)                    // parked facing uphill: gravity moves along the screen normal
        val pitched = Vec3(0.0, -g * cos(a), g * sin(a))
        assertEquals(0.0, LeanMath.leanDegrees(pitched, upright)!!, 0.05)
    }

    @Test fun rollIsStillCorrectWhenHolderTiltsThePhoneBack() {
        // Upright reference with the phone tilted back 30 degrees in its holder (about the x axis).
        val t = Math.toRadians(30.0)
        val up = Vec3(0.0, -g * cos(t), g * sin(t))
        // Roll the whole bike 10 degrees about the (horizontal) bike axis = screen normal projected horizontally.
        val axis = (Vec3(0.0, 0.0, 1.0) - up.normalized() * Vec3(0.0, 0.0, 1.0).dot(up.normalized())).normalized()
        val r = Math.toRadians(10.0)
        val gv = up * cos(r) + axis.cross(up) * sin(r)  // Rodrigues rotation (axis ⟂ up)
        assertEquals(10.0, abs(LeanMath.leanDegrees(gv, up)!!), 0.05)
    }

    @Test fun phoneLyingFlatIsUnusable() {
        assertNull(LeanMath.leanDegrees(Vec3(0.0, 0.0, -g), Vec3(0.0, 0.0, -g)))
    }

    @Test fun csvRoundTrip() {
        val v = Vec3(1.5, -9.8, 0.25)
        assertEquals(v, Vec3.parse(v.toCsv()))
        assertNull(Vec3.parse("1,2"))
        assertNull(Vec3.parse("a,b,c"))
        assertNull(Vec3.parse(null))
    }
}
