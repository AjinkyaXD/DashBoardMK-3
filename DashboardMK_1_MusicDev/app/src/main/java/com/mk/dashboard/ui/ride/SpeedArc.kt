package com.mk.dashboard.ui.ride

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 0 km/h sits at lower-left, max at lower-right, sweeping 238 degrees over the top (Compose angles: 0 = 3 o'clock, clockwise). */
internal const val ARC_START = 151f
internal const val ARC_SWEEP = 238f

private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val rad = deg * PI.toFloat() / 180f
    return Offset(c.x + r * cos(rad), c.y + r * sin(rad))
}

/**
 * Speedometer dial. Draw into a canvas whose width = 2R and height >= 1.49R; the dial centre is (R, R).
 * [speedKmh] should already be smoothed/animated by the caller.
 */
@Composable
fun SpeedArc(speedKmh: Float, maxKmh: Int, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleLarge.copy(color = DashColors.TextPrimary, fontWeight = FontWeight.Bold)
    val labelStep = if (maxKmh <= 160) 20 else 40

    Canvas(modifier) {
        val r = size.width / 2f
        val c = Offset(r, r)
        val outer = r * 0.97f
        val stroke = r * 0.085f
        val ringR = outer - stroke / 2f
        val frac = (speedKmh / maxKmh).coerceIn(0f, 1f)
        val arcTopLeft = Offset(c.x - ringR, c.y - ringR)
        val arcSize = Size(ringR * 2f, ringR * 2f)

        // Track
        drawArc(
            color = Color(0xFF232C35), startAngle = ARC_START, sweepAngle = ARC_SWEEP, useCenter = false,
            topLeft = arcTopLeft, size = arcSize, style = Stroke(stroke)
        )
        // Lit portion: soft glow underlay + gradient bar
        if (frac > 0f) {
            val sweep = ARC_SWEEP * frac
            drawArc(
                color = accent.base.copy(alpha = 0.22f), startAngle = ARC_START, sweepAngle = sweep, useCenter = false,
                topLeft = arcTopLeft, size = arcSize, style = Stroke(stroke * 1.7f)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(0f to accent.base, 0.419f to accent.glow, 0.75f to accent.base, 1f to accent.base),
                    center = c
                ),
                startAngle = ARC_START, sweepAngle = sweep, useCenter = false,
                topLeft = arcTopLeft, size = arcSize, style = Stroke(stroke)
            )
        }
        // Thin outer rim: dim full length, bright up to current speed
        val rimR = outer
        val rimTL = Offset(c.x - rimR, c.y - rimR)
        val rimSize = Size(rimR * 2f, rimR * 2f)
        val rimW = r * 0.013f
        drawArc(
            color = Color.White.copy(alpha = 0.30f), startAngle = ARC_START, sweepAngle = ARC_SWEEP, useCenter = false,
            topLeft = rimTL, size = rimSize, style = Stroke(rimW)
        )
        if (frac > 0f) {
            drawArc(
                color = Color.White, startAngle = ARC_START, sweepAngle = ARC_SWEEP * frac, useCenter = false,
                topLeft = rimTL, size = rimSize, style = Stroke(rimW)
            )
        }

        // Ticks (minor every 10, major at label steps) on the inner edge of the track
        val innerEdge = ringR - stroke / 2f
        var v = 0
        while (v <= maxKmh) {
            val major = v % labelStep == 0
            val a = ARC_START + ARC_SWEEP * (v.toFloat() / maxKmh)
            val len = if (major) stroke * 1.0f else stroke * 0.5f
            drawLine(
                color = Color.White.copy(alpha = if (major) 0.95f else 0.5f),
                start = polar(c, innerEdge - r * 0.015f, a),
                end = polar(c, innerEdge - r * 0.015f - len, a),
                strokeWidth = if (major) r * 0.014f else r * 0.008f
            )
            v += 10
        }

        // Labels
        val labelRadius = innerEdge - stroke * 1.0f - r * 0.095f
        val style = labelStyle.copy(fontSize = (r * 0.085f).toSp())
        var lv = 0
        while (lv <= maxKmh) {
            val a = ARC_START + ARC_SWEEP * (lv.toFloat() / maxKmh)
            val layout = measurer.measure(lv.toString(), style)
            val p = polar(c, labelRadius, a)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            lv += labelStep
        }
    }
}
