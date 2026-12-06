package com.nardos.watchnoti

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

class RequestListenerService : WearableListenerService() {

    /** The phone app sends its alert settings here. */
    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED || event.dataItem.uri.path != "/settings") continue
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            WatchAlert.saveSettings(this, map.getInt("threshold", 30), map.getBoolean("enabled", true))
            WatchAlert.check(this, BatterySync.read(this))
        }
        events.release()
    }

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == "/battery/request") {
            // This already runs off the main thread.
            runCatching { runBlocking { BatterySync.send(applicationContext) } }
            BatteryWorker.schedule(applicationContext)
        }
    }
}
