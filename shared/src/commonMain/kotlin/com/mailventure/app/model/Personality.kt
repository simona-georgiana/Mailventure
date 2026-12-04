package com.mailventure.app.model

/**
 * The messenger's character. Personality shapes the pace of the journey now
 * and will shape the generated events and diary voice in later milestones.
 */
enum class Personality(
    val displayName: String,
    val tagline: String,
    val description: String,
    val durationFactor: Double,
) {
    REGULAR(
        displayName = "The Regular",
        tagline = "Reliable and calm",
        description = "Follows the plan, keeps a steady pace and rarely wanders.",
        durationFactor = 1.0,
    ),
    RUSHER(
        displayName = "The Rusher",
        tagline = "Always in a hurry",
        description = "Takes the quickest road and counts every passing minute.",
        durationFactor = 0.86,
    ),
    DAYDREAMER(
        displayName = "The Daydreamer",
        tagline = "Drawn to beautiful places",
        description = "Stops for sunsets, old bridges and anything that sparkles.",
        durationFactor = 1.24,
    ),
    CHATTERBOX(
        displayName = "The Chatterbox",
        tagline = "Collects stories and friends",
        description = "Talks to everyone, and every conversation becomes a detour.",
        durationFactor = 1.15,
    ),
}
