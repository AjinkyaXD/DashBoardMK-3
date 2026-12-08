package com.mk.dashboard.ui.dashboard

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mk.dashboard.core.layout.DashboardProfile
import com.mk.dashboard.core.vehicle.Motion
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.builtin.clusterStyle

/** Create, select, rename, duplicate, delete dashboards and choose the one that loads at startup. Parked use only. */
@Composable
fun LayoutsScreen(onBack: () -> Unit, vm: LayoutsViewModel = viewModel(factory = LayoutsViewModel.Factory)) {
    val ctx = LocalContext.current
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val activeId by vm.activeId.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf<Long?>(null) }
    var renaming by remember { mutableStateOf<DashboardProfile?>(null) }
    var deleting by remember { mutableStateOf<DashboardProfile?>(null) }

    LaunchedEffect(status.motion) {
        if (status.motion == Motion.DRIVE) {
            Toast.makeText(ctx, "Dashboard management is locked while the bike is moving", Toast.LENGTH_LONG).show()
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DASHBOARDS", style = clusterStyle(24f), modifier = Modifier.weight(1f))
            BarButton("NEW (FACTORY LAYOUT)") { vm.create(blank = false) }
            BarButton("NEW (BLANK)") { vm.create(blank = true) }
            BarButton("BACK", primary = true) { onBack() }
        }
        Text(
            "Tap a dashboard for actions. USE switches to it now. The one marked DEFAULT loads when the app starts.",
            style = clusterStyle(13f, FontWeight.Medium, DashColors.TextSecondary)
        )

        profiles.forEach { p ->
            val accent = LocalAccent.current
            Column(
                Modifier.fillMaxWidth().background(DashColors.Panel, RoundedCornerShape(8.dp))
                    .clickable { expanded = if (expanded == p.id) null else p.id }.padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(p.name, style = clusterStyle(18f), modifier = Modifier.weight(1f))
                    if (p.id == activeId) Text("ACTIVE", style = clusterStyle(12f, FontWeight.Bold, accent.glow))
                    if (p.isDefault) Text("DEFAULT", style = clusterStyle(12f, FontWeight.Bold, DashColors.Warning))
                }
                if (expanded == p.id) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BarButton("USE", primary = true) { vm.select(p.id); onBack() }
                        BarButton("RENAME") { renaming = p }
                        BarButton("DUPLICATE") { vm.duplicate(p.id) }
                        BarButton("SET AS DEFAULT", enabled = !p.isDefault) { vm.setDefault(p.id) }
                        BarButton("DELETE", danger = true) { deleting = p }
                    }
                }
            }
        }
    }

    renaming?.let { p ->
        var text by remember(p.id) { mutableStateOf(p.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename dashboard") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.rename(p.id, text); renaming = null }) { Text("SAVE") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("CANCEL") } },
        )
    }
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${p.name}\"?") },
            text = { Text("Its widgets and layout are removed. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(p.id) { ok -> if (!ok) Toast.makeText(ctx, "You can't delete the only dashboard", Toast.LENGTH_LONG).show() }
                    deleting = null
                }) { Text("DELETE") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("CANCEL") } },
        )
    }
}
