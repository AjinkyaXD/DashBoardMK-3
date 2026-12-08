package com.mk.dashboard.data.fuel

import com.mk.dashboard.core.fuel.FuelEntry
import com.mk.dashboard.core.fuel.FuelEstimate
import com.mk.dashboard.core.fuel.FuelEstimator
import com.mk.dashboard.data.db.AppDatabase
import com.mk.dashboard.data.db.FuelEntryEntity
import com.mk.dashboard.data.settings.SettingsRepository
import com.mk.dashboard.data.tracking.TrackingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Refuel log (Room) plus the live fuel ESTIMATE (distance from the tracking engine, anchored by refuels). */
class FuelRepository(
    db: AppDatabase,
    private val settingsRepo: SettingsRepository,
    private val tracking: TrackingRepository,
) {
    private val dao = db.fuelDao()

    val entries: Flow<List<FuelEntry>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    val estimate: Flow<FuelEstimate> = combine(tracking.state, settingsRepo.settings) { t, s ->
        FuelEstimator.estimate(t.fuelAnchorL, t.fuelKm, s.tankCapacityLitres, s.effectiveEfficiencyKmPerL)
    }

    /**
     * New entry (id 0): stored, and if it is the newest it re-anchors the estimate (full tank = capacity,
     * partial = previous estimate + litres, capped) and resets Trip A. Editing an existing entry only changes
     * the log and analytics, never the live estimate.
     */
    suspend fun save(entry: FuelEntry) {
        if (entry.id != 0L) { dao.update(entry.toEntity()); return }
        val newest = dao.latestTimestamp()?.let { entry.timestampMs >= it } ?: true
        val before = estimate.first()
        dao.insert(entry.toEntity())
        if (newest) {
            val cap = settingsRepo.settings.first().tankCapacityLitres
            tracking.setFuelAnchor(FuelEstimator.afterRefuel(before.litres, entry.litres, entry.fullTank, cap), resetTrip = true)
        }
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Manual correction of the estimated level. Does not touch Trip A or the odometer. */
    suspend fun setCurrentLevel(litres: Double) {
        val cap = settingsRepo.settings.first().tankCapacityLitres
        tracking.setFuelAnchor(litres.coerceIn(0.0, cap), resetTrip = false)
    }

    /** null = go back to the configured efficiency. */
    suspend fun setEfficiencyOverride(kmPerL: Double?) {
        settingsRepo.update { it.copy(efficiencyOverrideKmPerL = kmPerL) }
    }
}

internal fun FuelEntryEntity.toModel() = FuelEntry(id, timestampMs, odometerKm, litres, pricePerLitre, fullTank, notes)

internal fun FuelEntry.toEntity() = FuelEntryEntity(
    id = id, timestampMs = timestampMs, odometerKm = odometerKm, litres = litres,
    pricePerLitre = pricePerLitre, totalCost = totalCost, fullTank = fullTank, notes = notes
)
