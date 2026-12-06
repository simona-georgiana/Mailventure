package com.mailventure.app.model

/**
 * Which side of a letter a user is looking at.
 *
 * A letter is one artefact with two perspectives: the sender keeps it in the
 * outbox, the recipient finds it in the inbox. Both see the same journey.
 */
enum class LetterBox {
    INBOX,
    OUTBOX,
}

/**
 * A letter and the journey attached to it.
 *
 * Journey progress is always derived from wall-clock timestamps so a journey
 * keeps moving while the application is closed and resumes correctly when it
 * is reopened.
 *
 * [message] is intentionally nullable. The server only releases the content to
 * the recipient once the journey has ended, so a letter can exist in memory
 * with its journey and metadata but without its words. A null message means
 * "not available yet", never "empty letter".
 */
data class Letter(
    val id: String,
    val recipientName: String,
    val message: String?,
    val origin: City,
    val destination: City,
    val transport: Transport,
    val personality: Personality,
    val adventureLevel: AdventureLevel,
    val createdAtEpochMillis: Long,
    val journeyStartEpochMillis: Long,
    val journeyEndEpochMillis: Long,
    val senderId: String = "",
    val recipientId: String = "",
    val senderName: String = "",
    val recipientHandle: String = "",
    val box: LetterBox = LetterBox.OUTBOX,
    val isRead: Boolean = false,
    val contentAvailable: Boolean = message != null,
    val events: List<JourneyEvent> = emptyList(),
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

/**
 * Everything needed to ask the backend to create a letter. The journey
 * timestamps are deliberately absent: the server decides when the journey
 * starts and ends.
 */
data class LetterDraft(
    val recipientHandle: String?,
    val recipientName: String,
    val message: String,
    val origin: City,
    val destination: City,
    val transport: Transport,
    val personality: Personality,
    val adventureLevel: AdventureLevel,
)
