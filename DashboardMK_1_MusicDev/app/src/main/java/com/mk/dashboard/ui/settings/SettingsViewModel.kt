package com.mk.dashboard.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.data.settings.SettingsRepository
import com.mk.dashboard.data.tracking.TrackingRepository
import com.mk.dashboard.data.tracking.TrackingState
import com.mk.dashboard.data.vehicle.VehicleStatusRepository
import com.mk.dashboard.core.vehicle.VehicleStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repo: SettingsRepository,
    private val tracking: TrackingRepository,
    private val vehicleRepo: VehicleStatusRepository,
) : ViewModel() {

    val settings: StateFlow<DashboardSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardSettings())

    val counters: StateFlow<TrackingState> = tracking.state

    val vehicle: StateFlow<VehicleStatus> = vehicleRepo.status

    fun calibrateUpright(onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(vehicleRepo.calibrateUpright()) }
    }

    fun update(transform: (DashboardSettings) -> DashboardSettings) {
        viewModelScope.launch { repo.update(transform) }
    }

    fun setOdometerKm(km: Double) = tracking.setOdometerKm(km)
    fun resetTripA() = tracking.resetTripA()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as DashboardApp
                SettingsViewModel(app.settingsRepository, app.trackingRepository, app.vehicleStatusRepository)
            }
        }
    }
}
