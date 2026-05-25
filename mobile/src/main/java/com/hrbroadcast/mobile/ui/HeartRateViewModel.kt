package com.hrbroadcast.mobile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hrbroadcast.mobile.data.PhoneState
import com.hrbroadcast.mobile.data.WatchControl
import com.hrbroadcast.mobile.settings.SettingsRepository
import com.hrbroadcast.shared.BroadcastStatus
import com.hrbroadcast.shared.HeartRateSample
import com.hrbroadcast.shared.HeartRateZone
import com.hrbroadcast.shared.ZoneConfig
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HeartRateViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = SettingsRepository(app)
    private val watch = WatchControl(app)

    val sample: StateFlow<HeartRateSample?> = PhoneState.latestSample
    val status: StateFlow<BroadcastStatus> = PhoneState.status

    val config: StateFlow<ZoneConfig> = settings.config.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ZoneConfig(),
    )

    fun start() = viewModelScope.launch { watch.start() }
    fun stop() = viewModelScope.launch { watch.stop() }

    fun saveZoneConfig(maxHr: Int, zone: HeartRateZone, alerts: Boolean) =
        viewModelScope.launch { settings.update(maxHr, zone, alerts) }
}
