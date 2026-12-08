package com.mk.dashboard.data.tracking

enum class GpsStatus { OFF, NO_PERMISSION, SEARCHING, OK, LOST }

/** Single source of truth for live tracking, shared by the UI and the foreground service. */
data class TrackingState(
    val gps: GpsStatus = GpsStatus.OFF,
    val rideActive: Boolean = false,
    val speedKmh: Float = 0f,
    val rawSpeedKmh: Float = 0f,
    val accuracyM: Float? = null,
    val bearingDeg: Float? = null,
    val rideDistanceKm: Double = 0.0,
    /** null until a ride has been started in this app session. */
    val rideAvgKmh: Float? = null,
    val rideMaxKmh: Float = 0f,
    val tripKm: Double = 0.0,
    val odometerKm: Double = 0.0,
    /** Distance since the fuel estimate anchor, and the estimated litres at that anchor (< 0 = never set). */
    val fuelKm: Double = 0.0,
    val fuelAnchorL: Double = -1.0,
)
