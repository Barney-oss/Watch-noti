package com.nardos.watchnoti

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

/** Reads the watch battery and hands it to the phone. */
object BatterySync {

    data class Reading(val level: Int, val charging: Boolean)

    fun read(context: Context): Reading {
        val intent: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        return Reading(percent, charging)
    }

    suspend fun send(context: Context): Reading {
        val reading = read(context)
        val request = PutDataMapRequest.create("/battery").apply {
            dataMap.putInt("level", reading.level)
            dataMap.putBoolean("charging", reading.charging)
            // The time makes every update "new", so the phone always hears it.
            dataMap.putLong("time", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        WatchAlert.check(context, reading)
        Wearable.getDataClient(context).putDataItem(request).await()
        return reading
    }
}
