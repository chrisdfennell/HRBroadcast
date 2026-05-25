package com.hrbroadcast.mobile.data

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.hrbroadcast.mobile.alerts.ZoneAlertController
import com.hrbroadcast.mobile.settings.SettingsRepository
import com.hrbroadcast.shared.BroadcastStatus
import com.hrbroadcast.shared.DataLayerPaths
import com.hrbroadcast.shared.HeartRateSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Receives HR samples + status from the watch. */
class WatchListenerService : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var settings: SettingsRepository
    private lateinit var alerts: ZoneAlertController

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(applicationContext)
        alerts = ZoneAlertController(applicationContext)
    }

    override fun onMessageReceived(event: MessageEvent) {
        when (event.path) {
            DataLayerPaths.HR_SAMPLE -> {
                val sample = HeartRateSample.fromBytes(event.data)
                PhoneState.setSample(sample)
                scope.launch {
                    val config = settings.config.first()
                    alerts.evaluate(sample.bpm, config)
                }
            }
            DataLayerPaths.HR_STATUS -> {
                PhoneState.setStatus(BroadcastStatus.fromBytes(event.data))
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
