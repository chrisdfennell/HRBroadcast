package com.hrbroadcast.shared

/** Wearable Data Layer message paths shared by both apps. */
object DataLayerPaths {
    /** Watch -> Phone: live HR sample (HeartRateSample.toBytes()). */
    const val HR_SAMPLE = "/hr/sample"

    /** Watch -> Phone: broadcast status (BroadcastStatus.toBytes()). */
    const val HR_STATUS = "/hr/status"

    /** Phone -> Watch: start broadcasting (no payload). */
    const val CONTROL_START = "/hr/control/start"

    /** Phone -> Watch: stop broadcasting (no payload). */
    const val CONTROL_STOP = "/hr/control/stop"
}
