package com.mk.dashboard

import android.app.Application
import com.mk.dashboard.data.dashboard.DashboardRepository
import com.mk.dashboard.data.fuel.FuelRepository
import com.mk.dashboard.data.db.AppDatabase
import com.mk.dashboard.data.settings.SettingsRepository
import com.mk.dashboard.data.tracking.CounterStore
import com.mk.dashboard.data.tracking.RoomCounterStorage
import com.mk.dashboard.data.tracking.TrackingRepository
import com.mk.dashboard.data.vehicle.VehicleStatusRepository
import com.mk.dashboard.platform.location.FusedLocationSource
import com.mk.dashboard.widgets.builtin.BuiltinWidgets
import com.mk.dashboard.platform.music.MusicPlayback

/** Application object; holds app-wide singletons (simple manual DI, no framework needed). */
class DashboardApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(applicationContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(applicationContext) }
    val dashboardRepository: DashboardRepository by lazy { DashboardRepository(database) }
    val trackingRepository: TrackingRepository by lazy {
        TrackingRepository(
            settingsRepository,
            RoomCounterStorage(database.counterDao(), CounterStore(applicationContext)),
            FusedLocationSource(applicationContext),
        )
    }

    val fuelRepository: FuelRepository by lazy { FuelRepository(database, settingsRepository, trackingRepository) }
    val vehicleStatusRepository: VehicleStatusRepository by lazy {
        VehicleStatusRepository(applicationContext, settingsRepository, trackingRepository)
    }

    override fun onCreate() {
        super.onCreate()
        MusicPlayback.initialize(this)
        BuiltinWidgets.registerAll()
    }
}
