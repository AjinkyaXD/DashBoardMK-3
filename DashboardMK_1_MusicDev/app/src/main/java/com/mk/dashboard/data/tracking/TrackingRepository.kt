package com.mk.dashboard.data.tracking

import android.os.SystemClock
import com.mk.dashboard.core.gps.GpsFix
import com.mk.dashboard.core.tracking.TrackingEngine
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.data.settings.SettingsRepository
import com.mk.dashboard.platform.location.LocationSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * App-wide owner of GPS tracking, ride session and persistent counters.
 * GPS runs only while the Ride screen is visible or a ride is active. Everything mutates on one serial dispatcher.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrackingRepository(
    private val settingsRepo: SettingsRepository,
    private val store: CounterStorage,
    private val locationSource: LocationSource,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val engine = TrackingEngine()
    private val loaded = CompletableDeferred<Unit>()

    private val _state = MutableStateFlow(TrackingState())
    val state: StateFlow<TrackingState> = _state.asStateFlow()

    private var settings = DashboardSettings()
    private var odometerKm = 0.0
    private var tripKm = 0.0
    private var fuelKm = 0.0
    private var fuelAnchorL = -1.0
    private var dirty = false

    private val screenOwners = mutableSetOf<String>()
    private var rideActive = false
    private var locationJob: Job? = null

    private var gps = GpsStatus.OFF
    private var speed = 0f
    private var raw = 0f
    private var accuracy: Float? = null
    private var bearing: Float? = null
    private var lastFixAt = 0L

    init {
        scope.launch {
            val c = store.read()
            odometerKm = c.odometerKm; tripKm = c.tripKm; fuelKm = c.fuelKm; fuelAnchorL = c.fuelAnchorL
            loaded.complete(Unit)
            publish()
        }
        scope.launch { settingsRepo.settings.collect { settings = it } }
        scope.launch { while (true) { delay(1_000); watchdog() } }
        scope.launch { while (true) { delay(5_000); persistIfDirty() } }
    }

    // ---- public API (callable from any thread) ----

    /** UI visible -> true. Call again after permission changes; it is idempotent. */
    fun setScreenActive(active: Boolean, owner: String = "ride") {
        scope.launch {
            if (active) screenOwners.add(owner) else screenOwners.remove(owner)
            updateLocationJob()
        }
    }

    fun startRide() {
        scope.launch {
            if (rideActive) return@launch
            rideActive = true
            engine.startRide()
            updateLocationJob()
            publish()
        }
    }

    fun stopRide() {
        scope.launch {
            if (!rideActive) return@launch
            rideActive = false
            persistIfDirty()
            updateLocationJob()
            publish()
        }
    }

    /** Manual correction. Touches ONLY the odometer (not Trip A, not ride distance). */
    fun setOdometerKm(km: Double) {
        scope.launch { loaded.await(); odometerKm = km.coerceAtLeast(0.0); dirty = true; persistIfDirty(); publish() }
    }

    fun resetTripA() {
        scope.launch { loaded.await(); tripKm = 0.0; dirty = true; persistIfDirty(); publish() }
    }

    /**
     * Anchors the fuel estimate: the tank holds [litres] now, and fuel distance restarts at 0.
     * A saved refuel also resets Trip A ([resetTrip]); a manual level correction does not.
     * Never touches the odometer.
     */
    fun setFuelAnchor(litres: Double, resetTrip: Boolean) {
        scope.launch {
            loaded.await()
            fuelAnchorL = litres.coerceAtLeast(0.0); fuelKm = 0.0
            if (resetTrip) tripKm = 0.0
            dirty = true; persistIfDirty(); publish()
        }
    }

    fun flush() { scope.launch { persistIfDirty() } }

    // ---- internals (serial dispatcher) ----

    private fun updateLocationJob() {
        val need = screenOwners.isNotEmpty() || rideActive
        if (need) {
            if (!locationSource.hasPermission()) { gps = GpsStatus.NO_PERMISSION; clearLive(); publish(); return }
            if (locationJob?.isActive != true) {
                gps = GpsStatus.SEARCHING; clearLive(); publish()
                locationJob = scope.launch {
                    loaded.await()
                    try {
                        locationSource.fixes().collect { onFix(it) }
                    } catch (e: SecurityException) {
                        gps = GpsStatus.NO_PERMISSION; clearLive(); publish()
                    } catch (e: Exception) {
                        gps = GpsStatus.LOST; clearLive(); publish()
                    }
                }
            }
        } else {
            locationJob?.cancel(); locationJob = null
            engine.onGpsLost()
            gps = GpsStatus.OFF; clearLive(); publish()
            scope.launch { persistIfDirty() }
        }
    }

    private fun clearLive() { speed = 0f; raw = 0f; accuracy = null }

    private fun onFix(fix: GpsFix) {
        lastFixAt = SystemClock.elapsedRealtime()
        val s = settings
        val r = engine.onFix(
            fix, rideActive,
            speedFactor = 1.0 + s.speedCorrectionPercent / 100.0,
            distanceFactor = 1.0 + s.distanceCorrectionPercent / 100.0,
        )
        accuracy = fix.accuracyM
        if (r.accepted) {
            gps = GpsStatus.OK
            speed = r.speedKmh
            raw = r.rawKmh
            // Course over ground is unreliable when (almost) stationary: only update while moving.
            if (r.rawKmh >= 5f && fix.bearingDeg != null) bearing = fix.bearingDeg
            if (rideActive && r.deltaMetres > 0.0) {
                val km = r.deltaMetres / 1000.0
                odometerKm += km; tripKm += km; fuelKm += km; dirty = true
            }
        }
        publish()
    }

    private fun watchdog() {
        if (locationJob?.isActive != true || gps != GpsStatus.OK) return
        if (SystemClock.elapsedRealtime() - lastFixAt > 3_000L) {
            gps = GpsStatus.LOST; clearLive(); engine.onGpsLost(); publish()
        }
    }

    private suspend fun persistIfDirty() {
        if (!dirty) return
        dirty = false
        store.write(CounterStore.Counters(odometerKm, tripKm, fuelKm, fuelAnchorL))
    }

    private fun publish() {
        val st = engine.stats
        _state.value = TrackingState(
            gps = gps, rideActive = rideActive,
            speedKmh = speed, rawSpeedKmh = raw, accuracyM = accuracy, bearingDeg = bearing,
            rideDistanceKm = st.distanceM / 1000.0,
            rideAvgKmh = if (st.started) st.avgKmh else null,
            rideMaxKmh = st.maxKmh,
            tripKm = tripKm, odometerKm = odometerKm, fuelKm = fuelKm, fuelAnchorL = fuelAnchorL,
        )
    }
}
