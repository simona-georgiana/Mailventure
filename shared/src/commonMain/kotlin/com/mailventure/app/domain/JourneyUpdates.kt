package com.mailventure.app.domain

import com.mailventure.app.model.JourneyUpdate
import com.mailventure.app.model.Letter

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
