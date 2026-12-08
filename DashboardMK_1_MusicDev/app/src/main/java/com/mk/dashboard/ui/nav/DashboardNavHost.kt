package com.mk.dashboard.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.data.settings.DashboardSettings
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mk.dashboard.ui.dashboard.DashboardEditorScreen
import com.mk.dashboard.ui.dashboard.LayoutsScreen
import com.mk.dashboard.ui.fuel.FuelScreen
import com.mk.dashboard.ui.history.HistoryScreen
import com.mk.dashboard.platform.music.MusicScreen
import com.mk.dashboard.ui.ride.RideScreen
import com.mk.dashboard.ui.settings.SettingsScreen
import com.mk.dashboard.ui.theme.DashColors
import com.mk.dashboard.ui.theme.LocalAccent

object Routes {
    const val EDITOR = "editor"
    const val LAYOUTS = "layouts"
}

enum class Tab(val route: String, val label: String) {
    RIDE("ride", "RIDE"),
    FUEL("fuel", "FUEL"),
    HISTORY("history", "HISTORY"),
    SETTINGS("settings", "SETTINGS"),
    MUSIC("music", "MUSIC"),
}

@Composable
fun DashboardNavHost() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val app = context.applicationContext as DashboardApp
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = DashboardSettings())
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    LaunchedEffect(current, settings.orientation) {
        val activity = context.findActivityOrNull()
        activity?.requestedOrientation = if (current == Tab.FUEL.route) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else if (settings.orientation == "PORTRAIT") {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }
    val tabRoutes = Tab.entries.map { it.route }
    // Ride and the editor are full-screen immersive; the dashboards manager and other tabs respect system bars.
    val immersive = current == null || current == Tab.RIDE.route || current == Routes.EDITOR

    val go: (Tab) -> Unit = { tab ->
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DashColors.Background)
            // Ride is full-screen immersive; other tabs respect system bars.
            .then(if (immersive) Modifier else Modifier.windowInsetsPadding(WindowInsets.systemBars))
    ) {
        Box(Modifier.weight(1f)) {
            NavHost(navController = nav, startDestination = Tab.RIDE.route) {
                composable(Tab.RIDE.route) { RideScreen(onNavigate = go, onOpenRoute = { nav.navigate(it) }) }
                composable(Tab.FUEL.route) { FuelScreen() }
                composable(Tab.HISTORY.route) { HistoryScreen() }
                composable(Tab.SETTINGS.route) { SettingsScreen() }
                composable(Tab.MUSIC.route) { MusicScreen() }
                composable(Routes.EDITOR) {
                    DashboardEditorScreen(onClose = { nav.popBackStack() }, onOpenLayouts = { nav.navigate(Routes.LAYOUTS) })
                }
                composable(Routes.LAYOUTS) { LayoutsScreen(onBack = { nav.popBackStack() }) }
            }
        }
        if (current != null && current != Tab.RIDE.route && current in tabRoutes) TabBar(current = current, onSelect = go)
    }
}

/** Custom cluster-style tab strip (no stock Material nav bar). */
@Composable
fun TabBar(current: String?, onSelect: (Tab) -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(DashColors.Panel)
            .height(52.dp)
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab.route == current
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable { onSelect(tab) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tab.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) accent.glow else DashColors.TextSecondary,
                )
                if (selected) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth(0.5f)
                            .height(3.dp)
                            .background(accent.glow)
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}
