package com.mailventure.app.data.remote

import com.mailventure.app.data.Cities
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.LetterDraft
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import com.mailventure.app.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Instant
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Letters backed by the Supabase project. The server decides the journey
 * timestamps and withholds the content until arrival; this repository simply
 * asks for what it is allowed to see.
 */
class RemoteLetterRepository(
    private val api: SupabaseClient,
    private val auth: AuthRepository,
) : LetterRepository {

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    override val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    override suspend fun refresh() {
        val token = auth.validAccessToken() ?: return
        val userId = auth.session.value?.userId ?: return
        _refreshing.value = true
        try {
            val text = api.get(lettersPath(userId), token)
            val rows = MailventureJson.decodeFromString<List<LetterDto>>(text)
            val now = currentTimeMillis()
            val readableIds = rows
                .filter { it.senderId == userId || now >= parseInstant(it.journeyEnd) }
                .map { it.id }
            val contents = if (readableIds.isEmpty()) {
                emptyMap()
            } else {
                fetchContents(readableIds, token)
            }
            _letters.value = rows.map { it.toLetter(userId, contents[it.id]) }
            _error.value = null
        } catch (e: Exception) {
            _error.value = e.message ?: "Could not refresh your letters."
        } finally {
            _refreshing.value = false
        }
    }

    override suspend fun send(draft: LetterDraft): Result<Letter> {
        val handle = draft.recipientHandle
            ?: return Result.failure(IllegalStateException("Choose a registered recipient."))
        val token = auth.validAccessToken()
            ?: return Result.failure(IllegalStateException("Please sign in again."))
        return try {
            val body = buildJsonObject {
                put("p_recipient_handle", handle)
                put("p_message", draft.message)
                put("p_origin_city_id", draft.origin.id)
                put("p_destination_city_id", draft.destination.id)
                put("p_transport", draft.transport.name)
                put("p_personality", draft.personality.name)
                put("p_adventure_level", draft.adventureLevel.name)
            }.toString()
            val idText = api.rpc("create_letter", token, body)
            val id = MailventureJson.decodeFromString<String>(idText)
            refresh()
            val created = _letters.value.firstOrNull { it.id == id }
            if (created != null) {
                Result.success(created)
            } else {
                Result.failure(
                    IllegalStateException("The letter was sent but could not be loaded yet."),
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun find(id: String): Letter? =
        _letters.value.firstOrNull { it.id == id }

    override fun clear() {
        _letters.value = emptyList()
        _error.value = null
    }

    private suspend fun fetchContents(
        ids: List<String>,
        token: String,
    ): Map<String, String> {
        val filter = ids.joinToString(",")
        val text = api.get(
            "/rest/v1/letter_contents?select=letter_id,message&letter_id=in.($filter)",
            token,
        )
        return MailventureJson.decodeFromString<List<LetterContentDto>>(text)
            .associate { it.letterId to it.message }
    }

    private fun lettersPath(userId: String): String =
        "/rest/v1/letters?select=" +
            "id,sender_id,recipient_id,origin_city_id,destination_city_id," +
            "transport,personality,adventure_level,journey_start,journey_end," +
            "created_at,is_read," +
            "sender:profiles!letters_sender_id_fkey(handle,display_name)," +
            "recipient:profiles!letters_recipient_id_fkey(handle,display_name)" +
            "&or=(sender_id.eq.$userId,recipient_id.eq.$userId)" +
            "&order=created_at.desc&limit=200"

    private fun LetterDto.toLetter(
        currentUserId: String,
        message: String?,
    ): Letter {
        val outbox = senderId == currentUserId
        return Letter(
            id = id,
            recipientName = recipient?.displayName ?: recipient?.handle ?: "Someone",
            message = message,
            origin = Cities.byId(originCityId) ?: Cities.london,
            destination = Cities.byId(destinationCityId) ?: Cities.london,
            transport = enumOrDefault(transport, Transport.TRAIN),
            personality = enumOrDefault(personality, Personality.REGULAR),
            adventureLevel = enumOrDefault(adventureLevel, AdventureLevel.CURIOUS),
            createdAtEpochMillis = parseInstant(createdAt),
            journeyStartEpochMillis = parseInstant(journeyStart),
            journeyEndEpochMillis = parseInstant(journeyEnd),
            senderId = senderId,
            recipientId = recipientId,
            senderName = sender?.displayName ?: sender?.handle ?: "Someone",
            recipientHandle = recipient?.handle ?: "",
            box = if (outbox) LetterBox.OUTBOX else LetterBox.INBOX,
            isRead = isRead,
            contentAvailable = message != null,
        )
    }

    private fun parseInstant(value: String): Long =
        runCatching { Instant.parse(value).toEpochMilliseconds() }.getOrDefault(0L)

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(default)
}
