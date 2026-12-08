package com.mk.dashboard.ui.ride

import com.mk.dashboard.core.gear.GearRecommendation
import com.mk.dashboard.core.vehicle.Motion

/** Everything the cluster draws. Null numbers render as "--" (not available yet), never as fake values. */
data class RideUiState(
    val speedKmh: Float = 0f,
    val rawSpeedKmh: Float = 0f,
    val speedValid: Boolean = false,
    val speedCorrectionPercent: Double = 0.0,
    val speedMaxKmh: Int = 120,
    val gear: GearRecommendation = GearRecommendation(),
    val fuelRangeKm: Int? = null,
    val lowFuel: Boolean = false,
    val fuelFraction: Float? = null,
    val fuelLitres: Double? = null,
    val avgSpeedKmh: Int? = null,
    val tripKm: Double = 0.0,
    val odometerKm: Double = 0.0,
    val rideActive: Boolean = false,
    val rideKm: Double = 0.0,
    val gpsBars: Int = 0,
    val gpsLabel: String = "GPS OFF",
    val headingDeg: Float? = null,
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
    val use24h: Boolean = false,
    val keepAwake: Boolean = true,
    val isDemo: Boolean = false,
    val vehicleMotion: Motion = Motion.STOPPED,
    val leanDeg: Float? = null,
    val gpsAvailable: Boolean = false,
)

/** Optional demo mode (off by default) for checking the look without GPS. Clearly tagged DEMO DATA on screen. */
data class DemoControls(
    val enabled: Boolean = false,
    val speedKmh: Float = 50f,
    val autoSweep: Boolean = false,
    val fuelFraction: Float = 0.7f,
)

internal object DemoData {
    const val AVG_SPEED_KMH = 64
    const val TRIP_KM = 32.1
    const val ODOMETER_KM = 1010.0
    const val GPS_ACCURACY_M = 6f
    const val HEADING_DEG = 45f
}
