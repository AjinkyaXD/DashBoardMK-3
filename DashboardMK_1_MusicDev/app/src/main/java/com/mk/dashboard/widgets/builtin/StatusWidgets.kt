package com.mk.dashboard.widgets.builtin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mk.dashboard.core.format.headingLabel
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.widgets.WidgetScope
import kotlin.math.roundToInt

private fun WidgetScope.statusFont(): Float = (size.height.value * 0.4f).coerceIn(10f, 24f)

@Composable
internal fun RideStatusWidget(s: WidgetScope) {
    val ui = s.live
    val fs = s.statusFont()
    Row(
        Modifier.fillMaxSize().padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (ui.rideActive) Text("● RIDE", style = clusterStyle(fs, FontWeight.Bold, DashColors.Good))
        if (ui.lowFuel) Text("LOW FUEL", style = clusterStyle(fs, FontWeight.Bold, DashColors.Warning))
    }
}

@Composable
internal fun GpsStatusWidget(s: WidgetScope) {
    val ui = s.live
    val fs = s.statusFont()
    Row(
        Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        GpsBars(ui.gpsBars, Modifier.size((fs * 1.2f).dp, (fs).dp))
        Text(ui.gpsLabel, style = clusterStyle(fs, FontWeight.SemiBold, DashColors.TextSecondary))
    }
}

@Composable
internal fun HeadingWidget(s: WidgetScope) {
    val deg = s.live.headingDeg
    val fs = s.statusFont()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (deg != null) {
            Text(
                "${headingLabel(deg)} ${deg.roundToInt()}°",
                style = clusterStyle(fs, FontWeight.SemiBold, DashColors.TextSecondary)
            )
        }
    }
}

@Composable
internal fun BatteryWidget(s: WidgetScope) {
    val ui = s.live
    val fs = s.statusFont()
    val pct = ui.batteryPercent
    Row(
        Modifier.fillMaxSize().padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
    ) {
        if (pct != null) {
            val c = when { ui.charging -> DashColors.Good; pct <= 15 -> DashColors.Danger; else -> Color.White }
            BatteryIcon(pct, c, Modifier.size((fs * 1.7f).dp, (fs * 0.85f).dp))
            Text("$pct%", style = clusterStyle(fs, FontWeight.SemiBold, c))
        }
    }
}

@Composable
private fun GpsBars(bars: Int, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width / 7f
        for (i in 0 until 4) {
            val h = size.height * (0.3f + 0.7f * (i + 1) / 4f)
            drawRect(
                color = if (i < bars) Color.White else Color.White.copy(alpha = 0.2f),
                topLeft = Offset(i * 2f * w, size.height - h), size = Size(w * 1.4f, h)
            )
        }
    }
}

@Composable
private fun BatteryIcon(percent: Int, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val nub = size.width * 0.08f
        val bodyW = size.width - nub
        drawRoundRect(color.copy(alpha = 0.9f), Offset.Zero, Size(bodyW, size.height), CornerRadius(2f), style = Stroke(2f))
        drawRect(color, Offset(3f, 3f), Size((bodyW - 6f) * percent.coerceIn(0, 100) / 100f, size.height - 6f))
        drawRect(color, Offset(bodyW, size.height * 0.3f), Size(nub, size.height * 0.4f))
    }
}
