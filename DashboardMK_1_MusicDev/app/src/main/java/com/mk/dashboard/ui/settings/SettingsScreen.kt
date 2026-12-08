package com.mk.dashboard.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mk.dashboard.data.settings.AccentKey
import com.mk.dashboard.data.settings.SettingsRules
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import com.mk.dashboard.ui.theme.toAccent
import java.util.Locale

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val tr by vm.counters.collectAsStateWithLifecycle()
    val vehicle by vm.vehicle.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var confirmTripReset by remember { mutableStateOf(false) }

    if (confirmTripReset) {
        AlertDialog(
            onDismissRequest = { confirmTripReset = false },
            title = { Text("Reset Trip A?") },
            text = { Text("Trip A goes back to 0.0 km. Odometer and saved rides are not affected.") },
            confirmButton = { TextButton(onClick = { vm.resetTripA(); confirmTripReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmTripReset = false }) { Text("Cancel") } },
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = DashColors.TextPrimary)
        Text(
            "Saved on this phone.",
            style = MaterialTheme.typography.bodySmall, color = DashColors.TextSecondary
        )

        SectionHeader("Fuel assumptions")
        SettingsCard {
            NumberRow(
                "Usable tank capacity", "Litres. Your assumption.",
                s.tankCapacityLitres, "L", 1.0..30.0, decimals = 1
            ) { v -> vm.update { it.copy(tankCapacityLitres = v) } }
            RowDivider()
            NumberRow(
                "Assumed full-tank range", "Km on a full tank. An assumption, not a measurement.",
                s.fullTankRangeKm, "km", 50.0..2000.0
            ) { v -> vm.update { it.copy(fullTankRangeKm = v) } }
            RowDivider()
            InfoRow(
                "Derived efficiency",
                String.format(Locale.US, "%.1f km/L", s.efficiencyKmPerLitre),
                "Range / capacity. Your assumption."
            )
            RowDivider()
            InfoRow(
                "Efficiency used for range",
                String.format(Locale.US, "%.1f km/L", s.effectiveEfficiencyKmPerL),
                if (s.efficiencyOverrideKmPerL != null) "Measured value chosen on the Fuel screen."
                else "Configured value. Switch to a measured one on the Fuel screen after two full-tank refuels."
            )
            RowDivider()
            NumberRow(
                "Default fuel price",
                "Prefilled in the refuel form (INR per litre) when there is no earlier refuel to copy from.",
                s.defaultFuelPrice, "/L", 1.0..1000.0, decimals = 2
            ) { v -> vm.update { it.copy(defaultFuelPrice = v) } }
            RowDivider()
            Text("Fuel type", style = MaterialTheme.typography.titleMedium, color = DashColors.TextPrimary,
                modifier = Modifier.padding(top = 10.dp))
            ChipRow(SettingsRules.FUEL_TYPES.map { it to (it == s.fuelType) }) { i ->
                vm.update { it.copy(fuelType = SettingsRules.FUEL_TYPES[i]) }
            }
            RowDivider()
            NumberRow(
                "Low-fuel warning", "Range readouts turn amber below this.",
                s.lowFuelWarningKm, "km", 0.0..500.0
            ) { v -> vm.update { it.copy(lowFuelWarningKm = v) } }
        }

        SectionHeader("Speed and distance calibration")
        SettingsCard {
            NumberRow(
                "Speed correction",
                "Shown speed = GPS speed + this %. Bike clusters over-read, so +5% is the starting point. " +
                    "Open the RIDE overlay at a steady speed, compare 'raw GPS' with your cluster, adjust.",
                s.speedCorrectionPercent, "%", -10.0..25.0, decimals = 1
            ) { v -> vm.update { it.copy(speedCorrectionPercent = v) } }
            RowDivider()
            NumberRow(
                "Distance correction",
                "Applied to odometer, Trip A and ride distance. Leave at 0 unless it drifts from your bike's odometer.",
                s.distanceCorrectionPercent, "%", -10.0..10.0, decimals = 1
            ) { v -> vm.update { it.copy(distanceCorrectionPercent = v) } }
        }

        SectionHeader("Counters")
        SettingsCard {
            NumberRow(
                "Total odometer",
                "GPS-derived, kept across restarts. Edit to match your bike's real odometer. Does not change Trip A or ride history.",
                tr.odometerKm, "km", 0.0..999_999.0, decimals = 1
            ) { v -> vm.setOdometerKm(v) }
            RowDivider()
            InfoRow(
                "Trip A (since refuelling)",
                String.format(Locale.US, "%.1f km", tr.tripKm),
                "Also resets automatically when you save a refuel."
            )
            ActionRow("Reset Trip A", null, "RESET") { confirmTripReset = true }
        }

        SectionHeader("Vehicle status (Parked / Drive)")
        SettingsCard {
            InfoRow(
                "Lean angle (live)",
                vehicle.leanDeg?.let { String.format(Locale.US, "%.1f°", it) } ?: "not calibrated",
                "Sideways tilt of the phone since the upright reference. Put the bike on its side stand and note the value."
            )
            RowDivider()
            ActionRow(
                "Set upright reference",
                "With the phone in its holder and the bike held straight up, tap CALIBRATE. Redo it if you move the phone in the holder.",
                "CALIBRATE"
            ) {
                vm.calibrateUpright { ok ->
                    Toast.makeText(ctx, if (ok) "Upright reference saved" else "No sensor reading available", Toast.LENGTH_LONG).show()
                }
            }
            RowDivider()
            NumberRow(
                "Parked lean threshold",
                "At standstill, a lean above this means the bike is on its side stand. Set it a few degrees below the live value you saw on the stand.",
                s.parkedLeanDeg, "°", 3.0..30.0, decimals = 1
            ) { v -> vm.update { it.copy(parkedLeanDeg = v) } }
            RowDivider()
            InfoRow("Status now", vehicle.motion.name, "DRIVE needs GPS speed; PARKED needs standstill plus lean.")
        }

        SectionHeader("Dashboard")
        SettingsCard {
            CommitTextRow(
                "Gear shift speeds",
                "km/h at which the recommendation moves 1>2, 2>3, 3>4, 4>5..",
                current = SettingsRules.formatGearBoundaries(s.gearBoundariesKmh),
                suffix = null, keyboardType = KeyboardType.Number,
                validate = { SettingsRules.parseGearBoundaries(it) != null },
                onCommit = { t ->
                    SettingsRules.parseGearBoundaries(t)?.let { b -> vm.update { it.copy(gearBoundariesKmh = b) } }
                },
                fieldWidth = 170.dp,
            )
            RowDivider()
            NumberRow(
                "Speedometer maximum", "Top of the speed arc.",
                s.speedometerMaxKmh.toDouble(), "km/h", 80.0..200.0
            ) { v -> vm.update { it.copy(speedometerMaxKmh = v.toInt()) } }
            RowDivider()
            ToggleRow("24-hour clock", "Off = 12-hour with AM/PM.", s.use24HourClock) { v ->
                vm.update { it.copy(use24HourClock = v) }
            }
            RowDivider()
            InfoRow("Speed unit", "km/h", "Fixed for V1.")
        }

        SectionHeader("Display")
        SettingsCard {
            Text("Dashboard orientation", style = MaterialTheme.typography.titleMedium, color = DashColors.TextPrimary)
            Text("Fixed orientation ignores the phone's auto-rotate setting. Fuel always opens in portrait.", style = MaterialTheme.typography.bodySmall, color = DashColors.TextSecondary)
            ChipRow(listOf("Landscape" to (s.orientation == "LANDSCAPE"), "Portrait" to (s.orientation == "PORTRAIT"))) { i ->
                vm.update { it.copy(orientation = if (i == 0) "LANDSCAPE" else "PORTRAIT") }
            }
            RowDivider()
            ToggleRow("Keep screen awake", "Applies while the RIDE screen is open.", s.keepScreenAwake) { v ->
                vm.update { it.copy(keepScreenAwake = v) }
            }
            RowDivider()
            ToggleRow("Use system brightness", "Off lets you set a fixed brightness.", s.brightnessOverride == null) { sys ->
                vm.update { it.copy(brightnessOverride = if (sys) null else 0.8f) }
            }
            s.brightnessOverride?.let { b ->
                Slider(
                    value = b, onValueChange = { v -> vm.update { it.copy(brightnessOverride = v) } },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LocalAccent.current.glow, activeTrackColor = LocalAccent.current.base
                    )
                )
            }
            RowDivider()
            Text("Accent colour", style = MaterialTheme.typography.titleMedium, color = DashColors.TextPrimary,
                modifier = Modifier.padding(top = 10.dp))
            ChipRow(AccentKey.entries.map { it.toAccent().label to (it == s.accent) }) { i ->
                vm.update { it.copy(accent = AccentKey.entries[i]) }
            }
        }

        SectionHeader("Coming in later phases")
        Text(
            "Fuel calibration arrives with the fuel system. It is not shown as a button until it works.",
            style = MaterialTheme.typography.bodySmall, color = DashColors.TextSecondary
        )
    }
}
