package com.mk.dashboard.widgets.builtin

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mk.dashboard.ui.theme.DashFont

internal fun clusterStyle(size: Float, weight: FontWeight = FontWeight.Bold, color: Color = Color.White) =
    TextStyle(fontFamily = DashFont, fontWeight = weight, fontSize = size.sp, color = color)

/** Red used by the analogue gauge, digital speedometer option and the fuel meter's critical state. */
internal val GaugeRed = androidx.compose.ui.graphics.Color(0xFFE5202A)
internal val GaugeRedGlow = androidx.compose.ui.graphics.Color(0xFFFF4D55)
