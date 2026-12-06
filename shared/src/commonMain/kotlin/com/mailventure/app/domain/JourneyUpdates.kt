package com.mailventure.app.domain

import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.JourneyEventType
import com.mailventure.app.model.JourneyUpdate
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox

private const val FIRST_RUN_WINDOW_MILLIS = 24L * 60L * 60L * 1000L

/**
 * Returns diary entries that have already occurred, strictly ordered by
 * [JourneyEvent.eventAtEpochMillis] then [JourneyEvent.sequence].
 */
fun sortedDiaryEvents(
    events: List<JourneyEvent>,
    nowEpochMillis: Long,
): List<JourneyEvent> = events
    .filter { it.eventAtEpochMillis <= nowEpochMillis }
    .sortedWith(
        compareBy<JourneyEvent> { it.eventAtEpochMillis }
            .thenBy { it.sequence },
    )

/**
 * Every diary moment that has already happened, newest first. The sender and
 * the recipient see the same list because they read the same events.
 */
fun journeyUpdates(
    letters: List<Letter>,
    nowEpochMillis: Long,
): List<JourneyUpdate> = letters
    .flatMap { letter ->
        letter.events.mapNotNull { event ->
            if (event.eventAtEpochMillis > nowEpochMillis) null else JourneyUpdate(letter, event)
        }
    }
    .sortedWith(
        compareByDescending<JourneyUpdate> { it.event.eventAtEpochMillis }
            .thenByDescending { it.event.sequence },
    )

/**
 * Counts unread updates cleanly. On a fresh install ([lastSeenEpochMillis] <= 0),
 * only updates from the last 24 hours are counted so historical journeys do not
 * flood the badge. Once the user opens the feed, only strictly newer updates count.
 */
fun countUnreadUpdates(
    updates: List<JourneyUpdate>,
    lastSeenEpochMillis: Long,
    nowEpochMillis: Long,
): Int {
    val threshold = if (lastSeenEpochMillis > 0L) {
        lastSeenEpochMillis
    } else {
        (nowEpochMillis - FIRST_RUN_WINDOW_MILLIS).coerceAtLeast(0L)
    }
    return updates.count { it.event.eventAtEpochMillis > threshold }
}

/**
 * Turns a raw diary event into a warm, letter-centric notification headline,
 * adapted to whether the user sent or is receiving the letter.
 */
fun formatUpdateHeadline(update: JourneyUpdate): String {
    val event = update.event
    val letter = update.letter
    val subject = if (letter.box == LetterBox.INBOX) {
        val sender = letter.senderName.trim()
        if (sender.isNotEmpty()) "$sender's letter" else "A letter for you"
    } else {
        "Your letter"
    }
    val place = event.placeName.ifBlank { event.country }
    return when (event.type) {
        JourneyEventType.DEPARTURE -> "$subject departed $place"
        JourneyEventType.CITY_STOP -> "$subject stopped in $place"
        JourneyEventType.CAFE -> "$subject paused at a café in $place"
        JourneyEventType.REST -> "$subject took a rest break near $place"
        JourneyEventType.MEETING -> "$subject met a fellow traveller in $place"
        JourneyEventType.WEATHER -> "$subject ran into weather near $place"
        JourneyEventType.BORDER -> "$subject crossed into ${event.country.ifBlank { place }}"
        JourneyEventType.DELAY -> "$subject hit a brief delay near $place"
        JourneyEventType.APPROACH -> "$subject is approaching ${letter.destination.name}"
        JourneyEventType.ARRIVAL -> "$subject arrived in ${letter.destination.name}"
    }
}
