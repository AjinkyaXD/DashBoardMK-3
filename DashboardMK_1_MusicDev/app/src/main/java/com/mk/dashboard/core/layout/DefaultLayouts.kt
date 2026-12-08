package com.mk.dashboard.core.layout

/** The factory layout: the cluster from the reference image, expressed as widgets on the 24 x 12 grid. */
object DefaultLayouts {
    fun cluster(profileId: Long): List<WidgetInstance> {
        var next = -1L   // temporary ids; the database assigns real ones
        fun w(type: String, rect: GridRect, config: Map<String, String> = emptyMap()) =
            WidgetInstance(next--, profileId, 0, type, rect, config)
        return listOf(
            w(WidgetTypes.RIDE_STATUS, GridRect(0, 0, 5, 1)),
            w(WidgetTypes.GPS_STATUS, GridRect(5, 0, 7, 1)),
            w(WidgetTypes.HEADING, GridRect(12, 0, 5, 1)),
            w(WidgetTypes.BATTERY, GridRect(17, 0, 7, 1)),
            w(WidgetTypes.CLOCK, GridRect(0, 1, 6, 2)),
            w(WidgetTypes.SPEEDOMETER_ARC, GridRect(6, 1, 12, 9)),
            w(WidgetTypes.GEAR_SUGGESTION, GridRect(19, 1, 5, 5)),
            w(WidgetTypes.FUEL_RANGE, GridRect(0, 8, 6, 2)),
            w(WidgetTypes.INFO_PANEL, GridRect(0, 10, 6, 2), mapOf("metric" to "range")),
            w(WidgetTypes.INFO_PANEL, GridRect(6, 10, 6, 2), mapOf("metric" to "avg_speed")),
            w(WidgetTypes.INFO_PANEL, GridRect(12, 10, 6, 2), mapOf("metric" to "trip")),
            w(WidgetTypes.INFO_PANEL, GridRect(18, 10, 6, 2), mapOf("metric" to "odometer")),
        )
    }
}
