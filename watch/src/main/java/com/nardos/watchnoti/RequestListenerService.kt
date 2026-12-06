package com.nardos.watchnoti

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

class RequestListenerService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == "/battery/request") {
            // This already runs off the main thread.
            runCatching { runBlocking { BatterySync.send(applicationContext) } }
            BatteryWorker.schedule(applicationContext)
        }
    }
}
