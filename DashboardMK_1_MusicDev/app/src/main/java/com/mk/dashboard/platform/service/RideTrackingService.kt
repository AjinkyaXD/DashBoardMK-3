package com.mk.dashboard.platform.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.MainActivity
import com.mk.dashboard.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Foreground service (type: location). Its job is to keep the process alive and GPS permitted while a ride is active.
 * All tracking logic lives in TrackingRepository; this service only mirrors the ride lifecycle.
 */
class RideTrackingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as DashboardApp).trackingRepository
        if (intent?.action == ACTION_STOP) {
            repo.stopRide()
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } catch (e: Exception) {
            // e.g. location permission missing or background start not allowed: do not pretend a ride is running.
            stopSelf()
            return START_NOT_STICKY
        }

        repo.startRide()
        watcher?.cancel()
        watcher = scope.launch {
            val started = withTimeoutOrNull(5_000) { repo.state.first { it.rideActive } }
            if (started == null) { stopSelf(); return@launch }
            repo.state.first { !it.rideActive }
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        (application as DashboardApp).trackingRepository.flush()
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Ride tracking", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Shown while DashboardMK_1 is tracking a ride" }
        )
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_dash)
        .setContentTitle("Ride in progress")
        .setContentText("DashboardMK_1 is using GPS. Tap to open.")
        .setOngoing(true)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setContentIntent(
            PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        )
        .addAction(
            0, "Stop ride",
            PendingIntent.getService(
                this, 1, Intent(this, RideTrackingService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    companion object {
        const val ACTION_START = "com.mk.dashboard.action.START_RIDE"
        const val ACTION_STOP = "com.mk.dashboard.action.STOP_RIDE"
        private const val CHANNEL_ID = "ride_tracking"
        private const val NOTIFICATION_ID = 1001
    }
}
