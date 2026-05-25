package com.hrbroadcast.shared

/**
 * A single HR reading. Serialized as a fixed 12-byte payload over the
 * Wearable Data Layer MessageClient: [int32 bpm][int64 timestampMs].
 */
data class HeartRateSample(
    val bpm: Int,
    val timestampMs: Long,
) {
    fun toBytes(): ByteArray = java.nio.ByteBuffer.allocate(12)
        .putInt(bpm)
        .putLong(timestampMs)
        .array()

    companion object {
        fun fromBytes(bytes: ByteArray): HeartRateSample {
            val buf = java.nio.ByteBuffer.wrap(bytes)
            return HeartRateSample(buf.int, buf.long)
        }
    }
}
