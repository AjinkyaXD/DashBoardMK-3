package com.mk.dashboard.data.tracking

import com.mk.dashboard.data.db.CounterDao
import com.mk.dashboard.data.db.CounterEntity

interface CounterStorage {
    suspend fun read(): CounterStore.Counters
    suspend fun write(c: CounterStore.Counters)
}

/**
 * Room-backed counters. On the very first read it imports the values saved by the earlier DataStore version,
 * so the odometer carries over. The old DataStore file is left untouched.
 */
class RoomCounterStorage(
    private val dao: CounterDao,
    private val legacy: CounterStore,
) : CounterStorage {

    override suspend fun read(): CounterStore.Counters {
        dao.get()?.let { return CounterStore.Counters(it.odometerKm, it.tripKm, it.fuelKm, it.fuelAnchorL) }
        val old = legacy.read()
        dao.upsert(CounterEntity(1, old.odometerKm, old.tripKm))
        return old
    }

    override suspend fun write(c: CounterStore.Counters) {
        dao.upsert(CounterEntity(1, c.odometerKm, c.tripKm, c.fuelKm, c.fuelAnchorL))
    }
}
