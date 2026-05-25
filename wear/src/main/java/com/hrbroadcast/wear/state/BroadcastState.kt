package com.hrbroadcast.wear.state

import com.hrbroadcast.shared.HeartRateSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide state shared between MainActivity (UI) and HeartRateBroadcastService.
 * Singleton object: simpler than DI for a 2-module app.
 */
object BroadcastState {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _latestSample = MutableStateFlow<HeartRateSample?>(null)
    val latestSample: StateFlow<HeartRateSample?> = _latestSample.asStateFlow()

    private val _connectedClients = MutableStateFlow(0)
    val connectedClients: StateFlow<Int> = _connectedClients.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _acquiring = MutableStateFlow(false)
    val acquiring: StateFlow<Boolean> = _acquiring.asStateFlow()

    fun setRunning(value: Boolean) { _running.value = value }
    fun setSample(value: HeartRateSample) { _latestSample.value = value }
    fun setClients(value: Int) { _connectedClients.value = value }
    fun setError(value: String?) { _lastError.value = value }
    fun setAcquiring(value: Boolean) { _acquiring.value = value }
}
