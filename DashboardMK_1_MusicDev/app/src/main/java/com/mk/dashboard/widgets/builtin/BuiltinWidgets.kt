package com.mk.dashboard.widgets.builtin

import com.mk.dashboard.core.layout.WidgetTypes
import com.mk.dashboard.widgets.ConfigOption
import com.mk.dashboard.widgets.WidgetCategory
import com.mk.dashboard.widgets.WidgetDescriptor
import com.mk.dashboard.widgets.WidgetRegistry
import com.mk.dashboard.widgets.WidgetSize

/** Registers every built-in widget type. Called once from Application.onCreate (idempotent). */
object BuiltinWidgets {
    private var done = false

    fun registerAll() {
        if (done) return
        done = true
        val d = WidgetCategory.DASHBOARD
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.SPEEDOMETER_ARC, "Speedometer (arc)", d,
            defaultSize = WidgetSize(12, 9), minSize = WidgetSize(8, 6),
            content = { SpeedometerWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.GEAR_SUGGESTION, "Gear suggestion", d,
            defaultSize = WidgetSize(5, 5), minSize = WidgetSize(3, 3),
            content = { GearWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.CLOCK, "Clock", d,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(3, 1),
            options = listOf(
                ConfigOption.Choice("format", "Time format",
                    listOf("app" to "Follow app setting", "12h" to "12-hour", "24h" to "24-hour"), "app")
            ),
            content = { ClockWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.FUEL_RANGE, "Fuel range", d,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(3, 1),
            content = { FuelRangeWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.INFO_PANEL, "Info panel", d,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(3, 2),
            options = listOf(
                ConfigOption.Choice("metric", "Shows",
                    listOf(
                        "range" to "Estimated range", "avg_speed" to "Average speed", "trip" to "Trip A",
                        "odometer" to "Odometer", "ride" to "Current ride distance",
                        "fuel_litres" to "Estimated fuel (litres)"
                    ), "range")
            ),
            content = { InfoPanelWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.GPS_STATUS, "GPS status", d,
            defaultSize = WidgetSize(7, 1), minSize = WidgetSize(3, 1),
            content = { GpsStatusWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.HEADING, "Heading", d,
            defaultSize = WidgetSize(5, 1), minSize = WidgetSize(2, 1),
            content = { HeadingWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.BATTERY, "Phone battery", d,
            defaultSize = WidgetSize(7, 1), minSize = WidgetSize(3, 1),
            content = { BatteryWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.RIDE_STATUS, "Ride / low-fuel tags", d,
            defaultSize = WidgetSize(5, 1), minSize = WidgetSize(2, 1),
            content = { RideStatusWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.VEHICLE_STATUS, "Vehicle status", d,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(3, 1),
            content = { VehicleStatusWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.PARKED_INDICATOR, "Parked indicator", d,
            defaultSize = WidgetSize(5, 2), minSize = WidgetSize(2, 1),
            content = { ParkedIndicatorWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.DRIVE_INDICATOR, "Drive indicator", d,
            defaultSize = WidgetSize(5, 2), minSize = WidgetSize(2, 1),
            content = { DriveIndicatorWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.SPEEDOMETER_ANALOG, "Speedometer (analogue)", d,
            defaultSize = WidgetSize(10, 11), minSize = WidgetSize(6, 6),
            options = listOf(
                ConfigOption.Choice("color", "Gauge colour",
                    listOf("red" to "Red", "accent" to "Follow theme accent"), "red"),
                ConfigOption.Toggle("fuel_dial", "Show small fuel dial", true)
            ),
            content = { AnalogSpeedometerWidget(it) }
        ))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.SPEEDOMETER_DIGITAL, "Speedometer (digital)", d,
            defaultSize = WidgetSize(8, 4), minSize = WidgetSize(4, 2),
            options = listOf(
                ConfigOption.Choice("color", "Digit colour",
                    listOf("white" to "White", "accent" to "Follow theme accent", "red" to "Red"), "white"),
                ConfigOption.Toggle("unit", "Show km/h", true),
                ConfigOption.Toggle("bar", "Show speed bar", true)
            ),
            content = { DigitalSpeedometerWidget(it) }
        ))
        val music = WidgetCategory.MUSIC
        WidgetRegistry.register(WidgetDescriptor("music_compact", "Music player (compact)", music,
            defaultSize = WidgetSize(8, 2), minSize = WidgetSize(4, 1), content = { MusicWidget("music_compact") }))
        WidgetRegistry.register(WidgetDescriptor("music_expanded", "Music player (expanded)", music,
            defaultSize = WidgetSize(8, 4), minSize = WidgetSize(5, 3), content = { MusicWidget("music_expanded") }))
        WidgetRegistry.register(WidgetDescriptor("music_artwork", "Music player (album art)", music,
            defaultSize = WidgetSize(8, 4), minSize = WidgetSize(5, 3), content = { MusicWidget("music_artwork") }))
        WidgetRegistry.register(WidgetDescriptor("music_controls", "Music controls", music,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(4, 1), content = { MusicWidget("music_controls") }))
        WidgetRegistry.register(WidgetDescriptor("music_track_info", "Track information", music,
            defaultSize = WidgetSize(6, 2), minSize = WidgetSize(3, 1), content = { MusicWidget("music_track_info") }))
        WidgetRegistry.register(WidgetDescriptor("music_library", "Music library", music,
            defaultSize = WidgetSize(8, 6), minSize = WidgetSize(4, 3), content = { MusicWidget("music_library") }))
        WidgetRegistry.register(WidgetDescriptor(
            WidgetTypes.FUEL_BAR, "Fuel meter (bar)", d,
            defaultSize = WidgetSize(8, 2), minSize = WidgetSize(4, 1),
            options = listOf(
                ConfigOption.Choice("style", "Bar style",
                    listOf("segments" to "Segments", "smooth" to "Smooth"), "segments"),
                ConfigOption.Toggle("show_range", "Show estimated range", true)
            ),
            content = { FuelBarWidget(it) }
        ))
    }
}
