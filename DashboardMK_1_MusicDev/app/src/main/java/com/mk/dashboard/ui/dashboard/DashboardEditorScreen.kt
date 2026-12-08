package com.mk.dashboard.ui.dashboard

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mk.dashboard.core.gear.GearRecommendation
import com.mk.dashboard.core.layout.EditorOps
import com.mk.dashboard.core.layout.GridLayout
import com.mk.dashboard.core.layout.GridRect
import com.mk.dashboard.core.layout.WidgetInstance
import com.mk.dashboard.core.vehicle.Motion
import com.mk.dashboard.ui.ride.RideSystemEffects
import com.mk.dashboard.ui.ride.RideUiState
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.ConfigOption
import com.mk.dashboard.widgets.WidgetCategory
import com.mk.dashboard.widgets.WidgetConfig
import com.mk.dashboard.widgets.WidgetDescriptor
import com.mk.dashboard.widgets.WidgetRegistry
import com.mk.dashboard.widgets.WidgetScope
import com.mk.dashboard.widgets.WidgetSize
import com.mk.dashboard.widgets.builtin.clusterStyle
import kotlin.math.roundToInt

private enum class DragMode { NONE, MOVE, RESIZE }

/** Sample values so every widget shows something meaningful while laying it out. Not real data. */
private val EditorSample = RideUiState(
    speedKmh = 50f, speedValid = true, speedMaxKmh = 120, gear = GearRecommendation(3),
    fuelRangeKm = 460, avgSpeedKmh = 64, tripKm = 32.1, odometerKm = 1010.0, rideActive = true, rideKm = 12.3,
    gpsBars = 4, gpsLabel = "GPS ±6m", headingDeg = 45f, batteryPercent = 80,
    vehicleMotion = Motion.DRIVE, gpsAvailable = true,
)

@Composable
fun DashboardEditorScreen(
    onClose: () -> Unit,
    onOpenLayouts: () -> Unit,
    vm: EditorViewModel = viewModel(factory = EditorViewModel.Factory),
) {
    val ctx = LocalContext.current
    val layout by vm.layout.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val locked = status.motion == Motion.DRIVE
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var showConfig by remember { mutableStateOf(false) }

    RideSystemEffects(keepAwake = true)
    DisposableEffect(Unit) { vm.setScreenActive(true); onDispose { vm.setScreenActive(false) } }
    LaunchedEffect(locked) {
        if (locked) {
            Toast.makeText(ctx, "Editing is locked while the bike is moving", Toast.LENGTH_LONG).show()
            onClose()
        }
    }
    LaunchedEffect(layout.profile.id) { selectedId = null }

    val real = layout.profile.id > 0
    val page = layout.widgets.filter { it.page == 0 }
    val selected = page.firstOrNull { it.id == selectedId }
    val selectedDescriptor = selected?.let { WidgetRegistry.get(it.typeId) }

    Column(
        Modifier.fillMaxSize().background(DashColors.Background).windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        // ---- top bar ----
        Row(
            Modifier.fillMaxWidth().background(DashColors.Panel).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text("EDITING", style = clusterStyle(11f, FontWeight.Medium, DashColors.TextSecondary))
                Text(layout.profile.name, style = clusterStyle(18f), maxLines = 1)
            }
            if (selected != null) {
                Text(selectedDescriptor?.displayName ?: selected.typeId, style = clusterStyle(14f, FontWeight.SemiBold, LocalAccent.current.glow))
                BarButton("CONFIGURE", enabled = selectedDescriptor?.options?.isNotEmpty() == true) { showConfig = true }
                BarButton("DELETE", danger = true) { vm.delete(selected.id); selectedId = null }
            }
            BarButton("ADD WIDGET", enabled = real) { showAdd = true }
            BarButton("DASHBOARDS") { onOpenLayouts() }
            BarButton("DONE", primary = true) { onClose() }
        }

        // ---- canvas ----
        if (!real) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading dashboards...", style = clusterStyle(16f, FontWeight.Medium, DashColors.TextSecondary))
            }
        } else {
            EditorCanvas(
                widgets = page, selectedId = selectedId,
                onSelect = { selectedId = it }, onCommit = vm::update,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }

    if (showAdd) {
        AddWidgetDialog(
            onDismiss = { showAdd = false },
            onPick = { d ->
                val others = page.map { it.rect }
                val spot = GridLayout.findFreeSpot(d.defaultSize.colSpan, d.defaultSize.rowSpan, others)
                    ?: GridLayout.findFreeSpot(d.minSize.colSpan, d.minSize.rowSpan, others)
                if (spot == null) {
                    Toast.makeText(ctx, "No free space on this dashboard. Remove or shrink a widget first.", Toast.LENGTH_LONG).show()
                } else {
                    vm.add(layout.profile.id, d.typeId, spot, defaultConfig(d))
                    showAdd = false
                }
            }
        )
    }
    if (showConfig && selected != null && selectedDescriptor != null) {
        ConfigDialog(selected, selectedDescriptor, onChange = vm::update, onDismiss = { showConfig = false })
    }
}

private fun defaultConfig(d: WidgetDescriptor): Map<String, String> = d.options.associate {
    when (it) {
        is ConfigOption.Toggle -> it.key to it.default.toString()
        is ConfigOption.Choice -> it.key to it.default
    }
}

// ------------------------------------------------------------------ canvas

@Composable
private fun EditorCanvas(
    widgets: List<WidgetInstance>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onCommit: (WidgetInstance) -> Unit,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.pointerInput(Unit) { detectTapGestures { onSelect(null) } }) {
        val cellW = maxWidth / GridLayout.COLS
        val cellH = maxHeight / GridLayout.ROWS
        val cellWpx = with(density) { cellW.toPx() }
        val cellHpx = with(density) { cellH.toPx() }

        Canvas(Modifier.fillMaxSize()) {
            for (c in 0..GridLayout.COLS) drawLine(Color.White.copy(alpha = 0.06f), Offset(c * cellWpx, 0f), Offset(c * cellWpx, size.height))
            for (r in 0..GridLayout.ROWS) drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, r * cellHpx), Offset(size.width, r * cellHpx))
        }

        widgets.forEach { w ->
            key(w.id) {
                EditableWidget(
                    w = w,
                    others = widgets.filter { it.id != w.id }.map { it.rect },
                    selected = w.id == selectedId,
                    cellW = cellW, cellH = cellH, cellWpx = cellWpx, cellHpx = cellHpx,
                    onSelect = { onSelect(w.id) }, onCommit = onCommit,
                )
            }
        }
    }
}

@Composable
private fun EditableWidget(
    w: WidgetInstance,
    others: List<GridRect>,
    selected: Boolean,
    cellW: Dp, cellH: Dp, cellWpx: Float, cellHpx: Float,
    onSelect: () -> Unit,
    onCommit: (WidgetInstance) -> Unit,
) {
    val accent = LocalAccent.current
    val descriptor = WidgetRegistry.get(w.typeId)
    val minS = descriptor?.minSize ?: WidgetSize(1, 1)
    val maxS = descriptor?.maxSize ?: WidgetSize(GridLayout.COLS, GridLayout.ROWS)

    val currentW by rememberUpdatedState(w)
    val currentOthers by rememberUpdatedState(others)
    val currentSelect by rememberUpdatedState(onSelect)
    val currentCommit by rememberUpdatedState(onCommit)

    var mode by remember { mutableStateOf(DragMode.NONE) }
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var pending by remember { mutableStateOf<GridRect?>(null) }
    LaunchedEffect(w.rect) { pending = null }     // database caught up with the committed change

    fun previewNow(): GridRect {
        val r = currentW.rect
        val c = (dx / cellWpx).roundToInt()
        val rw = (dy / cellHpx).roundToInt()
        return when (mode) {
            DragMode.MOVE -> EditorOps.moved(r, c, rw)
            DragMode.RESIZE -> EditorOps.resized(r, c, rw, minS.colSpan, minS.rowSpan, maxS.colSpan, maxS.rowSpan)
            DragMode.NONE -> r
        }
    }

    fun finishDrag() {
        val p = previewNow()
        if (mode != DragMode.NONE && p != currentW.rect && GridLayout.canPlace(p, currentOthers)) {
            pending = p
            currentCommit(currentW.copy(rect = p))
        }
        mode = DragMode.NONE; dx = 0f; dy = 0f
    }

    val dragging = mode != DragMode.NONE
    val preview = previewNow()
    val valid = GridLayout.canPlace(preview, others)
    val shown = if (dragging) preview else (pending ?: w.rect)
    val width = cellW * shown.colSpan
    val height = cellH * shown.rowSpan

    Box(
        Modifier
            .offset(cellW * shown.col, cellH * shown.row)
            .size(width, height)
            .padding(1.dp)
            .border(if (selected) 2.dp else 1.dp, if (dragging && !valid) DashColors.Danger else if (selected) accent.glow else DashColors.Outline, RoundedCornerShape(4.dp))
            .background(if (dragging && !valid) DashColors.Danger.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { currentSelect() }
            .pointerInput(w.id) {
                detectDragGestures(
                    onDragStart = { currentSelect(); mode = DragMode.MOVE; dx = 0f; dy = 0f },
                    onDragEnd = { finishDrag() },
                    onDragCancel = { mode = DragMode.NONE; dx = 0f; dy = 0f },
                    onDrag = { change, amount -> change.consume(); dx += amount.x; dy += amount.y }
                )
            }
    ) {
        Box(Modifier.fillMaxSize().alpha(0.85f)) {
            if (descriptor != null) {
                descriptor.content(WidgetScope(DpSize(width, height), WidgetConfig(w.config), EditorSample))
            } else {
                Text("Unavailable: ${w.typeId}", style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary), modifier = Modifier.align(Alignment.Center))
            }
        }
        Text(
            descriptor?.displayName ?: w.typeId,
            style = clusterStyle(10f, FontWeight.SemiBold, Color.White),
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 4.dp, vertical = 1.dp)
        )
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
                    .background(accent.glow.copy(alpha = 0.9f), RoundedCornerShape(topStart = 8.dp))
                    .pointerInput(w.id) {
                        detectDragGestures(
                            onDragStart = { mode = DragMode.RESIZE; dx = 0f; dy = 0f },
                            onDragEnd = { finishDrag() },
                            onDragCancel = { mode = DragMode.NONE; dx = 0f; dy = 0f },
                            onDrag = { change, amount -> change.consume(); dx += amount.x; dy += amount.y }
                        )
                    },
                contentAlignment = Alignment.Center
            ) { Text("↘", style = clusterStyle(18f, FontWeight.Bold, Color.Black)) }
        }
    }
}

// ------------------------------------------------------------------ dialogs and bar buttons

@Composable
internal fun BarButton(label: String, enabled: Boolean = true, primary: Boolean = false, danger: Boolean = false, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val bg = when { !enabled -> DashColors.PanelHighlight.copy(alpha = 0.4f); primary -> accent.base; danger -> DashColors.Danger.copy(alpha = 0.85f); else -> DashColors.PanelHighlight }
    Box(
        Modifier
            .heightIn(min = 40.dp)
            .background(bg, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = clusterStyle(14f, FontWeight.Bold, if (enabled) Color.White else DashColors.TextSecondary))
    }
}

@Composable
private fun AddWidgetDialog(onDismiss: () -> Unit, onPick: (WidgetDescriptor) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE") } },
        title = { Text("Add widget") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                WidgetCategory.entries.forEach { cat ->
                    val items = WidgetRegistry.all().filter { it.category == cat }
                    if (items.isNotEmpty()) {
                        Text(cat.label.uppercase(), style = MaterialTheme.typography.titleSmall, color = LocalAccent.current.glow, modifier = Modifier.padding(top = 8.dp))
                        items.forEach { d ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(d) }.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(d.displayName, style = MaterialTheme.typography.titleMedium)
                                Text("${d.defaultSize.colSpan} x ${d.defaultSize.rowSpan}", style = MaterialTheme.typography.bodyMedium, color = DashColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun ConfigDialog(w: WidgetInstance, d: WidgetDescriptor, onChange: (WidgetInstance) -> Unit, onDismiss: () -> Unit) {
    val config = WidgetConfig(w.config)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("DONE") } },
        title = { Text(d.displayName) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                d.options.forEach { opt ->
                    when (opt) {
                        is ConfigOption.Toggle -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(opt.label, style = MaterialTheme.typography.titleMedium)
                            Switch(checked = config.bool(opt.key, opt.default), onCheckedChange = { onChange(w.copy(config = w.config + (opt.key to it.toString()))) })
                        }
                        is ConfigOption.Choice -> {
                            Text(opt.label, style = MaterialTheme.typography.titleMedium, color = LocalAccent.current.glow)
                            val current = config.string(opt.key, opt.default)
                            opt.options.forEach { (value, label) ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { onChange(w.copy(config = w.config + (opt.key to value))) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = current == value, onClick = { onChange(w.copy(config = w.config + (opt.key to value))) })
                                    Text(label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}
