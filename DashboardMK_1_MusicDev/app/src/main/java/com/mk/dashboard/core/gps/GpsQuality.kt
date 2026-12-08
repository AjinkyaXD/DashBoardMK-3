package com.mk.dashboard.core.gps

/** Maps horizontal accuracy (metres, smaller is better) to 0..4 signal bars. null = no fix. */
object GpsQuality {
    fun bars(accuracyMetres: Float?): Int = when {
        accuracyMetres == null || accuracyMetres <= 0f -> 0
        accuracyMetres > 50f -> 1
        accuracyMetres > 25f -> 2
        accuracyMetres > 10f -> 3
        else -> 4
    }
}
