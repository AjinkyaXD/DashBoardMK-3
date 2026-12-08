package com.mk.dashboard.ui.fuel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.core.fuel.FuelEntry
import com.mk.dashboard.core.fuel.FuelEstimate
import com.mk.dashboard.data.settings.DashboardSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FuelViewModel(private val app: DashboardApp) : ViewModel() {
    private val repo = app.fuelRepository
    private fun <T> kotlinx.coroutines.flow.Flow<T>.hold(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val entries: StateFlow<List<FuelEntry>> = repo.entries.hold(emptyList())
    val estimate: StateFlow<FuelEstimate> = repo.estimate.hold(FuelEstimate())
    val settings: StateFlow<DashboardSettings> = app.settingsRepository.settings.hold(DashboardSettings())
    val odometerKm: StateFlow<Double> = app.trackingRepository.state.map { it.odometerKm }.hold(0.0)

    fun save(entry: FuelEntry) { viewModelScope.launch { repo.save(entry) } }
    fun delete(id: Long) { viewModelScope.launch { repo.delete(id) } }
    fun setLevel(litres: Double) { viewModelScope.launch { repo.setCurrentLevel(litres) } }
    fun setEfficiency(kmPerL: Double?) { viewModelScope.launch { repo.setEfficiencyOverride(kmPerL) } }

    companion object {
        val Factory = viewModelFactory {
            initializer { FuelViewModel(this[APPLICATION_KEY] as DashboardApp) }
        }
    }
}
