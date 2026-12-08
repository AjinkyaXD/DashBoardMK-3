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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.WidgetScope
import kotlin.math.ceil
import kotlin.math.roundToInt

// ------------------------------------------------------------------ digital speedometer

@Composable
internal fun DigitalSpeedometerWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    val shown by animateFloatAsState(
        if (ui.speedValid) ui.speedKmh else 0f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 120f),
        label = "digitalSpeed"
    )
    val color = when (s.config.string("color", "white")) {
        "accent" -> accent.glow
        "red" -> GaugeRedGlow
        else -> Color.White
    }
    val showBar = s.config.bool("bar", true)
    val showUnit = s.config.bool("unit", true)
    val h = s.size.height.value
    val w = s.size.width.value
    val fontSize = minOf(h * (if (showBar || showUnit) 0.58f else 0.82f), w * 0.36f).coerceAtLeast(12f)
    val frac = (shown / ui.speedMaxKmh).coerceIn(0f, 1f)

    Column(
        Modifier.fillMaxSize().padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (ui.speedValid) shown.roundToInt().toString() else "--",
            style = clusterStyle(fontSize, FontWeight.Bold, color).copy(
                lineHeight = fontSize.sp,
                shadow = Shadow(color.copy(alpha = 0.5f), blurRadius = 24f)
            )
        )
        if (showUnit) Text("km/h", style = clusterStyle(fontSize * 0.2f, FontWeight.SemiBold, DashColors.TextSecondary))
        if (showBar) {
            Box(
                Modifier.fillMaxWidth(0.8f).padding(top = 6.dp).height((h * 0.045f).coerceAtLeast(3f).dp)
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
            ) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(accent.base, RoundedCornerShape(50)))
            }
        }
    }
}

// ------------------------------------------------------------------ bar fuel meter

@Composable
internal fun FuelBarWidget(s: WidgetScope) {
    val ui = s.live
    val accent = LocalAccent.current
    val frac = ui.fuelFraction
    val smooth = s.config.string("style", "segments") == "smooth"
    val showRange = s.config.bool("show_range", true)
    val barColor = when {
        frac == null -> DashColors.TextSecondary
        frac <= 0.08f -> GaugeRed
        ui.lowFuel -> Color(0xFFFFB74D)
        else -> Color(0xFF55C98A)
    }
    val h = s.size.height.value
    val fs = (h * 0.3f).coerceIn(11f, 24f)
    val rangeText = ui.fuelRangeKm?.let { "~$it km" } ?: "-- km"

    if (h < 56f) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("E", style = clusterStyle(fs, FontWeight.Bold, DashColors.TextSecondary))
            Canvas(Modifier.weight(1f).height((h * 0.42f).dp)) { drawFuelBar(frac, smooth, barColor) }
            Text("F", style = clusterStyle(fs, FontWeight.Bold, DashColors.TextSecondary))
            if (showRange) Text(rangeText, style = clusterStyle(fs, FontWeight.Bold, if (ui.lowFuel) DashColors.Warning else Color.White))
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text("E", style = clusterStyle(fs, FontWeight.Bold, DashColors.TextSecondary))
                if (showRange) Text(
                    "$rangeText  ·  " + (ui.fuelLitres?.let { String.format(java.util.Locale.US, "%.1f L est.", it) } ?: "-- L"),
                    style = clusterStyle(fs, FontWeight.Bold, if (ui.lowFuel) DashColors.Warning else Color.White)
                )
                Text("F", style = clusterStyle(fs, FontWeight.Bold, DashColors.TextSecondary))
            }
            Canvas(Modifier.fillMaxWidth().padding(top = 4.dp).height((h * 0.34f).dp)) { drawFuelBar(frac, smooth, barColor) }
        }
    }
}

private fun DrawScope.drawFuelBar(frac: Float?, smooth: Boolean, color: Color) {
    val track = Color.White.copy(alpha = 0.14f)
    if (smooth) {
        val r = CornerRadius(size.height * 0.3f)
        drawRoundRect(track, size = size, cornerRadius = r)
        if (frac != null && frac > 0f) drawRoundRect(color, size = Size(size.width * frac.coerceIn(0f, 1f), size.height), cornerRadius = r)
    } else {
        val n = 10
        val gap = size.width * 0.014f
        val segW = (size.width - gap * (n - 1)) / n
        val lit = if (frac == null) 0 else ceil(frac * n - 1e-4f).toInt().coerceIn(0, n)
        for (i in 0 until n) {
            drawRoundRect(
                if (i < lit) color else track,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(size.height * 0.15f)
            )
        }
    }
}
