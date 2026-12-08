package com.mk.dashboard.data.vehicle

import android.content.Context
import android.os.SystemClock
import com.mk.dashboard.core.vehicle.LeanMath
import com.mk.dashboard.core.vehicle.Vec3
import com.mk.dashboard.core.vehicle.VehicleStatus
import com.mk.dashboard.core.vehicle.VehicleStatusTracker
import com.mk.dashboard.data.settings.SettingsRepository
import com.mk.dashboard.data.tracking.GpsStatus
import com.mk.dashboard.data.tracking.TrackingRepository
import com.mk.dashboard.platform.sensors.gravityFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/** Drive / Stopped / Parked, shared by every screen and widget. Sensors run only while something observes it. */
class VehicleStatusRepository(
    context: Context,
    private val settingsRepo: SettingsRepository,
    tracking: TrackingRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val tracker = VehicleStatusTracker()

    private val gravity: StateFlow<Vec3?> =
        gravityFlow(context).stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    private val ticker = flow { while (true) { emit(SystemClock.elapsedRealtime()); delay(250) } }

    val status: StateFlow<VehicleStatus> = combine(
        tracking.state, gravity, settingsRepo.settings, ticker
    ) { t, g, s, now ->
        val upright = Vec3.parse(s.uprightGravity)
        val lean = if (g != null && upright != null) LeanMath.leanDegrees(g, upright)?.let { abs(it).toFloat() } else null
        tracker.update(
            nowMs = now,
            speedKmh = t.speedKmh,
            gpsOk = t.gps == GpsStatus.OK,
            leanAbsDeg = lean,
            leanEnterDeg = s.parkedLeanDeg.toFloat(),
        )
    }.onStart { tracker.reset() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), VehicleStatus())

    /** Stores the current gravity vector as "bike upright". Returns false if no sensor reading arrived. */
    suspend fun calibrateUpright(): Boolean {
        val g = withTimeoutOrNull(2_500) { gravity.filterNotNull().first() } ?: return false
        settingsRepo.update { it.copy(uprightGravity = g.toCsv()) }
        return true
    }
}
