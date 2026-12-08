package com.mk.dashboard.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import com.mk.dashboard.ui.ride.RideUiState

enum class WidgetCategory(val label: String) {
    DASHBOARD("Dashboard"), NAVIGATION("Navigation"), MUSIC("Music")
}

data class WidgetSize(val colSpan: Int, val rowSpan: Int)

/** Declarative description of one configurable option. The editor builds its UI from these; widgets never see them. */
sealed interface ConfigOption {
    val key: String
    val label: String

    data class Toggle(override val key: String, override val label: String, val default: Boolean) : ConfigOption

    /** [options] = (stored value, label shown to the user). */
    data class Choice(
        override val key: String, override val label: String,
        val options: List<Pair<String, String>>, val default: String,
    ) : ConfigOption
}

/** Read-only view of a widget instance's saved configuration. Missing keys fall back to the widget's default. */
class WidgetConfig(private val values: Map<String, String>) {
    fun string(key: String, default: String): String = values[key] ?: default
    fun bool(key: String, default: Boolean): Boolean = values[key]?.toBooleanStrictOrNull() ?: default
    fun toMap(): Map<String, String> = values
}

/** Everything a widget needs to draw: its own size and config, plus the shared live data. */
class WidgetScope(
    val size: DpSize,
    val config: WidgetConfig,
    val live: RideUiState,
)

/**
 * A widget type. Rendering ([content]) and configuration ([options]) are separate: the dashboard host and the
 * editor only talk to this descriptor, so adding a widget never touches the engine.
 */
class WidgetDescriptor(
    val typeId: String,
    val displayName: String,
    val category: WidgetCategory,
    val defaultSize: WidgetSize,
    val minSize: WidgetSize,
    val maxSize: WidgetSize = WidgetSize(24, 12),
    val options: List<ConfigOption> = emptyList(),
    val content: @Composable (WidgetScope) -> Unit,
)
