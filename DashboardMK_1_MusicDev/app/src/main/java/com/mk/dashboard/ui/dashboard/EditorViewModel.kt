package com.mk.dashboard.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.core.layout.ActiveLayout
import com.mk.dashboard.core.layout.DashboardProfile
import com.mk.dashboard.core.layout.GridRect
import com.mk.dashboard.core.layout.WidgetInstance
import com.mk.dashboard.core.vehicle.VehicleStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Every change is written to Room immediately, so leaving the editor (or being auto-locked) never loses work. */
class EditorViewModel(private val app: DashboardApp) : ViewModel() {
    private val repo = app.dashboardRepository

    val layout: StateFlow<ActiveLayout> = repo.activeLayout
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repo.fallback)

    val status: StateFlow<VehicleStatus> = app.vehicleStatusRepository.status

    /** Keeps GPS (and so the moving/stopped lock) live while the editor is open. */
    fun setScreenActive(active: Boolean) = app.trackingRepository.setScreenActive(active, "editor")

    fun update(w: WidgetInstance) { viewModelScope.launch { repo.updateWidget(w) } }

    fun add(profileId: Long, typeId: String, rect: GridRect, config: Map<String, String>) {
        viewModelScope.launch { repo.addWidget(profileId, 0, typeId, rect, config) }
    }

    fun delete(id: Long) { viewModelScope.launch { repo.deleteWidget(id) } }

    companion object {
        val Factory = viewModelFactory {
            initializer { EditorViewModel(this[APPLICATION_KEY] as DashboardApp) }
        }
    }
}

class LayoutsViewModel(private val app: DashboardApp) : ViewModel() {
    private val repo = app.dashboardRepository

    val profiles: StateFlow<List<DashboardProfile>> = repo.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeId: StateFlow<Long> = repo.activeLayout.map { it.profile.id }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repo.fallback.profile.id)

    val status: StateFlow<VehicleStatus> = app.vehicleStatusRepository.status

    fun select(id: Long) = repo.select(id)
    fun create(blank: Boolean) { viewModelScope.launch { repo.createProfile("Dashboard ${profiles.value.size + 1}", blank) } }
    fun rename(id: Long, name: String) { viewModelScope.launch { repo.renameProfile(id, name) } }
    fun duplicate(id: Long) { viewModelScope.launch { repo.duplicateProfile(id) } }
    fun setDefault(id: Long) { viewModelScope.launch { repo.setDefault(id) } }
    fun delete(id: Long, onResult: (Boolean) -> Unit) { viewModelScope.launch { onResult(repo.deleteProfile(id)) } }

    companion object {
        val Factory = viewModelFactory {
            initializer { LayoutsViewModel(this[APPLICATION_KEY] as DashboardApp) }
        }
    }
}
