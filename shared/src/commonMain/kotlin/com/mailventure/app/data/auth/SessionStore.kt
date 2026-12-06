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

/**
 * Platform key-value storage for the session.
 *
 * [namespace] keeps the production and fast-demo sessions apart on the same
 * machine. Production keeps the original empty namespace so existing sessions
 * are not lost.
 */
expect class SessionStore(namespace: String = "") {
    fun load(): StoredSession?
    fun save(session: StoredSession)
    fun clear()
}
