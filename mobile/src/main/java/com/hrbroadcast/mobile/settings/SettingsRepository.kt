package com.hrbroadcast.mobile.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hrbroadcast.shared.HeartRateZone
import com.hrbroadcast.shared.ZoneConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "hr_settings")

class SettingsRepository(private val context: Context) {
    private val keyMaxHr = intPreferencesKey("max_hr")
    private val keyZone = stringPreferencesKey("target_zone")
    private val keyAlerts = booleanPreferencesKey("alerts_enabled")

    val config: Flow<ZoneConfig> = context.dataStore.data.map { prefs ->
        ZoneConfig(
            maxHr = prefs[keyMaxHr] ?: 185,
            targetZone = prefs[keyZone]?.let { runCatching { HeartRateZone.valueOf(it) }.getOrNull() }
                ?: HeartRateZone.AEROBIC,
            alertsEnabled = prefs[keyAlerts] ?: true,
        )
    }

    suspend fun update(maxHr: Int, zone: HeartRateZone, alerts: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyMaxHr] = maxHr
            prefs[keyZone] = zone.name
            prefs[keyAlerts] = alerts
        }
    }
}
