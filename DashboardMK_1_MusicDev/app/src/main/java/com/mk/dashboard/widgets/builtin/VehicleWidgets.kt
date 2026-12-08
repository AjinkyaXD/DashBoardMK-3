package com.mk.dashboard.widgets.builtin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mk.dashboard.core.vehicle.Motion
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.WidgetScope

private fun WidgetScope.labelSize(): Float = minOf(size.height.value * 0.42f, size.width.value * 0.17f).coerceAtLeast(10f)

@Composable
internal fun VehicleStatusWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    val (label, color) = when (ui.vehicleMotion) {
        Motion.DRIVE -> "DRIVE" to accent.glow
        Motion.PARKED -> "PARKED" to DashColors.Warning
        Motion.STOPPED -> if (ui.gpsAvailable) ("STOPPED" to Color.White) else ("NO GPS" to DashColors.Danger)
    }
    val fs = s.labelSize()
    Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            style = clusterStyle(fs, FontWeight.Bold, Color.Black),
            modifier = Modifier.background(color, RoundedCornerShape(6.dp)).padding(horizontal = (fs * 0.7f).dp, vertical = (fs * 0.2f).dp)
        )
    }
}

@Composable
internal fun ParkedIndicatorWidget(s: WidgetScope) =
    Lamp(s, s.live.vehicleMotion == Motion.PARKED, "PARKED", DashColors.Warning)

@Composable
internal fun DriveIndicatorWidget(s: WidgetScope) =
    Lamp(s, s.live.vehicleMotion == Motion.DRIVE, "DRIVE", LocalAccent.current.glow)

/** A dim lamp that lights up when its state is active. */
@Composable
private fun Lamp(s: WidgetScope, active: Boolean, label: String, color: Color) {
    val fs = s.labelSize()
    val c = if (active) color else Color.White.copy(alpha = 0.22f)
    Row(
        Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((fs * 0.4f).dp, Alignment.CenterHorizontally)
    ) {
        Canvas(Modifier.size((fs * 0.8f).dp)) { drawCircle(c) }
        Text(label, style = clusterStyle(fs, FontWeight.Bold, c))
    }
}
