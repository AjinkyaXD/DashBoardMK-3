package com.mk.dashboard.data.dashboard

import org.json.JSONObject

/** Widget config <-> JSON string. Flat string map; tolerant of corrupt input (returns empty config). */
object ConfigCodec {
    fun encode(config: Map<String, String>): String = JSONObject(config as Map<*, *>).toString()

    fun decode(json: String): Map<String, String> = try {
        val o = JSONObject(json)
        buildMap { o.keys().forEach { k -> put(k, o.optString(k)) } }
    } catch (e: Exception) {
        emptyMap()
    }
}
