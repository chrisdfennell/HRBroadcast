package com.hrbroadcast.mobile.data

import com.hrbroadcast.shared.BroadcastStatus
import com.hrbroadcast.shared.HeartRateSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Process-wide state populated by WatchListenerService, observed by UI. */
object PhoneState {
    private val _latestSample = MutableStateFlow<HeartRateSample?>(null)
    val latestSample: StateFlow<HeartRateSample?> = _latestSample.asStateFlow()

    private val _status = MutableStateFlow(BroadcastStatus(broadcasting = false, subscribedClients = 0))
    val status: StateFlow<BroadcastStatus> = _status.asStateFlow()

    fun setSample(sample: HeartRateSample) { _latestSample.value = sample }
    fun setStatus(status: BroadcastStatus) { _status.value = status }
}
