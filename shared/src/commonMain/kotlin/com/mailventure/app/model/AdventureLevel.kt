package com.mailventure.app.model

/**
 * How eventful a journey should feel. Higher levels introduce more
 * discoveries, detours and delays, which also stretch the travel time.
 */
enum class AdventureLevel(
    val displayName: String,
    val description: String,
    val durationFactor: Double,
    val eventMultiplier: Double,
) {
    CALM(
        displayName = "Calm",
        description = "A quiet journey with few surprises.",
        durationFactor = 0.95,
        eventMultiplier = 0.55,
    ),
    CURIOUS(
        displayName = "Curious",
        description = "A balanced journey with room for discovery.",
        durationFactor = 1.0,
        eventMultiplier = 1.0,
    ),
    WILD(
        displayName = "Wild",
        description = "Anything can happen, and often does.",
        durationFactor = 1.14,
        eventMultiplier = 1.65,
    ),
}
