package com.mk.dashboard.ui.fuel

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.DashFont

/** Minimal bar chart (no chart library): one bar per value, value above the bar, label underneath. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, valueText: (Double) -> String, color: Color, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val n = values.size
        if (n == 0) return@Canvas
        val maxV = (values.maxOrNull() ?: 0.0).coerceAtLeast(1e-9)
        val labelH = 18.dp.toPx()
        val topPad = 16.dp.toPx()
        val chartH = size.height - labelH - topPad
        val slot = size.width / n
        val barW = slot * 0.62f
        val small = TextStyle(fontFamily = DashFont, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, color = DashColors.TextSecondary)
        val valStyle = small.copy(color = Color.White)

        for (i in 0 until n) {
            val h = (values[i] / maxV * chartH).toFloat()
            val x = i * slot + (slot - barW) / 2f
            if (h > 0f) drawRoundRect(color, Offset(x, topPad + chartH - h), Size(barW, h), CornerRadius(4f, 4f))
            else drawRect(DashColors.Outline, Offset(x, topPad + chartH - 2f), Size(barW, 2f))

            if (values[i] > 0 && slot > 26.dp.toPx() * 0.9f) {
                val vt = measurer.measure(valueText(values[i]), valStyle)
                drawText(vt, topLeft = Offset(i * slot + (slot - vt.size.width) / 2f, topPad + chartH - h - vt.size.height - 1f))
            }
            val lt = measurer.measure(labels.getOrElse(i) { "" }, small)
            drawText(lt, topLeft = Offset(i * slot + (slot - lt.size.width) / 2f, size.height - labelH + 2f))
        }
    }
}
