package com.mk.dashboard.core.fuel

import kotlin.math.roundToInt

/**
 * Estimated fuel = (litres at the last anchor) - (distance since the anchor / efficiency), kept within 0..capacity.
 * The anchor is set by a refuel (full tank = capacity) or by manually setting the level. [anchorL] < 0 means
 * "never set": assume a full tank so the cluster has something sensible to show until you correct it.
 */
object FuelEstimator {
    fun estimate(anchorL: Double, fuelKm: Double, capacityL: Double, efficiencyKmPerL: Double): FuelEstimate {
        val cap = capacityL.coerceAtLeast(0.1)
        val eff = efficiencyKmPerL.coerceAtLeast(1.0)
        val anchor = if (anchorL < 0) cap else anchorL.coerceAtMost(cap)
        val litres = (anchor - fuelKm.coerceAtLeast(0.0) / eff).coerceIn(0.0, cap)
        return FuelEstimate(litres, (litres / cap).toFloat(), (litres * eff).roundToInt(), eff, cap)
    }

    /** Partial fill: add litres (never above capacity). Full tank: set to capacity. */
    fun afterRefuel(beforeL: Double, filledL: Double, fullTank: Boolean, capacityL: Double): Double =
        if (fullTank) capacityL else minOf(capacityL, beforeL.coerceAtLeast(0.0) + filledL)
}
