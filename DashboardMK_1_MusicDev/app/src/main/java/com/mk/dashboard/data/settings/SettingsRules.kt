package com.mk.dashboard.data.settings

/** Pure, unit-tested validation rules for settings. No Android dependencies. */
object SettingsRules {
    const val GEAR_COUNT = 5
    val FUEL_TYPES = listOf("Petrol", "Premium petrol", "E10", "Other")
    val DEFAULT_GEAR_BOUNDARIES = listOf(15, 30, 45, 60)

    /** "15,30,45,60" -> [15,30,45,60]; null if not exactly 4 strictly ascending values in 1..200. */
    fun parseGearBoundaries(text: String): List<Int>? {
        val parts = text.split(',').map { it.trim() }
        if (parts.size != GEAR_COUNT - 1) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        if (nums.any { it <= 0 || it > 200 }) return null
        if (nums.zipWithNext().any { (a, b) -> b <= a }) return null
        return nums
    }

    fun formatGearBoundaries(values: List<Int>): String = values.joinToString(",")

    /** Clamp everything into sane ranges so a bad write can never corrupt behaviour. */
    fun sanitize(s: DashboardSettings): DashboardSettings = s.copy(
        disconnectGraceSeconds = s.disconnectGraceSeconds.coerceIn(10, 1800),
        tankCapacityLitres = s.tankCapacityLitres.coerceIn(1.0, 30.0),
        fullTankRangeKm = s.fullTankRangeKm.coerceIn(50.0, 2000.0),
        lowFuelWarningKm = s.lowFuelWarningKm.coerceIn(0.0, 500.0),
        speedometerMaxKmh = s.speedometerMaxKmh.coerceIn(80, 200),
        speedCorrectionPercent = s.speedCorrectionPercent.coerceIn(-10.0, 25.0),
        distanceCorrectionPercent = s.distanceCorrectionPercent.coerceIn(-10.0, 10.0),
        parkedLeanDeg = s.parkedLeanDeg.coerceIn(3.0, 30.0),
        defaultFuelPrice = s.defaultFuelPrice.coerceIn(1.0, 1000.0),
        efficiencyOverrideKmPerL = s.efficiencyOverrideKmPerL?.coerceIn(5.0, 200.0),
        fuelType = if (s.fuelType in FUEL_TYPES) s.fuelType else FUEL_TYPES.first(),
        brightnessOverride = s.brightnessOverride?.coerceIn(0.05f, 1f),
        gearBoundariesKmh = parseGearBoundaries(formatGearBoundaries(s.gearBoundariesKmh))
            ?: DEFAULT_GEAR_BOUNDARIES,
    )
}
