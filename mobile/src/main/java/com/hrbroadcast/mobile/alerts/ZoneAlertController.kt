package com.hrbroadcast.mobile.alerts

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.hrbroadcast.mobile.R
import com.hrbroadcast.shared.ZoneConfig

/**
 * Posts a single sticky notification when HR leaves the target zone, updates
 * it as state changes, and clears it on return. Debounced by tracking last state.
 */
class ZoneAlertController(private val context: Context) {
    private val nm = context.getSystemService(NotificationManager::class.java)
    private var lastInZone: Boolean? = null

    init {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.zone_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.zone_channel_desc)
        }
        nm.createNotificationChannel(channel)
    }

    fun evaluate(bpm: Int, config: ZoneConfig) {
        if ((!config.alertsEnabled) || (bpm <= 0)) {
            clear()
            return
        }
        val inZone = config.isInZone(bpm)
        if (inZone == lastInZone) return
        lastInZone = inZone

        if (inZone) {
            nm.cancel(NOTIF_ID)
        } else {
            val direction = if (bpm < config.lowerBpm()) "below" else "above"
            val text = "HR $bpm BPM is $direction target zone (${config.lowerBpm()}-${config.upperBpm()})"
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("Out of zone")
                .setContentText(text)
                .setOnlyAlertOnce(true)
                .build()
            nm.notify(NOTIF_ID, notif)
        }
    }

    private fun clear() {
        lastInZone = null
        nm.cancel(NOTIF_ID)
    }

    companion object {
        const val CHANNEL_ID = "zone_alerts"
        const val NOTIF_ID = 2001
    }
}
