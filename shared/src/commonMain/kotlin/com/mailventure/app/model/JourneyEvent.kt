package com.mailventure.app.model

/** The kinds of moment a journey can produce. */
enum class JourneyEventType {
    DEPARTURE,
    CITY_STOP,
    CAFE,
    REST,
    MEETING,
    WEATHER,
    BORDER,
    DELAY,
    APPROACH,
    ARRIVAL,
    ;

    companion object {
        fun fromWireName(value: String): JourneyEventType =
            entries.firstOrNull { it.name == value } ?: CITY_STOP
    }
}

/**
 * One moment in a letter's journey.
 *
 * Events are generated deterministically from the route and the letter's
 * transport/personality/adventure settings, then stored on the server. Both
 * participants read the same rows, so the diary and the map agree exactly.
 */
data class JourneyEvent(
    val key: String,
    val sequence: Int,
    val type: JourneyEventType,
    val title: String,
    val narrative: String,
    val placeName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val progress: Float,
    val eventAtEpochMillis: Long,
) {
    fun hasHappenedAt(nowEpochMillis: Long): Boolean =
        nowEpochMillis >= eventAtEpochMillis
}
