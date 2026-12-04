package com.mailventure.app.data.auth

import kotlinx.serialization.Serializable

/**
 * The minimum needed to restore a session after the app restarts. Only tokens
 * are stored, never a password.
 */
@Serializable
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSeconds: Long,
)

/** Platform key-value storage for the session. */
expect class SessionStore() {
    fun load(): StoredSession?
    fun save(session: StoredSession)
    fun clear()
}
