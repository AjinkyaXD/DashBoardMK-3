package com.mk.dashboard.ui.fuel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mk.dashboard.core.fuel.FuelAnalytics
import com.mk.dashboard.core.fuel.FuelEntry
import com.mk.dashboard.core.fuel.FuelEstimate
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.ui.dashboard.BarButton
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.widgets.builtin.clusterStyle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RUPEE = "\u20B9"
private fun money0(v: Double) = RUPEE + String.format(Locale.US, "%,.0f", v)
private fun money2(v: Double) = RUPEE + String.format(Locale.US, "%,.2f", v)
private fun num(v: Double, d: Int) = String.format(Locale.US, "%.${d}f", v)

@Composable
fun FuelScreen(vm: FuelViewModel = viewModel(factory = FuelViewModel.Factory)) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val estimate by vm.estimate.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val odometer by vm.odometerKm.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FuelEntry?>(null) }
    var deleting by remember { mutableStateOf<FuelEntry?>(null) }
    var settingLevel by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(DashColors.Panel)) {
            listOf("LOG", "ANALYTICS").forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).height(44.dp).clickable { tab = i },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = clusterStyle(16f, FontWeight.Bold, if (tab == i) LocalAccent.current.glow else DashColors.TextSecondary))
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tab == 0) {
                EstimateCard(
                    estimate, settings, entries,
                    onSetLevel = { settingLevel = true },
                    onUseMeasured = { vm.setEfficiency(it) },
                    onResetEfficiency = { vm.setEfficiency(null) }
                )
                BarButton("ADD REFUEL", primary = true) { adding = true }
                if (entries.isEmpty()) {
                    Text("No refuels yet. Add one when you fill up: the estimate and analytics come from these records.",
                        style = clusterStyle(14f, FontWeight.Medium, DashColors.TextSecondary))
                }
                entries.forEach { e -> EntryRow(e) { editing = e } }
            } else {
                AnalyticsTab(entries, settings)
            }
        }
    }

    if (adding) {
        RefuelDialog(
            initial = null,
            defaultPrice = entries.firstOrNull()?.pricePerLitre ?: settings.defaultFuelPrice,
            defaultOdometer = odometer, capacity = settings.tankCapacityLitres,
            onSave = { vm.save(it); adding = false }, onDelete = null, onDismiss = { adding = false }
        )
    }
    editing?.let { e ->
        RefuelDialog(
            initial = e, defaultPrice = e.pricePerLitre, defaultOdometer = e.odometerKm, capacity = settings.tankCapacityLitres,
            onSave = { vm.save(it); editing = null }, onDelete = { deleting = e; editing = null }, onDismiss = { editing = null }
        )
    }
    deleting?.let { e ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this refuel?") },
            text = { Text("It is removed from the log and analytics. The live fuel estimate is not changed.") },
            confirmButton = { TextButton(onClick = { vm.delete(e.id); deleting = null }) { Text("DELETE") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("CANCEL") } },
        )
    }
    if (settingLevel) {
        SetLevelDialog(settings.tankCapacityLitres, estimate.litres,
            onSave = { vm.setLevel(it); settingLevel = false }, onDismiss = { settingLevel = false })
    }
}

// ------------------------------------------------------------------ log tab

@Composable
private fun EstimateCard(
    est: FuelEstimate, settings: DashboardSettings, entries: List<FuelEntry>,
    onSetLevel: () -> Unit, onUseMeasured: (Double) -> Unit, onResetEfficiency: () -> Unit,
) {
    val accent = LocalAccent.current
    val measured = remember(entries) { FuelAnalytics.summary(entries, null, null).measuredKmPerL }
    Column(
        Modifier.fillMaxWidth().background(DashColors.Panel, RoundedCornerShape(10.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("ESTIMATED FUEL (NOT A SENSOR READING)", style = clusterStyle(12f, FontWeight.Bold, DashColors.TextSecondary))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(num(est.litres, 1), style = clusterStyle(44f))
            Text("L of ${num(est.capacityL, 1)} L", style = clusterStyle(18f, FontWeight.SemiBold, DashColors.TextSecondary), modifier = Modifier.padding(bottom = 6.dp))
        }
        Box(Modifier.fillMaxWidth().height(10.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))) {
            Box(Modifier.fillMaxWidth(est.fraction.coerceIn(0f, 1f)).fillMaxHeight().background(if (est.rangeKm < settings.lowFuelWarningKm) DashColors.Warning else accent.glow, RoundedCornerShape(50)))
        }
        Text(
            "About ${est.rangeKm} km left at ${num(est.efficiencyKmPerL, 1)} km/L (" +
                (if (settings.efficiencyOverrideKmPerL != null) "measured" else "configured") + " efficiency).",
            style = clusterStyle(15f, FontWeight.Medium)
        )
        Text(
            "Calculated from GPS distance since your last refuel. It drifts with riding style, so correct the level when you can see the real tank.",
            style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarButton("SET CURRENT LEVEL") { onSetLevel() }
            if (settings.efficiencyOverrideKmPerL != null) {
                BarButton("USE CONFIGURED EFFICIENCY") { onResetEfficiency() }
            } else if (measured != null) {
                BarButton("USE MEASURED ${num(measured, 1)} KM/L") { onUseMeasured(measured) }
            }
        }
        if (measured == null) {
            Text("Measured efficiency needs two full-tank refuels in a row.", style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary))
        }
    }
}

private val rowFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH)

@Composable
private fun EntryRow(e: FuelEntry, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val whenText = Instant.ofEpochMilli(e.timestampMs).atZone(ZoneId.systemDefault()).format(rowFmt)
    Row(
        Modifier.fillMaxWidth().background(DashColors.Panel, RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(whenText, style = clusterStyle(15f, FontWeight.SemiBold))
            Text("Odometer ${num(e.odometerKm, 1)} km" + if (e.notes.isNotBlank()) "  ·  ${e.notes}" else "",
                style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary), maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("${num(e.litres, 2)} L × ${money2(e.pricePerLitre)}", style = clusterStyle(13f, FontWeight.Medium, DashColors.TextSecondary))
            Text(money2(e.totalCost), style = clusterStyle(17f))
        }
        Text(
            if (e.fullTank) "FULL" else "PART",
            style = clusterStyle(11f, FontWeight.Bold, if (e.fullTank) Color.Black else DashColors.TextSecondary),
            modifier = Modifier.background(if (e.fullTank) accent.glow else DashColors.PanelHighlight, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

// ------------------------------------------------------------------ dialogs

@Composable
private fun RefuelDialog(
    initial: FuelEntry?, defaultPrice: Double, defaultOdometer: Double, capacity: Double,
    onSave: (FuelEntry) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val start = remember { Instant.ofEpochMilli(initial?.timestampMs ?: System.currentTimeMillis()).atZone(zone).toLocalDateTime() }
    var price by remember { mutableStateOf(num(initial?.pricePerLitre ?: defaultPrice, 2)) }
    var litres by remember { mutableStateOf(initial?.litres?.let { num(it, 2) } ?: "") }
    var date by remember { mutableStateOf(start.toLocalDate().toString()) }
    var time by remember { mutableStateOf(String.format(Locale.US, "%02d:%02d", start.hour, start.minute)) }
    var odo by remember { mutableStateOf(num(initial?.odometerKm ?: defaultOdometer, 1)) }
    var full by remember { mutableStateOf(initial?.fullTank ?: false) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val p = price.toDoubleOrNull()
    val l = litres.toDoubleOrNull()
    val o = odo.toDoubleOrNull()
    val d = runCatching { LocalDate.parse(date) }.getOrNull()
    val t = runCatching { LocalTime.parse(time) }.getOrNull()
    val error: String? = when {
        p == null || p <= 0 -> "Enter the price per litre"
        l == null || l <= 0 -> "Enter the litres filled"
        l > capacity + 0.5 -> "That is more than the tank capacity (${num(capacity, 1)} L)"
        o == null || o < 0 -> "Enter the odometer reading"
        d == null -> "Date must look like 2026-12-31"
        t == null -> "Time must look like 18:30"
        else -> null
    }
    val total = if (p != null && l != null) p * l else null
    val kb = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add refuel" else "Edit refuel") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(price, { price = it }, label = { Text("Price per litre ($RUPEE)") }, singleLine = true, keyboardOptions = kb)
                OutlinedTextField(litres, { litres = it }, label = { Text("Litres filled") }, singleLine = true, keyboardOptions = kb)
                Text("Total cost: " + (total?.let { money2(it) } ?: "--"), style = clusterStyle(18f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(odo, { odo = it }, label = { Text("Odometer (km)") }, singleLine = true, keyboardOptions = kb)
                Row(Modifier.clickable { full = !full }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = full, onCheckedChange = { full = it })
                    Column {
                        Text("Full tank", style = clusterStyle(16f, FontWeight.SemiBold))
                        Text("Tick only if you filled to the brim. It sets the estimate to a full tank and enables measured efficiency.",
                            style = clusterStyle(11f, FontWeight.Medium, DashColors.TextSecondary))
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
                if (error != null) Text(error, style = clusterStyle(13f, FontWeight.SemiBold, DashColors.Danger))
                if (onDelete != null) TextButton(onClick = onDelete) { Text("DELETE THIS REFUEL", color = DashColors.Danger) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = error == null,
                onClick = {
                    onSave(
                        FuelEntry(
                            id = initial?.id ?: 0L,
                            timestampMs = LocalDateTime.of(d!!, t!!).atZone(zone).toInstant().toEpochMilli(),
                            odometerKm = o!!, litres = l!!, pricePerLitre = p!!, fullTank = full, notes = notes.trim()
                        )
                    )
                }
            ) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } },
    )
}

@Composable
private fun SetLevelDialog(capacity: Double, current: Double, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(num(current, 1)) }
    val v = text.toDoubleOrNull()
    val ok = v != null && v >= 0 && v <= capacity
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set current fuel level") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("How many litres are in the tank right now? (0 to ${num(capacity, 1)})")
                OutlinedTextField(text, { text = it }, label = { Text("Litres") }, singleLine = true, isError = !ok,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Text("Does not change the odometer or Trip A.", style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary))
            }
        },
        confirmButton = { TextButton(enabled = ok, onClick = { onSave(v!!) }) { Text("SET") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } },
    )
}

// ------------------------------------------------------------------ analytics tab

private data class Stat(val label: String, val value: String, val sub: String? = null)

@Composable
private fun AnalyticsTab(entries: List<FuelEntry>, settings: DashboardSettings) {
    val zone = remember { ZoneId.systemDefault() }
    var mode by rememberSaveable { mutableStateOf(0) }           // 0 month, 1 year, 2 all time
    var ym by remember { mutableStateOf(YearMonth.now()) }
    val range: Pair<Long?, Long?> = when (mode) {
        0 -> FuelAnalytics.monthRange(ym, zone)
        1 -> FuelAnalytics.yearRange(ym.year, zone)
        else -> null to null
    }
    val sum = remember(entries, range) { FuelAnalytics.summary(entries, range.first, range.second) }
    val all = remember(entries) { FuelAnalytics.summary(entries, null, null) }
    val label = when (mode) {
        0 -> ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
        1 -> ym.year.toString()
        else -> "All time"
    }
    val accent = LocalAccent.current

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf("MONTH", "YEAR", "ALL TIME").forEachIndexed { i, t ->
            Text(
                t, style = clusterStyle(14f, FontWeight.Bold, if (mode == i) Color.Black else Color.White),
                modifier = Modifier.background(if (mode == i) accent.glow else DashColors.PanelHighlight, RoundedCornerShape(16.dp))
                    .clickable { mode = i }.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        BarButton("<", enabled = mode != 2) { ym = if (mode == 0) ym.minusMonths(1) else ym.minusYears(1) }
        Text(label, style = clusterStyle(20f))
        BarButton(">", enabled = mode != 2) { ym = if (mode == 0) ym.plusMonths(1) else ym.plusYears(1) }
    }

    if (entries.isEmpty()) {
        Text("No refuels recorded yet.", style = clusterStyle(14f, FontWeight.Medium, DashColors.TextSecondary))
        return
    }

    val measured = sum.measuredKmPerL
    val stats = listOf(
        Stat("Fuel spend", money0(sum.totalCost), "${sum.entryCount} refuel(s)"),
        Stat("Litres bought", num(sum.litres, 1) + " L"),
        Stat("Average price", sum.avgPricePerLitre?.let { money2(it) + "/L" } ?: "--"),
        Stat("Distance (odometer)", sum.distanceKm?.let { num(it, 0) + " km" } ?: "--", "up to the last refuel in the period"),
        Stat("Measured efficiency", measured?.let { num(it, 1) + " km/L" } ?: "--",
            if (measured != null) "full-to-full, ${sum.segmentCount} interval(s)" else "needs two full-tank refuels"),
        Stat("Estimated efficiency", num(settings.effectiveEfficiencyKmPerL, 1) + " km/L",
            if (settings.efficiencyOverrideKmPerL != null) "setting (measured value chosen)" else "setting, not measured"),
        Stat("Cost per km", sum.costPerKm?.let { money2(it) } ?: "--", "from full-to-full intervals"),
        Stat("Best mileage", sum.bestKmPerL?.let { num(it, 1) + " km/L" } ?: "--"),
        Stat("Total recorded spend", money0(all.totalCost), "all time"),
    )
    stats.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { StatCard(it, Modifier.weight(1f)) }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }

    val endMonth = if (mode == 2) YearMonth.now() else ym
    val monthly = remember(entries, endMonth) { FuelAnalytics.monthlySpend(entries, endMonth, 12, zone) }
    ChartCard(
        "Monthly fuel spend (12 months to ${endMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))})",
        monthly.map { it.second },
        monthly.map { it.first.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH) },
        { RUPEE + num(it, 0) }
    )
    val segs = remember(entries) { FuelAnalytics.segments(entries).sortedBy { it.endMs }.takeLast(12) }
    if (segs.isNotEmpty()) {
        val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
        ChartCard(
            "Measured efficiency per full-to-full interval (km/L)",
            segs.map { it.kmPerL },
            segs.map { Instant.ofEpochMilli(it.endMs).atZone(zone).format(dayFmt) },
            { num(it, 1) }
        )
    }
}

@Composable
private fun StatCard(s: Stat, modifier: Modifier) {
    Column(modifier.background(DashColors.Panel, RoundedCornerShape(8.dp)).padding(12.dp)) {
        Text(s.label, style = clusterStyle(12f, FontWeight.Medium, DashColors.TextSecondary))
        Text(s.value, style = clusterStyle(24f))
        if (s.sub != null) Text(s.sub, style = clusterStyle(11f, FontWeight.Medium, DashColors.TextSecondary))
    }
}

@Composable
private fun ChartCard(title: String, values: List<Double>, labels: List<String>, fmt: (Double) -> String) {
    Column(Modifier.fillMaxWidth().background(DashColors.Panel, RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = clusterStyle(13f, FontWeight.SemiBold, DashColors.TextSecondary))
        BarChart(values, labels, fmt, LocalAccent.current.glow, Modifier.fillMaxWidth().height(170.dp))
    }
}
