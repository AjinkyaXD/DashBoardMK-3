package com.mk.dashboard

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.ui.nav.DashboardNavHost
import com.mk.dashboard.ui.theme.DashboardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as DashboardApp).settingsRepository

        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle(initialValue = DashboardSettings())

            // Brightness override applies app-wide so you can preview it from Settings.
            LaunchedEffect(settings.brightnessOverride) {
                val lp = window.attributes
                lp.screenBrightness = settings.brightnessOverride
                    ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            }

            DashboardTheme(accent = settings.accent) {
                DashboardNavHost()
            }
        }
    }
}
