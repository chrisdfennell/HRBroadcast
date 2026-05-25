package com.hrbroadcast.wear.broadcast

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.MeasureClient
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DataTypeAvailability
import androidx.health.services.client.data.DeltaDataType
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.hrbroadcast.shared.BroadcastStatus
import com.hrbroadcast.shared.HeartRateSample
import com.hrbroadcast.wear.MainActivity
import com.hrbroadcast.wear.R
import com.hrbroadcast.wear.ble.HeartRateGattServer
import com.hrbroadcast.wear.data.PhoneRelay
import com.hrbroadcast.wear.state.BroadcastState
import kotlinx.coroutines.launch

/**
 * Foreground service: subscribes to HR via Health Services, mirrors each sample
 * to the BLE GATT server (for the bike) and to the phone (for the mirror UI).
 */
class HeartRateBroadcastService : LifecycleService() {

    private lateinit var gattServer: HeartRateGattServer
    private lateinit var measureClient: MeasureClient
    private lateinit var phoneRelay: PhoneRelay

    private var measureCallback: MeasureCallback? = null
    private var started = false
    private var sensorActive = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        phoneRelay = PhoneRelay(this)
        measureClient = HealthServices.getClient(this).measureClient
        gattServer = HeartRateGattServer(
            context = this,
            onClientCountChanged = { count ->
                BroadcastState.setClients(count)
                if (started) {
                    if (count > 0) startSensor() else stopSensor()
                }
                lifecycleScope.launch {
                    phoneRelay.sendStatus(BroadcastStatus(broadcasting = started, subscribedClients = count))
                }
            },
        ) { msg ->
            BroadcastState.setError(msg)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> startBroadcasting()
        }
        return START_STICKY
    }

    private fun startBroadcasting() {
        if (started) return
        startForeground(NOTIF_ID, buildNotification(), foregroundServiceType())

        if (!gattServer.start()) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        measureCallback = object : MeasureCallback {
            override fun onAvailabilityChanged(dataType: DeltaDataType<*, *>, availability: Availability) {
                if (availability !is DataTypeAvailability) return
                when (availability) {
                    DataTypeAvailability.AVAILABLE -> {
                        BroadcastState.setAcquiring(false)
                        BroadcastState.setError(null)
                    }
                    DataTypeAvailability.ACQUIRING -> {
                        BroadcastState.setAcquiring(true)
                        BroadcastState.setError(null)
                    }
                    DataTypeAvailability.UNAVAILABLE_DEVICE_OFF_BODY -> {
                        BroadcastState.setAcquiring(false)
                        BroadcastState.setError("Put watch on your wrist")
                    }
                    DataTypeAvailability.UNAVAILABLE -> {
                        BroadcastState.setAcquiring(false)
                        BroadcastState.setError("HR sensor unavailable")
                    }
                    else -> {
                        BroadcastState.setAcquiring(false)
                        BroadcastState.setError(null)
                    }
                }
            }

            override fun onDataReceived(data: DataPointContainer) {
                val points = data.getData(DataType.HEART_RATE_BPM)
                for (point in points) {
                    val bpm = point.value.toInt()
                    if (bpm <= 0) continue
                    val sample = HeartRateSample(bpm, System.currentTimeMillis())
                    BroadcastState.setSample(sample)
                    gattServer.notifyHeartRate(bpm)
                    lifecycleScope.launch { phoneRelay.sendSample(sample) }
                }
            }
        }

        started = true
        BroadcastState.setRunning(value = true)
        lifecycleScope.launch {
            phoneRelay.sendStatus(BroadcastStatus(broadcasting = true, subscribedClients = 0))
        }
    }

    private fun startSensor() {
        if (sensorActive) return
        val cb = measureCallback ?: return
        measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, cb)
        sensorActive = true
    }

    private fun stopSensor() {
        if (!sensorActive) return
        measureCallback?.let {
            try { measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, it) }
            catch (_: Exception) {}
        }
        sensorActive = false
        BroadcastState.setAcquiring(false)
    }

    override fun onDestroy() {
        if (started) {
            stopSensor()
            gattServer.stop()
            started = false
            BroadcastState.setRunning(value = false)
            BroadcastState.setClients(0)
            BroadcastState.setError(null)
            lifecycleScope.launch {
                phoneRelay.sendStatus(BroadcastStatus(broadcasting = false, subscribedClients = 0))
            }
        }
        super.onDestroy()
    }

    private fun foregroundServiceType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        else 0

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Broadcasting heart rate")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.hr_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.hr_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    companion object {
        const val CHANNEL_ID = "hr_broadcast"
        const val NOTIF_ID = 1001
        const val ACTION_STOP = "com.hrbroadcast.wear.STOP"

        fun start(context: Context) {
            val intent = Intent(context, HeartRateBroadcastService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, HeartRateBroadcastService::class.java)
                .apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
