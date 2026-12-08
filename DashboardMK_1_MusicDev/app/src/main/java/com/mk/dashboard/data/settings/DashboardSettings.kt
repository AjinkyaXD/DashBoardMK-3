package com.mk.dashboard.data.settings

/** Accent colour choice. Mapped to actual colours in the UI layer (keeps data layer UI-free). */
enum class AccentKey { CYAN, GREEN, AMBER }

/**
 * All persisted user preferences. Defaults mirror the Hero Xtreme 125R assumptions you gave:
 * 10 L tank, ~660 km assumed full-tank range (= 66 km/L). All of these are user assumptions, not measurements.
 */
data class DashboardSettings(
    // Ride detection (used from Phase 6)
    val autoRideDetection: Boolean = true,
    val trackedDeviceAddress: String? = null,
    val trackedDeviceName: String? = null,
    val disconnectGraceSeconds: Int = 120,

    // Fuel (used from Phase 4)
    val tankCapacityLitres: Double = 10.0,
    val fullTankRangeKm: Double = 660.0,
    val lowFuelWarningKm: Double = 80.0,

    // GPS calibration (used from Phase 3)
    /** Shown speed = GPS speed x (1 + this/100). Bike clusters usually over-read, so default +5%. Tune against your cluster. */
    val speedCorrectionPercent: Double = 5.0,
    /** Applied to odometer / trip / ride distance. 0 = trust GPS. */
    val distanceCorrectionPercent: Double = 0.0,

    // Vehicle status (lean-based "Parked" detection)
    /** Gravity vector (phone axes) captured with the bike upright, "x,y,z". null = not calibrated yet. */
    val uprightGravity: String? = null,
    /** Sideways lean (degrees) at standstill that counts as "on the side stand". */
    val parkedLeanDeg: Double = 8.0,

    // Fuel
    val fuelType: String = "Petrol",
    /** Prefilled price per litre (INR) when there is no earlier refuel to copy it from. */
    val defaultFuelPrice: Double = 100.0,
    /** Efficiency chosen from measured full-to-full data. null = use the configured (range / capacity) value. */
    val efficiencyOverrideKmPerL: Double? = null,

    // Dashboard (used from Phase 2)
    /** Speeds (km/h) at which the recommendation moves up: 1->2, 2->3, 3->4, 4->5. */
    val gearBoundariesKmh: List<Int> = SettingsRules.DEFAULT_GEAR_BOUNDARIES,
    val speedometerMaxKmh: Int = 120,
    val use24HourClock: Boolean = false,
    val keepScreenAwake: Boolean = true,
    /** null = follow system brightness; otherwise 0.05..1.0 window brightness. */
    val brightnessOverride: Float? = null,
    val accent: AccentKey = AccentKey.CYAN,
    /** Fixed app orientation: LANDSCAPE or PORTRAIT. Fuel screen always overrides to portrait. */
    val orientation: String = "LANDSCAPE",
    /** Persisted Storage Access Framework tree URIs, separated by newlines. Empty means all indexed music. */
    val musicFolderUris: String = "",
) {
    /** Configured efficiency assumption. Derived from range and capacity; capacity is NOT derived from range. */
    val efficiencyKmPerLitre: Double
        get() = if (tankCapacityLitres > 0) fullTankRangeKm / tankCapacityLitres else 0.0

    /** What range and fuel estimates actually use: the measured override if you chose one, else the configured value. */
    val effectiveEfficiencyKmPerL: Double
        get() = efficiencyOverrideKmPerL ?: efficiencyKmPerLitre
}
