package com.mk.dashboard.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "dashboard_profile")
data class DashboardProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val pageCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Position and configuration of one widget. [typeId] is a string (not an enum) so layouts stay loadable when
 * widget types are added or removed. [configJson] is owned by the widget type; [configVersion] lets a type migrate it.
 */
@Entity(
    tableName = "widget_instance",
    foreignKeys = [ForeignKey(
        entity = DashboardProfileEntity::class,
        parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("profileId")]
)
data class WidgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val page: Int = 0,
    val typeId: String,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val configJson: String = "{}",
    val configVersion: Int = 1,
)

/** Single-row table (id = 1) holding the persistent odometer and Trip A. */
@Entity(tableName = "counters")
data class CounterEntity(
    @PrimaryKey val id: Int = 1,
    val odometerKm: Double,
    val tripKm: Double,
    /** Distance since the fuel estimate was last anchored (refuel or manual level). Not user-resettable. */
    @ColumnInfo(defaultValue = "0") val fuelKm: Double = 0.0,
    /** Estimated litres in the tank at the anchor. Negative = never set (assume a full tank). */
    @ColumnInfo(defaultValue = "-1") val fuelAnchorL: Double = -1.0,
)

@Entity(tableName = "fuel_entry")
data class FuelEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val odometerKm: Double,
    val litres: Double,
    val pricePerLitre: Double,
    val totalCost: Double,
    val fullTank: Boolean,
    val notes: String = "",
)
