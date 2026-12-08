package com.mk.dashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mk.dashboard.ui.theme.DashColors

/** Deliberately non-interactive: shows what is NOT built yet instead of faking functionality. */
@Composable
fun PhasePlaceholder(title: String, phase: String, description: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = DashColors.TextPrimary)
        Text("Not built yet - $phase", style = MaterialTheme.typography.titleMedium, color = DashColors.Warning)
        Text(description, style = MaterialTheme.typography.bodyLarge, color = DashColors.TextSecondary, textAlign = TextAlign.Center)
    }
}
