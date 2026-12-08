package com.mk.dashboard.data.tracking

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.counterStore: DataStore<Preferences> by preferencesDataStore(name = "counters")

/** Persistent odometer and Trip A (km). Separate from settings so counters are never touched by settings writes. */
class CounterStore(private val context: Context) : CounterStorage {
    data class Counters(
        val odometerKm: Double = 0.0,
        val tripKm: Double = 0.0,
        val fuelKm: Double = 0.0,
        val fuelAnchorL: Double = -1.0,
    )

    private val odo = doublePreferencesKey("odometer_km")
    private val trip = doublePreferencesKey("trip_a_km")

    override suspend fun read(): Counters = context.counterStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { Counters(it[odo] ?: 0.0, it[trip] ?: 0.0) }
        .first()

    override suspend fun write(c: Counters) {
        context.counterStore.edit { it[odo] = c.odometerKm; it[trip] = c.tripKm }
    }
}
