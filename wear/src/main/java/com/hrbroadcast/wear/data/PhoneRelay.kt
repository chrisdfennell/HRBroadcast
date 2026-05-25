package com.hrbroadcast.wear.data

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import com.hrbroadcast.shared.BroadcastStatus
import com.hrbroadcast.shared.DataLayerPaths
import com.hrbroadcast.shared.HeartRateSample
import kotlinx.coroutines.tasks.await

/** Sends HR samples and status updates from watch to any connected phone nodes. */
class PhoneRelay(context: Context) {
    private val tag = "PhoneRelay"
    private val messageClient = Wearable.getMessageClient(context)
    private val nodeClient = Wearable.getNodeClient(context)

    suspend fun sendSample(sample: HeartRateSample) =
        sendToNodes(DataLayerPaths.HR_SAMPLE, sample.toBytes())

    suspend fun sendStatus(status: BroadcastStatus) =
        sendToNodes(DataLayerPaths.HR_STATUS, status.toBytes())

    private suspend fun sendToNodes(path: String, payload: ByteArray) {
        val nodes: List<Node> = try {
            nodeClient.connectedNodes.await()
        } catch (e: Exception) {
            Log.w(tag, "connectedNodes failed: ${e.message}")
            return
        }
        for (node in nodes) {
            try {
                messageClient.sendMessage(node.id, path, payload).await()
            } catch (e: Exception) {
                Log.w(tag, "send $path to ${node.displayName} failed: ${e.message}")
            }
        }
    }
}
