package com.mk.dashboard.ui.ride

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mk.dashboard.ui.dashboard.DashboardHost
import com.mk.dashboard.core.layout.DashboardProfile
import com.mk.dashboard.core.vehicle.Motion
import com.mk.dashboard.ui.nav.Routes
import com.mk.dashboard.ui.nav.Tab
import com.mk.dashboard.ui.nav.TabBar
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent
import java.util.Locale

private fun hasFineLocation(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun permissionsToRequest(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private fun openAppSettings(ctx: Context) {
    ctx.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

@Composable
fun RideScreen(onNavigate: (Tab) -> Unit, onOpenRoute: (String) -> Unit, vm: RideViewModel = viewModel(factory = RideViewModel.Factory)) {
    val ctx = LocalContext.current
    val ui by vm.state.collectAsStateWithLifecycle()
    val layout by vm.layout.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val demo by vm.demo.collectAsStateWithLifecycle()
    var overlay by remember { mutableStateOf(false) }
    var hasPerm by remember { mutableStateOf(hasFineLocation(ctx)) }
    var permBlocked by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasPerm = hasFineLocation(ctx)
        permBlocked = !hasPerm &&
            !ActivityCompat.shouldShowRequestPermissionRationale(ctx.findActivity(), Manifest.permission.ACCESS_FINE_LOCATION)
    }
    fun requestPermissions() { if (permBlocked) openAppSettings(ctx) else launcher.launch(permissionsToRequest()) }

    RideSystemEffects(keepAwake = ui.keepAwake)
    BackHandler(enabled = overlay) { overlay = false }

    // GPS runs only while this screen is visible (or a ride is active, handled by the repository).
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, hasPerm) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { hasPerm = hasFineLocation(ctx); vm.setScreenActive(true) }
                Lifecycle.Event.ON_STOP -> vm.setScreenActive(false)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); vm.setScreenActive(false) }
    }
    DisposableEffect(Unit) { onDispose { vm.setAutoSweep(false) } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1016), Color.Black)))
            .windowInsetsPadding(WindowInsets.displayCutout)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { overlay = !overlay }
    ) {
        DashboardHost(layout, ui)

        if (!hasPerm && !ui.isDemo) {
            PermissionCard(permBlocked, Modifier.align(Alignment.Center), onClick = ::requestPermissions)
        }

        AnimatedVisibility(overlay, enter = fadeIn(), exit = fadeOut()) {
            Overlay(
                ui = ui, demo = demo, hasPerm = hasPerm,
                profiles = profiles, activeId = layout.profile.id, onSelectProfile = vm::selectProfile,
                onEdit = { overlay = false; onOpenRoute(Routes.EDITOR) },
                onManage = { overlay = false; onOpenRoute(Routes.LAYOUTS) },
                onNavigate = onNavigate, onDismiss = { overlay = false },
                onToggleRide = {
                    when {
                        ui.rideActive -> vm.stopRide()
                        !hasPerm -> requestPermissions()
                        else -> {
                            if (vm.startRide()) overlay = false
                            else Toast.makeText(ctx, "Android refused to start the tracking service", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onDemoEnabled = vm::setDemoEnabled, onSpeed = vm::setDemoSpeed,
                onSweep = vm::setAutoSweep, onFuel = vm::setDemoFuel,
            )
        }
    }
}

@Composable
private fun PermissionCard(blocked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Column(
        modifier
            .widthIn(max = 420.dp)
            .background(DashColors.Panel.copy(alpha = 0.96f), RoundedCornerShape(10.dp))
            .border(1.dp, accent.base, RoundedCornerShape(10.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Precise location needed", style = MaterialTheme.typography.titleLarge, color = DashColors.TextPrimary)
        Text(
            if (blocked) "Permission was denied. Open app settings and allow Location > Precise."
            else "GPS speed and distance need precise location. Nothing is sent anywhere; it stays on this phone.",
            style = MaterialTheme.typography.bodyMedium, color = DashColors.TextSecondary, textAlign = TextAlign.Center
        )
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = accent.base)) {
            Text(if (blocked) "Open app settings" else "Grant permission", color = Color.White)
        }
    }
}

/** Landscape lock, immersive full screen and keep-awake: only while the Ride screen is shown. */
@Composable
internal fun RideSystemEffects(keepAwake: Boolean) {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(activity, keepAwake) {
        if (keepAwake) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

private tailrec fun Context.findActivity(): Activity = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("RideScreen must be hosted in an Activity")
}

/** Tap the dashboard to open: ride start/stop, calibration read-out, optional demo mode, navigation. Parked use only. */
@Composable
private fun Overlay(
    ui: RideUiState, demo: DemoControls, hasPerm: Boolean,
    profiles: List<DashboardProfile>, activeId: Long, onSelectProfile: (Long) -> Unit,
    onEdit: () -> Unit, onManage: () -> Unit,
    onNavigate: (Tab) -> Unit, onDismiss: () -> Unit, onToggleRide: () -> Unit,
    onDemoEnabled: (Boolean) -> Unit, onSpeed: (Float) -> Unit, onSweep: (Boolean) -> Unit, onFuel: (Float) -> Unit,
) {
    val accent = LocalAccent.current
    val locked = ui.vehicleMotion == Motion.DRIVE
    val sliderColors = SliderDefaults.colors(thumbColor = accent.glow, activeTrackColor = accent.base)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DashColors.Panel)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button(
                        onClick = onToggleRide,
                        colors = ButtonDefaults.buttonColors(containerColor = if (ui.rideActive) DashColors.Danger else accent.base)
                    ) { Text(if (ui.rideActive) "STOP RIDE" else if (hasPerm) "START RIDE" else "GRANT LOCATION", color = Color.White) }
                    Text(
                        if (ui.rideActive) "Ride: ${String.format(Locale.US, "%.2f", ui.rideKm)} km (GPS estimate)"
                        else "No ride active. Odometer and Trip A only count during a ride.",
                        style = MaterialTheme.typography.bodyMedium, color = DashColors.TextPrimary
                    )
                }
                if (!ui.isDemo) {
                    Text(
                        "Calibration: raw GPS ${String.format(Locale.US, "%.1f", ui.rawSpeedKmh)} km/h, " +
                            "shown ${String.format(Locale.US, "%.1f", ui.speedKmh)} km/h " +
                            "(${String.format(Locale.US, "%+.1f", ui.speedCorrectionPercent)}% correction, set in Settings)",
                        style = MaterialTheme.typography.bodySmall, color = DashColors.TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dashboard", style = MaterialTheme.typography.bodyMedium, color = DashColors.TextSecondary)
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.forEach { p ->
                            val on = p.id == activeId
                            Text(
                                p.name, style = MaterialTheme.typography.titleMedium,
                                color = if (on) Color.Black else if (locked) DashColors.TextSecondary else Color.White,
                                modifier = Modifier
                                    .background(if (on) accent.glow else DashColors.PanelHighlight, RoundedCornerShape(16.dp))
                                    .clickable(enabled = !locked && !on) { onSelectProfile(p.id) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Button(onClick = onEdit, enabled = !locked && activeId > 0) { Text("EDIT") }
                    Button(onClick = onManage, enabled = !locked) { Text("MANAGE") }
                }
                if (locked) Text(
                    "Dashboard switching and editing are locked while the bike is moving.",
                    style = MaterialTheme.typography.bodySmall, color = DashColors.Warning
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Demo mode (fake data for checking the look)", style = MaterialTheme.typography.bodyMedium, color = DashColors.Warning, modifier = Modifier.weight(1f))
                    Switch(checked = demo.enabled, onCheckedChange = onDemoEnabled, colors = SwitchDefaults.colors(checkedTrackColor = accent.base))
                }
                if (demo.enabled) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Speed ${String.format(Locale.US, "%.0f", demo.speedKmh)}", style = MaterialTheme.typography.bodyMedium, color = DashColors.TextPrimary, modifier = Modifier.width(90.dp))
                        Slider(
                            value = demo.speedKmh.coerceIn(0f, ui.speedMaxKmh.toFloat()), onValueChange = onSpeed,
                            valueRange = 0f..ui.speedMaxKmh.toFloat(), colors = sliderColors, enabled = !demo.autoSweep, modifier = Modifier.weight(1f)
                        )
                        Text("Auto sweep", style = MaterialTheme.typography.bodyMedium, color = DashColors.TextPrimary)
                        Switch(checked = demo.autoSweep, onCheckedChange = onSweep, colors = SwitchDefaults.colors(checkedTrackColor = accent.base))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Fuel ${(demo.fuelFraction * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = DashColors.TextPrimary, modifier = Modifier.width(90.dp))
                        Slider(value = demo.fuelFraction, onValueChange = onFuel, valueRange = 0f..1f, colors = sliderColors, modifier = Modifier.weight(1f))
                    }
                }
            }
            TabBar(current = Tab.RIDE.route, onSelect = onNavigate)
        }
    }
}
