package com.mk.dashboard.widgets.builtin

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mk.dashboard.core.gear.ShiftChange
import com.mk.dashboard.ui.ride.SpeedArc
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.WidgetScope
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

// ------------------------------------------------------------------ speedometer

@Composable
internal fun SpeedometerWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    // Input is already filtered (core/SpeedFilter). A critically damped spring keeps retargeting smoothly, so a
    // 20 -> 15 change glides through 19, 18, 17... instead of snapping, even when the next fix arrives mid-motion.
    val shown by animateFloatAsState(
        if (ui.speedValid) ui.speedKmh else 0f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 60f),
        label = "speed"
    )
    val ah = s.size.height.value
    val aw = s.size.width.value
    val r = minOf(ah / 1.5f * 0.985f, aw / 2f * 0.98f)       // dial radius in dp
    val topPad = (ah - r * 1.5f) / 2f

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = topPad.dp).size((r * 2f).dp, (r * 1.5f).dp)) {
            SpeedArc(shown, ui.speedMaxKmh, Modifier.fillMaxSize())
            Column(
                Modifier.align(Alignment.Center).offset(y = (r * 0.30f).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (ui.speedValid) shown.roundToInt().toString() else "--",
                    style = clusterStyle(r * 0.78f).copy(
                        lineHeight = (r * 0.78f).sp,
                        shadow = Shadow(accent.glow.copy(alpha = 0.55f), blurRadius = 28f)
                    ),
                    textAlign = TextAlign.Center
                )
                Text("km/h", style = clusterStyle(r * 0.17f, FontWeight.SemiBold))
            }
        }
    }
}

// ------------------------------------------------------------------ gear

@Composable
internal fun GearWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    val g = ui.gear
    val (label, pillColor) = when (g.change) {
        ShiftChange.UP -> "SHIFT UP" to DashColors.Good
        ShiftChange.DOWN -> "SHIFT DOWN" to DashColors.Warning
        ShiftChange.NONE -> "SUGGESTED" to accent.glow
    }
    val base = minOf(s.size.height.value, s.size.width.value * 1.1f)
    Column(Modifier.fillMaxSize().padding(end = 4.dp), horizontalAlignment = Alignment.End) {
        Text(
            if (ui.speedValid) g.gear.toString() else "-",
            style = clusterStyle(base * 0.66f).copy(
                lineHeight = (base * 0.66f).sp,
                shadow = Shadow(accent.glow.copy(alpha = 0.45f), blurRadius = 24f)
            )
        )
        Text(
            label,
            style = clusterStyle(base * 0.11f, FontWeight.Bold, Color.Black),
            modifier = Modifier.background(pillColor, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

// ------------------------------------------------------------------ clock

@Composable
internal fun ClockWidget(s: WidgetScope) {
    val use24h = when (s.config.string("format", "app")) {
        "12h" -> false
        "24h" -> true
        else -> s.live.use24h
    }
    val time by produceState(LocalTime.now().truncatedTo(ChronoUnit.MINUTES)) {
        while (true) {
            value = LocalTime.now().truncatedTo(ChronoUnit.MINUTES)   // equal value = no recomposition
            delay(1000)
        }
    }
    val fmt = remember(use24h) { DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm", Locale.ENGLISH) }
    val sizeSp = minOf(s.size.height.value * 0.42f, s.size.width.value * 0.2f)
    Row(
        Modifier.fillMaxSize().padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(time.format(fmt), style = clusterStyle(sizeSp))
        if (!use24h) Text(
            if (time.hour < 12) "AM" else "PM",
            style = clusterStyle(sizeSp * 0.5f, FontWeight.SemiBold, DashColors.TextSecondary),
            modifier = Modifier.padding(top = sizeSp.dp * 0.3f)
        )
    }
}

// ------------------------------------------------------------------ fuel range readout

@Composable
internal fun FuelRangeWidget(s: WidgetScope) {
    val ui = s.live
    val color = if (ui.lowFuel) DashColors.Warning else Color.White
    val sizeSp = minOf(s.size.height.value * 0.36f, s.size.width.value * 0.14f)
    Row(
        Modifier.fillMaxSize().padding(start = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FuelPumpIcon(color, Modifier.size((sizeSp * 0.8f).dp).padding(bottom = 2.dp))
        Text(ui.fuelRangeKm?.toString() ?: "--", style = clusterStyle(sizeSp, color = color))
        Text("km", style = clusterStyle(sizeSp * 0.5f, FontWeight.SemiBold, color))
    }
}

@Composable
internal fun FuelPumpIcon(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRoundRect(color, Offset(0f, h * 0.05f), Size(w * 0.6f, h * 0.95f), CornerRadius(3f), style = Stroke(w * 0.1f))
        drawRect(color, Offset(w * 0.12f, h * 0.2f), Size(w * 0.36f, h * 0.22f))
        drawLine(color, Offset(w * 0.6f, h * 0.35f), Offset(w * 0.85f, h * 0.45f), strokeWidth = w * 0.09f)
        drawLine(color, Offset(w * 0.85f, h * 0.45f), Offset(w * 0.85f, h * 0.8f), strokeWidth = w * 0.09f)
    }
}

// ------------------------------------------------------------------ info panel (configurable metric)

private data class Metric(val label: String, val value: String, val unit: String, val color: Color)

@Composable
internal fun InfoPanelWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    val m = when (s.config.string("metric", "range")) {
        "avg_speed" -> Metric("Avg Speed", ui.avgSpeedKmh?.toString() ?: "--", "km/h", Color.White)
        "trip" -> Metric("Trip A", String.format(Locale.US, "%.1f", ui.tripKm), "km", Color.White)
        "odometer" -> Metric("Odometer", ui.odometerKm.toInt().toString(), "km", Color.White)
        "ride" -> Metric("Ride", String.format(Locale.US, "%.1f", ui.rideKm), "km", Color.White)
        "fuel_litres" -> Metric(
            "Fuel (est.)", ui.fuelLitres?.let { String.format(Locale.US, "%.1f", it) } ?: "--", "L",
            if (ui.lowFuel) DashColors.Warning else Color.White
        )
        else -> Metric("Est. Range", ui.fuelRangeKm?.toString() ?: "--", "km", if (ui.lowFuel) DashColors.Warning else Color.White)
    }
    // Designed for a 6 x 2 cell widget (about 228 x 68 dp); scale for other sizes.
    val k = minOf(s.size.height.value / 68f, s.size.width.value / 228f).coerceIn(0.5f, 2.2f)
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .background(Brush.verticalGradient(listOf(DashColors.PanelHighlight, DashColors.Panel)), RoundedCornerShape(3.dp))
    ) {
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp).background(accent.base.copy(alpha = 0.7f)))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(m.label, style = clusterStyle(15f * k, FontWeight.Medium, DashColors.TextSecondary))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(m.value, style = clusterStyle(28f * k, color = m.color))
                Text(
                    m.unit, style = clusterStyle(13f * k, FontWeight.SemiBold, DashColors.TextSecondary),
                    modifier = Modifier.padding(bottom = (4f * k).dp)
                )
            }
        }
    }
}
