package com.mk.dashboard.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dashboard_settings")

class SettingsRepository(private val context: Context) {

    val settings: Flow<DashboardSettings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    /** Read-modify-write inside one DataStore transaction; result is sanitised before saving. */
    suspend fun update(transform: (DashboardSettings) -> DashboardSettings) {
        context.dataStore.edit { prefs ->
            prefs.write(SettingsRules.sanitize(transform(prefs.toSettings())))
        }
    }

    private object K {
        val autoDetect = booleanPreferencesKey("auto_ride_detection")
        val devAddr = stringPreferencesKey("tracked_device_address")
        val devName = stringPreferencesKey("tracked_device_name")
        val grace = intPreferencesKey("disconnect_grace_s")
        val tank = doublePreferencesKey("tank_capacity_l")
        val range = doublePreferencesKey("full_tank_range_km")
        val lowFuel = doublePreferencesKey("low_fuel_km")
        val speedCorr = doublePreferencesKey("speed_correction_pct")
        val distCorr = doublePreferencesKey("distance_correction_pct")
        val uprightG = stringPreferencesKey("upright_gravity")
        val parkedLean = doublePreferencesKey("parked_lean_deg")
        val fuelType = stringPreferencesKey("fuel_type")
        val fuelPrice = doublePreferencesKey("default_fuel_price")
        val effOverride = doublePreferencesKey("efficiency_override")
        val gears = stringPreferencesKey("gear_boundaries")
        val speedMax = intPreferencesKey("speedometer_max")
        val h24 = booleanPreferencesKey("clock_24h")
        val awake = booleanPreferencesKey("keep_awake")
        val brightness = floatPreferencesKey("brightness_override")
        val accent = stringPreferencesKey("accent")
        val orientation = stringPreferencesKey("display_orientation")
        val musicFolders = stringPreferencesKey("music_folder_uris")
    }

    private fun Preferences.toSettings(): DashboardSettings {
        val d = DashboardSettings()
        return SettingsRules.sanitize(
            DashboardSettings(
                autoRideDetection = this[K.autoDetect] ?: d.autoRideDetection,
                trackedDeviceAddress = this[K.devAddr],
                trackedDeviceName = this[K.devName],
                disconnectGraceSeconds = this[K.grace] ?: d.disconnectGraceSeconds,
                tankCapacityLitres = this[K.tank] ?: d.tankCapacityLitres,
                fullTankRangeKm = this[K.range] ?: d.fullTankRangeKm,
                lowFuelWarningKm = this[K.lowFuel] ?: d.lowFuelWarningKm,
                speedCorrectionPercent = this[K.speedCorr] ?: d.speedCorrectionPercent,
                uprightGravity = this[K.uprightG],
                parkedLeanDeg = this[K.parkedLean] ?: d.parkedLeanDeg,
                fuelType = this[K.fuelType] ?: d.fuelType,
                defaultFuelPrice = this[K.fuelPrice] ?: d.defaultFuelPrice,
                efficiencyOverrideKmPerL = this[K.effOverride],
                distanceCorrectionPercent = this[K.distCorr] ?: d.distanceCorrectionPercent,
                gearBoundariesKmh = this[K.gears]?.let(SettingsRules::parseGearBoundaries)
                    ?: d.gearBoundariesKmh,
                speedometerMaxKmh = this[K.speedMax] ?: d.speedometerMaxKmh,
                use24HourClock = this[K.h24] ?: d.use24HourClock,
                keepScreenAwake = this[K.awake] ?: d.keepScreenAwake,
                brightnessOverride = this[K.brightness],
                accent = this[K.accent]?.let { name -> AccentKey.entries.firstOrNull { it.name == name } }
                    ?: d.accent,
                orientation = this[K.orientation]?.takeIf { it == "LANDSCAPE" || it == "PORTRAIT" } ?: d.orientation,
                musicFolderUris = this[K.musicFolders] ?: d.musicFolderUris,
            )
        )
    }

    private fun MutablePreferences.write(s: DashboardSettings) {
        this[K.autoDetect] = s.autoRideDetection
        val addr = s.trackedDeviceAddress
        if (addr != null) this[K.devAddr] = addr else remove(K.devAddr)
        val name = s.trackedDeviceName
        if (name != null) this[K.devName] = name else remove(K.devName)
        this[K.grace] = s.disconnectGraceSeconds
        this[K.tank] = s.tankCapacityLitres
        this[K.range] = s.fullTankRangeKm
        this[K.lowFuel] = s.lowFuelWarningKm
        this[K.speedCorr] = s.speedCorrectionPercent
        val ug = s.uprightGravity
        if (ug != null) this[K.uprightG] = ug else remove(K.uprightG)
        this[K.parkedLean] = s.parkedLeanDeg
        this[K.fuelType] = s.fuelType
        this[K.fuelPrice] = s.defaultFuelPrice
        val eo = s.efficiencyOverrideKmPerL
        if (eo != null) this[K.effOverride] = eo else remove(K.effOverride)
        this[K.distCorr] = s.distanceCorrectionPercent
        this[K.gears] = SettingsRules.formatGearBoundaries(s.gearBoundariesKmh)
        this[K.speedMax] = s.speedometerMaxKmh
        this[K.h24] = s.use24HourClock
        this[K.awake] = s.keepScreenAwake
        val b = s.brightnessOverride
        if (b != null) this[K.brightness] = b else remove(K.brightness)
        this[K.accent] = s.accent.name
        this[K.orientation] = if (s.orientation == "PORTRAIT") "PORTRAIT" else "LANDSCAPE"
        this[K.musicFolders] = s.musicFolderUris
    }
}
