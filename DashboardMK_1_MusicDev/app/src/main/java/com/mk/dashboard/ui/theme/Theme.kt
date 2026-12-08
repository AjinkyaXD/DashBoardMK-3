package com.mk.dashboard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.mk.dashboard.data.settings.AccentKey

@Composable
fun DashboardTheme(accent: AccentKey = AccentKey.CYAN, content: @Composable () -> Unit) {
    val a = accent.toAccent()
    val scheme = darkColorScheme(
        primary = a.glow,
        onPrimary = DashColors.Background,
        secondary = a.base,
        background = DashColors.Background,
        onBackground = DashColors.TextPrimary,
        surface = DashColors.Panel,
        onSurface = DashColors.TextPrimary,
        surfaceVariant = DashColors.PanelHighlight,
        onSurfaceVariant = DashColors.TextSecondary,
        outline = DashColors.Outline,
        error = DashColors.Danger,
    )
    CompositionLocalProvider(LocalAccent provides a) {
        MaterialTheme(colorScheme = scheme, typography = dashTypography(), content = content)
    }
}
