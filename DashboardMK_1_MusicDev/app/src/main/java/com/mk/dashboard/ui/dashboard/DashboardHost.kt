package com.mk.dashboard.ui.dashboard

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.mk.dashboard.core.layout.ActiveLayout
import com.mk.dashboard.core.layout.GridLayout
import com.mk.dashboard.ui.ride.RideUiState
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.widgets.WidgetConfig
import com.mk.dashboard.widgets.WidgetRegistry
import com.mk.dashboard.widgets.WidgetScope
import com.mk.dashboard.widgets.builtin.clusterStyle

/**
 * Draws one page of a layout. Contains no widget-specific code: each placed widget is looked up in the
 * [WidgetRegistry] and asked to draw itself into its grid cell.
 */
@Composable
fun DashboardHost(layout: ActiveLayout, ui: RideUiState, page: Int = 0, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val cellW = maxWidth / GridLayout.COLS
        val cellH = maxHeight / GridLayout.ROWS

        layout.widgets.filter { it.page == page }.forEach { w ->
            key(w.id) {
                val width = cellW * w.rect.colSpan
                val height = cellH * w.rect.rowSpan
                Box(Modifier.offset(cellW * w.rect.col, cellH * w.rect.row).size(width, height)) {
                    val descriptor = WidgetRegistry.get(w.typeId)
                    if (descriptor != null) {
                        descriptor.content(WidgetScope(DpSize(width, height), WidgetConfig(w.config), ui))
                    } else {
                        UnavailableWidget(w.typeId)
                    }
                }
            }
        }

        if (ui.isDemo) {
            Text(
                "DEMO DATA",
                style = clusterStyle(11f, FontWeight.Bold, DashColors.Warning),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .border(1.dp, DashColors.Warning, RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

/** Shown for widget types this build does not know (for example a layout saved by a newer version). */
@Composable
private fun UnavailableWidget(typeId: String) {
    Box(
        Modifier.fillMaxSize().padding(3.dp).border(1.dp, DashColors.Outline, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text("Unavailable: $typeId", style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary))
    }
}
