package com.mk.dashboard.ui.ride

import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.core.fuel.FuelEstimate
import com.mk.dashboard.core.gear.GearRecommender
import com.mk.dashboard.core.gps.GpsQuality
import com.mk.dashboard.core.layout.ActiveLayout
import com.mk.dashboard.core.layout.DashboardProfile
import com.mk.dashboard.core.vehicle.Motion
import com.mk.dashboard.core.vehicle.VehicleStatus
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.data.tracking.GpsStatus
import com.mk.dashboard.data.tracking.TrackingState
import com.mk.dashboard.platform.sensors.BatteryInfo
import com.mk.dashboard.platform.sensors.batteryFlow
import com.mk.dashboard.platform.service.RideTrackingService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt

class RideViewModel(private val app: DashboardApp) : ViewModel() {

    private val tracking = app.trackingRepository
    private val recommender = GearRecommender()

    private val demoEnabled = MutableStateFlow(false)
    private val demoSpeed = MutableStateFlow(50f)
    private val autoSweep = MutableStateFlow(false)
    private val demoFuel = MutableStateFlow(0.7f)

    val demo: StateFlow<DemoControls> = combine(demoEnabled, demoSpeed, autoSweep, demoFuel) { e, s, a, f ->
        DemoControls(e, s, a, f)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DemoControls())

    /** The saved dashboard layout (starts with the built-in default so the first frame is already the cluster). */
    val layout: StateFlow<ActiveLayout> = app.dashboardRepository.activeLayout
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), app.dashboardRepository.fallback)

    private val ticker = flow { while (true) { emit(SystemClock.elapsedRealtime()); delay(250) } }

    val profiles: StateFlow<List<DashboardProfile>> = app.dashboardRepository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectProfile(id: Long) = app.dashboardRepository.select(id)

    private val trackingAndVehicle = combine(
        tracking.state, app.vehicleStatusRepository.status, app.fuelRepository.estimate
    ) { t, v, f -> Triple(t, v, f) }

    val state: StateFlow<RideUiState> = combine(
        app.settingsRepository.settings,
        trackingAndVehicle,
        demo,
        batteryFlow(app).onStart { emit(null) },
        ticker,
    ) { settings, tv, d, battery, now ->
        if (d.enabled) buildDemo(settings, d, battery, now) else buildReal(settings, tv.first, tv.second, tv.third, battery, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RideUiState())

    init {
        viewModelScope.launch {
            autoSweep.collectLatest { on ->
                if (on) {
                    var t = 0.0
                    while (true) {
                        demoSpeed.value = (55.0 - 55.0 * cos(t)).toFloat()
                        t += 0.04
                        delay(60)
                    }
                }
            }
        }
    }

    // ---- actions ----
    fun setScreenActive(active: Boolean) = tracking.setScreenActive(active)

    /** Starts the foreground service, which starts the ride. Returns false if Android refused. */
    fun startRide(): Boolean {
        demoEnabled.value = false; autoSweep.value = false
        return try {
            ContextCompat.startForegroundService(
                app, Intent(app, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_START)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun stopRide() = tracking.stopRide()

    fun setDemoEnabled(on: Boolean) { demoEnabled.value = on; if (!on) autoSweep.value = false }
    fun setDemoSpeed(v: Float) { demoSpeed.value = v }
    fun setAutoSweep(on: Boolean) { autoSweep.value = on }
    fun setDemoFuel(v: Float) { demoFuel.value = v }

    // ---- state builders ----
    private fun buildReal(s: DashboardSettings, t: TrackingState, v: VehicleStatus, f: FuelEstimate, bat: BatteryInfo?, now: Long): RideUiState {
        val valid = t.gps == GpsStatus.OK
        val speed = if (valid) t.speedKmh else 0f
        return RideUiState(
            speedKmh = speed,
            rawSpeedKmh = if (valid) t.rawSpeedKmh else 0f,
            speedValid = valid,
            speedCorrectionPercent = s.speedCorrectionPercent,
            speedMaxKmh = s.speedometerMaxKmh,
            gear = recommender.update(speed, now, s.gearBoundariesKmh),
            fuelRangeKm = f.rangeKm,                  // ESTIMATE: distance since last refuel / efficiency
            lowFuel = f.rangeKm < s.lowFuelWarningKm,
            fuelFraction = f.fraction,
            fuelLitres = f.litres,
            avgSpeedKmh = t.rideAvgKmh?.roundToInt(),
            tripKm = t.tripKm,
            odometerKm = t.odometerKm,
            rideActive = t.rideActive,
            rideKm = t.rideDistanceKm,
            gpsBars = if (valid) GpsQuality.bars(t.accuracyM) else 0,
            gpsLabel = gpsLabel(t),
            headingDeg = if (valid) t.bearingDeg else null,
            batteryPercent = bat?.percent,
            charging = bat?.charging == true,
            use24h = s.use24HourClock,
            keepAwake = s.keepScreenAwake,
            isDemo = false,
            vehicleMotion = v.motion,
            leanDeg = v.leanDeg,
            gpsAvailable = valid,
        )
    }

    private fun gpsLabel(t: TrackingState) = when (t.gps) {
        GpsStatus.OK -> t.accuracyM?.let { "GPS ±${it.roundToInt()}m" } ?: "GPS OK"
        GpsStatus.SEARCHING -> "GPS SEARCHING"
        GpsStatus.LOST -> "GPS LOST"
        GpsStatus.NO_PERMISSION -> "NO LOCATION PERMISSION"
        GpsStatus.OFF -> "GPS OFF"
    }

    private fun buildDemo(s: DashboardSettings, d: DemoControls, bat: BatteryInfo?, now: Long): RideUiState {
        val rangeKm = (s.fullTankRangeKm * d.fuelFraction.toDouble()).toInt()
        return RideUiState(
            speedKmh = d.speedKmh, rawSpeedKmh = d.speedKmh, speedValid = true,
            speedCorrectionPercent = s.speedCorrectionPercent,
            speedMaxKmh = s.speedometerMaxKmh,
            gear = recommender.update(d.speedKmh, now, s.gearBoundariesKmh),
            fuelRangeKm = rangeKm, lowFuel = rangeKm < s.lowFuelWarningKm,
            fuelFraction = d.fuelFraction, fuelLitres = d.fuelFraction * s.tankCapacityLitres,
            avgSpeedKmh = DemoData.AVG_SPEED_KMH, tripKm = DemoData.TRIP_KM, odometerKm = DemoData.ODOMETER_KM,
            gpsBars = GpsQuality.bars(DemoData.GPS_ACCURACY_M),
            gpsLabel = "GPS ±${DemoData.GPS_ACCURACY_M.roundToInt()}m",
            headingDeg = DemoData.HEADING_DEG,
            batteryPercent = bat?.percent, charging = bat?.charging == true,
            use24h = s.use24HourClock, keepAwake = s.keepScreenAwake, isDemo = true,
            vehicleMotion = if (d.speedKmh >= 5f) Motion.DRIVE else Motion.STOPPED, gpsAvailable = true,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RideViewModel(this[APPLICATION_KEY] as DashboardApp) }
        }
    }
}
