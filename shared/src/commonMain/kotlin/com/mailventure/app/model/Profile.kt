package com.mailventure.app.model

/**
 * A registered Mailventure user as exposed to other users. Email addresses are
 * never part of this model; they live only in the authentication service.
 */
data class Profile(
    val id: String,
    val handle: String,
    val displayName: String,
) {
    val initials: String
        get() {
            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (parts.isEmpty()) return handle.take(1).uppercase()
            if (parts.size == 1) return parts.first().take(1).uppercase()
            return (parts.first().take(1) + parts.last().take(1)).uppercase()
        }
}
