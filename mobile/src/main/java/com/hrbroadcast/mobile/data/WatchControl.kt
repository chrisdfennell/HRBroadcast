package com.hrbroadcast.mobile.data

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Wearable
import com.hrbroadcast.shared.DataLayerPaths
import kotlinx.coroutines.tasks.await

/** Sends start/stop control messages from phone to all paired watches. */
class WatchControl(context: Context) {
    private val tag = "WatchControl"
    private val messageClient = Wearable.getMessageClient(context)
    private val nodeClient = Wearable.getNodeClient(context)

    suspend fun start() = send(DataLayerPaths.CONTROL_START)
    suspend fun stop() = send(DataLayerPaths.CONTROL_STOP)

    private suspend fun send(path: String) {
        val nodes = try { nodeClient.connectedNodes.await() } catch (e: Exception) {
            Log.w(tag, "no nodes: ${e.message}")
            return
        }
        for (node in nodes) {
            try { messageClient.sendMessage(node.id, path, ByteArray(0)).await() }
            catch (e: Exception) { Log.w(tag, "send $path failed: ${e.message}") }
        }
    }
}
