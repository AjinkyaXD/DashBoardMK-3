package com.mk.dashboard.platform.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.mk.dashboard.core.vehicle.Vec3
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * Smoothed gravity vector in the phone's own axes (about 5 Hz, ~1 s smoothing so engine vibration averages out).
 * Uses the gravity sensor, or the accelerometer if the phone has none. Emits null once if neither exists.
 */
fun gravityFlow(context: Context): Flow<Vec3?> = callbackFlow<Vec3?> {
    val sm = context.getSystemService(SensorManager::class.java)
    val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    if (sm == null || sensor == null) {
        trySend(null)
        awaitClose { }
        return@callbackFlow
    }
    var smooth: Vec3? = null
    val listener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val v = Vec3(e.values[0].toDouble(), e.values[1].toDouble(), e.values[2].toDouble())
            val s = smooth
            smooth = if (s == null) v else s * 0.8 + v * 0.2
            trySend(smooth)
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    awaitClose { sm.unregisterListener(listener) }
}.conflate()
