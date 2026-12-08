package com.mk.dashboard.core.layout

/** One placed widget. [config] is a flat string map owned by the widget type; unknown keys are preserved. */
data class WidgetInstance(
    val id: Long,
    val profileId: Long,
    val page: Int,
    val typeId: String,
    val rect: GridRect,
    val config: Map<String, String> = emptyMap(),
)

data class DashboardProfile(val id: Long, val name: String, val isDefault: Boolean, val pageCount: Int)

data class ActiveLayout(val profile: DashboardProfile, val widgets: List<WidgetInstance>)

/** Stable widget type ids. These strings are stored in the database: never rename an existing one. */
object WidgetTypes {
    const val SPEEDOMETER_ARC = "speedometer_arc"
    const val GEAR_SUGGESTION = "gear_suggestion"
    const val CLOCK = "clock"
    const val FUEL_RANGE = "fuel_range"
    const val INFO_PANEL = "info_panel"
    const val GPS_STATUS = "gps_status"
    const val HEADING = "heading"
    const val BATTERY = "battery"
    const val RIDE_STATUS = "ride_status"
    const val VEHICLE_STATUS = "vehicle_status"
    const val PARKED_INDICATOR = "parked_indicator"
    const val DRIVE_INDICATOR = "drive_indicator"
    const val SPEEDOMETER_ANALOG = "speedometer_analog"
    const val SPEEDOMETER_DIGITAL = "speedometer_digital"
    const val FUEL_BAR = "fuel_bar"

    val BUILTIN = listOf(
        SPEEDOMETER_ARC, GEAR_SUGGESTION, CLOCK, FUEL_RANGE, INFO_PANEL, GPS_STATUS, HEADING, BATTERY, RIDE_STATUS,
        VEHICLE_STATUS, PARKED_INDICATOR, DRIVE_INDICATOR,
        SPEEDOMETER_ANALOG, SPEEDOMETER_DIGITAL, FUEL_BAR
    )
}
