package com.mailventure.app.data.auth

import com.mailventure.app.data.remote.AuthSessionDto
import com.mailventure.app.data.remote.SupabaseClient
import com.mailventure.app.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The signed-in user as the app needs it. */
data class UserSession(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
)

/**
 * Owns authentication and the access token. Every other repository asks this
 * class for a valid token, so refresh happens in exactly one place.
 */
class AuthRepository(
    private val api: SupabaseClient,
    private val store: SessionStore = SessionStore(),
) {
    private val _session = MutableStateFlow<UserSession?>(null)
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Restore a stored session once at startup, refreshing it if needed. */
    suspend fun restore() {
        if (_isReady.value) return
        val stored = store.load()
        if (stored == null) {
            _isReady.value = true
            return
        }
        _session.value = UserSession(
            userId = stored.userId,
            email = stored.email,
            accessToken = stored.accessToken,
            refreshToken = stored.refreshToken,
            expiresAtEpochSeconds = stored.expiresAtEpochSeconds,
        )
        if (stored.expiresAtEpochSeconds - nowSeconds() < 60) {
            runCatching { api.refresh(stored.refreshToken) }
                .onSuccess { apply(it) }
                .onFailure {
                    store.clear()
                    _session.value = null
                }
        }
        _isReady.value = true
    }

    suspend fun signIn(email: String, password: String): Boolean {
        if (email.isBlank() || password.isBlank()) {
            _error.value = "Enter your email and password."
            return false
        }
        _busy.value = true
        _error.value = null
        return try {
            apply(api.signIn(email.trim(), password))
            true
        } catch (e: Exception) {
            _error.value = friendly(e)
            false
        } finally {
            _busy.value = false
        }
    }

    suspend fun signUp(email: String, password: String): Boolean {
        if (email.isBlank() || password.isBlank()) {
            _error.value = "Enter your email and password."
            return false
        }
        if (password.length < 6) {
            _error.value = "Use a password with at least 6 characters."
            return false
        }
        _busy.value = true
        _error.value = null
        return try {
            apply(api.signUp(email.trim(), password))
            true
        } catch (e: Exception) {
            _error.value = friendly(e)
            false
        } finally {
            _busy.value = false
        }
    }

    suspend fun signOut() {
        val token = _session.value?.accessToken
        if (token != null) {
            runCatching { api.signOut(token) }
        }
        store.clear()
        _session.value = null
        _error.value = null
    }

    /**
     * Returns a token that is valid for at least another minute, refreshing it
     * transparently. Returns null when the session cannot be recovered.
     */
    suspend fun validAccessToken(): String? {
        val current = _session.value ?: return null
        if (current.expiresAtEpochSeconds - nowSeconds() > 60) {
            return current.accessToken
        }
        return try {
            apply(api.refresh(current.refreshToken)).accessToken
        } catch (e: Exception) {
            store.clear()
            _session.value = null
            _error.value = "Your session expired. Please sign in again."
            null
        }
    }

    fun clearError() {
        _error.value = null
    }

    private fun apply(dto: AuthSessionDto): UserSession {
        val session = UserSession(
            userId = dto.user.id,
            email = dto.user.email.orEmpty(),
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken,
            expiresAtEpochSeconds = nowSeconds() + dto.expiresIn,
        )
        store.save(
            StoredSession(
                accessToken = session.accessToken,
                refreshToken = session.refreshToken,
                userId = session.userId,
                email = session.email,
                expiresAtEpochSeconds = session.expiresAtEpochSeconds,
            ),
        )
        _session.value = session
        return session
    }

    private fun nowSeconds(): Long = currentTimeMillis() / 1000L

    private fun friendly(error: Exception): String = when {
        error.message.isNullOrBlank() -> "Something went wrong. Please try again."
        else -> error.message!!
    }
}
