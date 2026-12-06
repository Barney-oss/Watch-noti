package com.nardos.watchnoti

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class BatteryListenerService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED || event.dataItem.uri.path != "/battery") continue
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            Store(this).apply {
                level = map.getInt("level", -1)
                charging = map.getBoolean("charging", false)
                time = map.getLong("time", System.currentTimeMillis())
            }
            Alerts.check(this)
        }
        events.release()
    }
}
