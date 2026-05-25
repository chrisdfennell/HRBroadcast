package com.hrbroadcast.shared

/** Watch -> Phone status broadcast over Wearable Data Layer. */
data class BroadcastStatus(
    val broadcasting: Boolean,
    val subscribedClients: Int,
) {
    fun toBytes(): ByteArray = byteArrayOf(
        if (broadcasting) 1 else 0,
        subscribedClients.coerceIn(0, 127).toByte(),
    )

    companion object {
        fun fromBytes(bytes: ByteArray): BroadcastStatus =
            BroadcastStatus(bytes[0] == 1.toByte(), bytes[1].toInt())
    }
}
