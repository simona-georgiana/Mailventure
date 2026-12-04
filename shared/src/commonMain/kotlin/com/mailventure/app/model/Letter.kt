package com.mailventure.app.model

/**
 * A letter and the journey attached to it.
 *
 * Journey progress is always derived from wall-clock timestamps so a journey
 * keeps moving while the application is closed and resumes correctly when it
 * is reopened.
 */
data class Letter(
    val id: String,
    val recipientName: String,
    val message: String,
    val origin: City,
    val destination: City,
    val transport: Transport,
    val personality: Personality,
    val adventureLevel: AdventureLevel,
    val createdAtEpochMillis: Long,
    val journeyStartEpochMillis: Long,
    val journeyEndEpochMillis: Long,
) {
    val totalDurationMillis: Long
        get() = (journeyEndEpochMillis - journeyStartEpochMillis).coerceAtLeast(1L)

    fun progressAt(nowEpochMillis: Long): Float {
        if (nowEpochMillis <= journeyStartEpochMillis) return 0f
        if (nowEpochMillis >= journeyEndEpochMillis) return 1f
        val elapsed = nowEpochMillis - journeyStartEpochMillis
        return (elapsed.toDouble() / totalDurationMillis.toDouble()).toFloat()
    }

    fun isDeliveredAt(nowEpochMillis: Long): Boolean =
        nowEpochMillis >= journeyEndEpochMillis

    fun isTravellingAt(nowEpochMillis: Long): Boolean =
        nowEpochMillis in journeyStartEpochMillis until journeyEndEpochMillis

    fun remainingMillisAt(nowEpochMillis: Long): Long =
        (journeyEndEpochMillis - nowEpochMillis).coerceAtLeast(0L)
}
