package com.nardos.watchnoti

import android.content.Context
import android.content.SharedPreferences

/** The last reading from the watch, plus your alert settings. */
class Store(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("watch", Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt("level", -1)
        set(v) = prefs.edit().putInt("level", v).apply()
    var charging: Boolean
        get() = prefs.getBoolean("charging", false)
        set(v) = prefs.edit().putBoolean("charging", v).apply()
    var time: Long
        get() = prefs.getLong("time", 0L)
        set(v) = prefs.edit().putLong("time", v).apply()
    var threshold: Int
        get() = prefs.getInt("threshold", 30)
        set(v) { prefs.edit().putInt("threshold", v).apply(); sendSettings() }
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(v) { prefs.edit().putBoolean("enabled", v).apply(); sendSettings() }

    private val appContext = context.applicationContext

    /** The watch uses the same limit and on/off switch for its own alert. */
    fun sendSettings() {
        val request = com.google.android.gms.wearable.PutDataMapRequest.create("/settings").apply {
            dataMap.putInt("threshold", threshold)
            dataMap.putBoolean("enabled", enabled)
        }.asPutDataRequest().setUrgent()
        com.google.android.gms.wearable.Wearable.getDataClient(appContext).putDataItem(request)
    }
    /** True once we've warned you, so you get one alert per low spell, not one every 15 min. */
    var alerted: Boolean
        get() = prefs.getBoolean("alerted", false)
        set(v) = prefs.edit().putBoolean("alerted", v).apply()
}
