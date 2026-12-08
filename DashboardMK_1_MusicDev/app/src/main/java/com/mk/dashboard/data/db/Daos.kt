package com.mk.dashboard.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DashboardDao {
    @Query("SELECT * FROM dashboard_profile ORDER BY sortOrder, id")
    fun observeProfiles(): Flow<List<DashboardProfileEntity>>

    @Query("SELECT * FROM widget_instance WHERE profileId = :profileId ORDER BY id")
    fun observeWidgets(profileId: Long): Flow<List<WidgetEntity>>

    @Query("SELECT COUNT(*) FROM dashboard_profile")
    suspend fun profileCount(): Int

    @Query("SELECT * FROM dashboard_profile WHERE id = :id")
    suspend fun getProfile(id: Long): DashboardProfileEntity?

    @Query("SELECT * FROM widget_instance WHERE profileId = :profileId ORDER BY id")
    suspend fun widgetsOnce(profileId: Long): List<WidgetEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM dashboard_profile")
    suspend fun maxSortOrder(): Int

    @Query("DELETE FROM widget_instance WHERE id = :id")
    suspend fun deleteWidgetById(id: Long)

    @Query("SELECT id FROM dashboard_profile ORDER BY sortOrder, id LIMIT 1")
    suspend fun firstProfileId(): Long?

    @Insert suspend fun insertProfile(profile: DashboardProfileEntity): Long
    @Insert suspend fun insertWidget(widget: WidgetEntity): Long
    @Insert suspend fun insertWidgets(widgets: List<WidgetEntity>)
    @Update suspend fun updateProfile(profile: DashboardProfileEntity)
    @Update suspend fun updateWidget(widget: WidgetEntity)
    @Delete suspend fun deleteWidget(widget: WidgetEntity)

    @Query("DELETE FROM dashboard_profile WHERE id = :id")
    suspend fun deleteProfile(id: Long)

    @Query("UPDATE dashboard_profile SET isDefault = (id = :id)")
    suspend fun setDefault(id: Long)
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_entry ORDER BY timestampMs DESC, id DESC")
    fun observeAll(): Flow<List<FuelEntryEntity>>

    @Query("SELECT MAX(timestampMs) FROM fuel_entry")
    suspend fun latestTimestamp(): Long?

    @Insert suspend fun insert(entry: FuelEntryEntity): Long
    @Update suspend fun update(entry: FuelEntryEntity)

    @Query("DELETE FROM fuel_entry WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CounterDao {
    @Query("SELECT * FROM counters WHERE id = 1")
    suspend fun get(): CounterEntity?

    @Upsert suspend fun upsert(entity: CounterEntity)
}
