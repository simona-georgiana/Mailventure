package com.mailventure.app.data.profile

import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.data.remote.ApiException
import com.mailventure.app.data.remote.MailventureJson
import com.mailventure.app.data.remote.ProfileDto
import com.mailventure.app.data.remote.SupabaseClient
import com.mailventure.app.model.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Reads and writes the signed-in user's profile and searches for other people
 * by handle. Email addresses never pass through this class.
 */
class ProfileRepository(
    private val api: SupabaseClient,
    private val auth: AuthRepository,
) {
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile.asStateFlow()

    private val _hasLoaded = MutableStateFlow(false)
    val hasLoaded: StateFlow<Boolean> = _hasLoaded.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    suspend fun load(): Boolean {
        val token = auth.validAccessToken() ?: return false
        val userId = auth.session.value?.userId ?: return false
        _busy.value = true
        return try {
            val text = api.get(
                "/rest/v1/profiles?id=eq.$userId&select=id,handle,display_name",
                token,
            )
            val rows = MailventureJson.decodeFromString<List<ProfileDto>>(text)
            _profile.value = rows.firstOrNull()?.let { dto ->
                Profile(
                    id = dto.id ?: userId,
                    handle = dto.handle,
                    displayName = dto.displayName,
                )
            }
            _hasLoaded.value = true
            _loadError.value = null
            true
        } catch (e: Exception) {
            _loadError.value = e.message ?: "Could not load your profile."
            _hasLoaded.value = true
            false
        } finally {
            _busy.value = false
        }
    }

    suspend fun create(handle: String, displayName: String): Boolean {
        val token = auth.validAccessToken() ?: return false
        val userId = auth.session.value?.userId ?: return false
        val normalized = handle.trim().lowercase()
        validateHandle(normalized)?.let {
            _error.value = it
            return false
        }
        if (displayName.isBlank()) {
            _error.value = "Choose a display name."
            return false
        }
        _busy.value = true
        _error.value = null
        return try {
            val body = buildJsonObject {
                put("id", userId)
                put("handle", normalized)
                put("display_name", displayName.trim())
            }.toString()
            api.post("/rest/v1/profiles", token, body)
            load()
        } catch (e: Exception) {
            _error.value = when {
                e is ApiException && e.status == 409 ->
                    "That handle is already taken. Try another one."
                else -> e.message ?: "Could not create your profile."
            }
            false
        } finally {
            _busy.value = false
        }
    }

    /** Search registered users by handle. Returns an empty list on any failure. */
    suspend fun search(query: String): List<Profile> {
        val trimmed = query.trim().lowercase()
        if (trimmed.length < 2) return emptyList()
        val token = auth.validAccessToken() ?: return emptyList()
        return try {
            val encoded = encodeQuery(trimmed)
            val text = api.get(
                "/rest/v1/profiles?select=id,handle,display_name" +
                    "&handle=ilike.*$encoded*&limit=8",
                token,
            )
            MailventureJson.decodeFromString<List<ProfileDto>>(text).mapNotNull { dto ->
                dto.id?.let { Profile(it, dto.handle, dto.displayName) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clear() {
        _profile.value = null
        _hasLoaded.value = false
        _error.value = null
        _loadError.value = null
    }

    fun clearError() {
        _error.value = null
    }

    companion object {
        fun validateHandle(handle: String): String? {
            val normalized = handle.trim().lowercase()
            return when {
                normalized.length !in 3..20 ->
                    "Handle must be between 3 and 20 characters."
                !normalized.matches(Regex("^[a-z0-9_]+$")) ->
                    "Use lowercase letters, numbers and underscores only."
                else -> null
            }
        }

        private fun encodeQuery(value: String): String = buildString {
            for (character in value) {
                if (character.isLetterOrDigit() || character == '_' || character == '-') {
                    append(character)
                } else {
                    append('%')
                    append(character.code.toString(16).uppercase().padStart(2, '0'))
                }
            }
        }
    }
}
