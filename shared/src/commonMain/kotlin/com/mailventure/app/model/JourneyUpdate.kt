package com.mailventure.app.model

/** One journey moment, paired with the letter it belongs to. */
data class JourneyUpdate(
    val letter: Letter,
    val event: JourneyEvent,
)
