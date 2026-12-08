package com.mk.dashboard.widgets

/** Lookup of all known widget types. Unknown ids return null and are shown as "unavailable", never a crash. */
object WidgetRegistry {
    private val byId = LinkedHashMap<String, WidgetDescriptor>()

    fun register(descriptor: WidgetDescriptor) { byId[descriptor.typeId] = descriptor }
    fun get(typeId: String): WidgetDescriptor? = byId[typeId]
    fun all(): List<WidgetDescriptor> = byId.values.toList()
}
