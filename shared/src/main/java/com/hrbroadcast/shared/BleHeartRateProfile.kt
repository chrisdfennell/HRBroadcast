package com.hrbroadcast.shared

import java.util.UUID

/**
 * Bluetooth SIG Heart Rate Profile constants.
 * Spec: https://www.bluetooth.com/specifications/specs/heart-rate-service-1-0/
 */
object BleHeartRateProfile {
    val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180D-0000-1000-8000-00805F9B34FB")
    val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002A37-0000-1000-8000-00805F9B34FB")
    val BODY_SENSOR_LOCATION: UUID = UUID.fromString("00002A38-0000-1000-8000-00805F9B34FB")
    val CLIENT_CHAR_CONFIG: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

    /** "Wrist" per spec table 3.2 */
    const val BODY_SENSOR_LOCATION_WRIST: Byte = 0x02

    /**
     * Encode an HR value into the HR Measurement characteristic format.
     * Flags byte = 0 (UINT8 HR value, no contact, no energy expended, no RR).
     */
    fun encodeMeasurement(bpm: Int): ByteArray {
        val clamped = bpm.coerceIn(0, 255)
        return byteArrayOf(0x00, clamped.toByte())
    }
}
