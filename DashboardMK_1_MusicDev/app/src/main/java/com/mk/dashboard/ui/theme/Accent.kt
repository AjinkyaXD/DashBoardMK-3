package com.mk.dashboard.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.mk.dashboard.data.settings.AccentKey

/** [base] is the main lit colour; [glow] a brighter tone for highlights/glow. */
data class Accent(val label: String, val base: Color, val glow: Color)

fun AccentKey.toAccent(): Accent = when (this) {
    AccentKey.CYAN -> Accent("Cyan", Color(0xFF1E90FF), Color(0xFF4FD8FF))
    AccentKey.GREEN -> Accent("Green", Color(0xFF1FBF6A), Color(0xFF7DFFB0))
    AccentKey.AMBER -> Accent("Amber", Color(0xFFFF9800), Color(0xFFFFD54F))
}

val LocalAccent = compositionLocalOf { AccentKey.CYAN.toAccent() }
