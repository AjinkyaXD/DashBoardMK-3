package com.mk.dashboard.widgets.builtin

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.mk.dashboard.ui.theme.DashFont
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.WidgetScope
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** 0 km/h sits just left of straight down (as on a car cluster); the scale sweeps 270 degrees clockwise. */
private const val A_START = 90f
private const val A_SWEEP = 240f
private const val REDLINE_FRACTION = 0.85f

private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val rad = deg * PI.toFloat() / 180f
    return Offset(c.x + r * cos(rad), c.y + r * sin(rad))
}

private fun fuelDialCenter(c: Offset, r: Float) = Offset(c.x + r * 0.135f, c.y + r * 0.235f)

/**
 * Fully analogue speedometer: silver bezel, dark face, red scale with a red-lined top end, black perforated centre
 * disc, red needle, optional small fuel dial. The static face and the moving needles are separate canvases so
 * only the needle layer redraws while the speed changes.
 */
@Composable
internal fun AnalogSpeedometerWidget(s: WidgetScope) {
    val ui = s.live
    val red = if (s.config.string("color", "red") == "accent") LocalAccent.current.base else GaugeRed
    val showFuel = s.config.bool("fuel_dial", true)
    val shown by animateFloatAsState(
        if (ui.speedValid) ui.speedKmh else 0f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 80f),
        label = "analogSpeed"
    )
    val d = minOf(s.size.width.value, s.size.height.value)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(d.dp)) {
            // This analogue dial is intentionally a fixed 0–200 km/h instrument scale.
            AnalogFace(200, red, showFuel, Modifier.fillMaxSize())
            AnalogNeedles(shown, 200, red, if (showFuel) ui.fuelFraction else null, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun AnalogFace(maxKmh: Int, red: Color, showFuel: Boolean, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        // Bezel and face
        drawCircle(
            Brush.sweepGradient(
                listOf(Color(0xFF8E959B), Color(0xFFF1F3F4), Color(0xFF6C7278), Color(0xFFD8DCDF), Color(0xFF8E959B)),
                center = c
            ), radius = r, center = c
        )
        drawCircle(Color(0xFF0B0B0D), radius = r * 0.955f, center = c)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF1B1C20), Color(0xFF0C0D10)), center = c, radius = r * 0.93f),
            radius = r * 0.93f, center = c
        )

        // Red scale band: thin full arc, heavier red-line zone at the top end
        val bandR = r * 0.885f
        val bandTL = Offset(c.x - bandR, c.y - bandR)
        val bandSize = Size(bandR * 2f, bandR * 2f)
        drawArc(red.copy(alpha = 0.9f), A_START, A_SWEEP, false, bandTL, bandSize, style = Stroke(r * 0.012f))
        drawArc(
            red, A_START + A_SWEEP * REDLINE_FRACTION, A_SWEEP * (1f - REDLINE_FRACTION), false,
            bandTL, bandSize, style = Stroke(r * 0.034f)
        )

        // Ticks: major every 20, mid every 10, minor every 5 (every 10 on big scales)
        val tickOuter = r * 0.86f
        val redFrom = maxKmh * REDLINE_FRACTION
        val minorStep = if (maxKmh <= 140) 5 else 10
        var v = 0
        while (v <= maxKmh) {
            val a = A_START + A_SWEEP * v / maxKmh.toFloat()
            val major = v % 20 == 0
            val mid = !major && v % 10 == 0
            val len = when { major -> r * 0.095f; mid -> r * 0.06f; else -> r * 0.035f }
            val col = if (v >= redFrom) red else Color.White.copy(alpha = if (major) 1f else if (mid) 0.85f else 0.55f)
            drawLine(col, polar(c, tickOuter, a), polar(c, tickOuter - len, a), strokeWidth = if (major) r * 0.016f else r * 0.009f)
            v += minorStep
        }

        // Numerals every 20
        val numStyle = TextStyle(fontFamily = DashFont, fontWeight = FontWeight.Bold, fontSize = (r * 0.115f).toSp())
        var lv = 0
        while (lv <= maxKmh) {
            val a = A_START + A_SWEEP * lv / maxKmh.toFloat()
            val layout = measurer.measure(lv.toString(), numStyle.copy(color = if (lv >= redFrom) red else Color.White))
            val p = polar(c, r * 0.66f, a)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            lv += 20
        }

        // Black perforated centre disc with a red ring
        val discR = r * 0.42f
        drawCircle(Color.Black, discR, c)
        clipPath(Path().apply { addOval(Rect(c.x - discR * 0.97f, c.y - discR * 0.97f, c.x + discR * 0.97f, c.y + discR * 0.97f)) }) {
            val step = r * 0.05f
            var row = 0
            var y = c.y - discR
            while (y <= c.y + discR) {
                var x = c.x - discR + if (row % 2 == 0) 0f else step / 2f
                while (x <= c.x + discR) { drawCircle(Color(0xFF1E1F23), r * 0.013f, Offset(x, y)); x += step }
                y += step * 0.866f; row++
            }
        }
        drawCircle(red, discR, c, style = Stroke(r * 0.018f))

        val unit = measurer.measure("km/h", TextStyle(fontFamily = DashFont, fontWeight = FontWeight.SemiBold, fontSize = (r * 0.07f).toSp(), color = Color(0xFF8A9096)))
        drawText(unit, topLeft = Offset(c.x - unit.size.width / 2f, c.y - discR * 0.62f - unit.size.height / 2f))

        if (showFuel) drawFuelDialFace(c, r, red, measurer)
    }
}

private fun DrawScope.drawFuelDialFace(c: Offset, r: Float, red: Color, measurer: androidx.compose.ui.text.TextMeasurer) {
    val sc = fuelDialCenter(c, r)
    val fr = r * 0.14f
    drawCircle(Color(0xFF111215), fr, sc)
    drawCircle(Color(0xFFB8BEC4), fr, sc, style = Stroke(r * 0.008f))
    val fuelStart = 150f
    val fuelSweep = 240f
    val arcTopLeft = Offset(sc.x - fr * 0.92f, sc.y - fr * 0.92f)
    val arcSize = Size(fr * 1.84f, fr * 1.84f)
    drawArc(Color.White.copy(alpha = 0.18f), fuelStart, fuelSweep, false, arcTopLeft, arcSize, style = Stroke(r * 0.018f))
    drawArc(red, fuelStart, fuelSweep, false, arcTopLeft, arcSize, style = Stroke(r * 0.009f))
    for (i in 0..4) {
        val a = fuelStart + fuelSweep * i / 4f
        drawLine(Color.White.copy(alpha = 0.95f), polar(sc, fr * 0.98f, a), polar(sc, fr * 0.72f, a), strokeWidth = r * 0.009f)
    }
    val st = TextStyle(fontFamily = DashFont, fontWeight = FontWeight.Bold, fontSize = (r * 0.065f).toSp(), color = Color.White)
    val e = measurer.measure("E", st)
    val f = measurer.measure("F", st)
    val pe = polar(sc, fr * 1.22f, fuelStart)
    val pf = polar(sc, fr * 1.22f, fuelStart + fuelSweep)
    drawText(e, topLeft = Offset(pe.x - e.size.width / 2f, pe.y - e.size.height / 2f))
    drawText(f, topLeft = Offset(pf.x - f.size.width / 2f, pf.y - f.size.height / 2f))
    // tiny pump glyph under the needle pivot
    drawRect(Color.White.copy(alpha = 0.8f), Offset(sc.x - fr * 0.12f, sc.y + fr * 0.28f), Size(fr * 0.24f, fr * 0.34f))
}

@Composable
private fun AnalogNeedles(speed: Float, maxKmh: Int, red: Color, fuelFraction: Float?, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        if (fuelFraction != null) {
            val sc = fuelDialCenter(c, r)
            val a = 150f + 240f * fuelFraction.coerceIn(0f, 1f)
            drawLine(red, sc, polar(sc, r * 0.14f * 0.8f, a), strokeWidth = r * 0.012f, cap = StrokeCap.Round)
            drawCircle(Color.Black, r * 0.02f, sc)
        }

        val a = A_START + A_SWEEP * (speed / maxKmh).coerceIn(0f, 1.03f)
        rotate(degrees = a, pivot = c) {
            val needle = Path().apply {
                moveTo(c.x - r * 0.14f, c.y - r * 0.012f)
                lineTo(c.x + r * 0.84f, c.y - r * 0.004f)
                lineTo(c.x + r * 0.84f, c.y + r * 0.004f)
                lineTo(c.x - r * 0.14f, c.y + r * 0.012f)
                close()
            }
            drawPath(needle, Color.Black.copy(alpha = 0.5f))
            drawPath(needle, red)
        }
        drawCircle(Color.Black, r * 0.075f, c)
        drawCircle(red, r * 0.075f, c, style = Stroke(r * 0.014f))
        drawCircle(Color(0xFF2C2D32), r * 0.03f, c)
    }
}
