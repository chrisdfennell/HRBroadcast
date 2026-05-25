package com.hrbroadcast.wear.data

import android.content.Intent
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.hrbroadcast.shared.DataLayerPaths
import com.hrbroadcast.wear.broadcast.HeartRateBroadcastService

/** Receives start/stop commands from the phone. */
class ControlMessageService : WearableListenerService() {
    override fun onMessageReceived(event: MessageEvent) {
        when (event.path) {
            DataLayerPaths.CONTROL_START -> HeartRateBroadcastService.start(this)
            DataLayerPaths.CONTROL_STOP -> {
                startService(
                    Intent(this, HeartRateBroadcastService::class.java).apply {
                        action = HeartRateBroadcastService.ACTION_STOP
                    }
                )
            }
        }
    }
}
