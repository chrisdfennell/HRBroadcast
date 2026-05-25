package com.hrbroadcast.shared

/**
 * Standard 5-zone model based on % of max HR.
 * Default max HR uses the simple 220 - age estimate; user can override.
 */
enum class HeartRateZone(val displayName: String, val lowerPct: Float, val upperPct: Float) {
    REST("Rest", 0f, 0.50f),
    WARMUP("Warm-up (Z1)", 0.50f, 0.60f),
    FAT_BURN("Fat Burn (Z2)", 0.60f, 0.70f),
    AEROBIC("Aerobic (Z3)", 0.70f, 0.80f),
    THRESHOLD("Threshold (Z4)", 0.80f, 0.90f),
    MAX("Max (Z5)", 0.90f, 1.10f);

    companion object {
        fun forHr(bpm: Int, maxHr: Int): HeartRateZone {
            if (bpm <= 0 || maxHr <= 0) return REST
            val pct = bpm.toFloat() / maxHr
            return entries.firstOrNull { pct in it.lowerPct..<it.upperPct } ?: MAX
        }
    }
}

data class ZoneConfig(
    val maxHr: Int = 185,
    val targetZone: HeartRateZone = HeartRateZone.AEROBIC,
    val alertsEnabled: Boolean = true,
) {
    fun lowerBpm(): Int = (maxHr * targetZone.lowerPct).toInt()
    fun upperBpm(): Int = (maxHr * targetZone.upperPct).toInt()
    fun isInZone(bpm: Int): Boolean = bpm in lowerBpm()..upperBpm()
}
