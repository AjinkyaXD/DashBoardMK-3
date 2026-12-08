package com.mk.dashboard.core.fuel

/** One refuelling. [totalCost] is always price x litres (never typed in separately). */
data class FuelEntry(
    val id: Long,
    val timestampMs: Long,
    val odometerKm: Double,
    val litres: Double,
    val pricePerLitre: Double,
    val fullTank: Boolean,
    val notes: String = "",
) {
    val totalCost: Double get() = litres * pricePerLitre
}

/** Estimated tank state. An ESTIMATE from distance and an efficiency assumption, never a sensor reading. */
data class FuelEstimate(
    val litres: Double = 0.0,
    val fraction: Float = 0f,
    val rangeKm: Int = 0,
    val efficiencyKmPerL: Double = 1.0,
    val capacityL: Double = 10.0,
)
