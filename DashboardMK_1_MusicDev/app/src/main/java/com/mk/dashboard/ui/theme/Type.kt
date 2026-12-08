package com.mk.dashboard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.mk.dashboard.R

/** Rajdhani (SIL Open Font License, bundled locally - see third_party/). */
val DashFont = FontFamily(
    Font(R.font.rajdhani_medium, FontWeight.Medium),
    Font(R.font.rajdhani_semibold, FontWeight.SemiBold),
    Font(R.font.rajdhani_bold, FontWeight.Bold),
)

private fun TextStyle.dash() = copy(fontFamily = DashFont, fontWeight = FontWeight.SemiBold)

fun dashTypography(): Typography {
    val t = Typography()
    return t.copy(
        displayLarge = t.displayLarge.dash(), displayMedium = t.displayMedium.dash(), displaySmall = t.displaySmall.dash(),
        headlineLarge = t.headlineLarge.dash(), headlineMedium = t.headlineMedium.dash(), headlineSmall = t.headlineSmall.dash(),
        titleLarge = t.titleLarge.dash(), titleMedium = t.titleMedium.dash(), titleSmall = t.titleSmall.dash(),
        bodyLarge = t.bodyLarge.dash(), bodyMedium = t.bodyMedium.dash(), bodySmall = t.bodySmall.dash(),
        labelLarge = t.labelLarge.dash(), labelMedium = t.labelMedium.dash(), labelSmall = t.labelSmall.dash(),
    )
}
