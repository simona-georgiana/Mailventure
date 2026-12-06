package com.mailventure.app.data.remote

import com.mailventure.app.data.Cities
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.data.auth.AuthRepository
import com.mailventure.app.domain.JourneyEventGenerator
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.JourneyEventType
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
import kotlinx.serialization.json.encodeToJsonElement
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

    /**
     * When a sync fails we pause retries for a short while, so a missing
     * migration or offline device does not cause a request storm.
     */
    private var eventsSyncRetryAt: Long = 0L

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

            val letterIds = rows.map { it.id }
            var eventsByLetter = try {
                fetchEvents(letterIds, token)
                    .groupBy { it.letterId }
                    .mapValues { (_, events) -> events.map { it.toEvent() } }
            } catch (e: Exception) {
                // The events table may not be deployed yet, or the network may
                // be flaky. Letters must still load; the diary falls back to the
                // deterministic local copy until the server copy is available.
                emptyMap()
            }

            // Write the deterministic diary once per letter. Both participants
            // may generate the same list; the server keeps the first copy and
            // ignores duplicates, so sender and recipient always agree.
            val generated = rows.mapNotNull { row ->
                val letter = row.toLetter(
                    currentUserId = userId,
                    message = contents[row.id],
                    events = eventsByLetter[row.id].orEmpty(),
                )
                if (letter.events.isNotEmpty()) return@mapNotNull null
                val events = JourneyEventGenerator.generateFor(letter)
                if (events.isEmpty()) return@mapNotNull null
                letter.id to events
            }
            val generatedByLetter = generated.toMap()
            val rowsById = rows.associateBy { it.id }
            val nowForSync = currentTimeMillis()
            val syncedIds = if (nowForSync >= eventsSyncRetryAt) {
                generated.mapNotNull { (id, events) ->
                    // Only the sender writes. The recipient reads the same rows
                    // and keeps a deterministic local fallback until they exist.
                    if (rowsById[id]?.senderId != userId) return@mapNotNull null
                    if (syncEvents(id, events, token)) {
                        eventsSyncRetryAt = 0L
                        id
                    } else {
                        eventsSyncRetryAt = nowForSync + EVENTS_SYNC_COOLDOWN_MILLIS
                        null
                    }
                }
            } else {
                emptyList()
            }
            if (syncedIds.isNotEmpty()) {
                val refreshed = try {
                    fetchEvents(syncedIds, token)
                        .groupBy { it.letterId }
                        .mapValues { (_, events) -> events.map { it.toEvent() } }
                } catch (e: Exception) {
                    emptyMap()
                }
                eventsByLetter = eventsByLetter + refreshed
            }

            _letters.value = rows.map { row ->
                row.toLetter(
                    currentUserId = userId,
                    message = contents[row.id],
                    events = eventsByLetter[row.id]
                        ?: generatedByLetter[row.id].orEmpty(),
                )
            }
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

    private suspend fun fetchEvents(
        ids: List<String>,
        token: String,
    ): List<JourneyEventDto> {
        if (ids.isEmpty()) return emptyList()
        return ids.chunked(80).flatMap { chunk ->
            val filter = chunk.joinToString(",")
            val text = api.get(
                "/rest/v1/journey_events?select=" +
                    "letter_id,event_key,sequence,event_type,title,narrative," +
                    "place_name,country,latitude,longitude,progress,event_at" +
                    "&letter_id=in.($filter)&order=letter_id.asc,sequence.asc",
                token,
            )
            MailventureJson.decodeFromString<List<JourneyEventDto>>(text)
        }
    }

    /**
     * Persists the generated diary through the server function, which checks
     * membership and owns the event clock. Retries are safe because the server
     * ignores keys it has already stored.
     */
    private suspend fun syncEvents(
        letterId: String,
        events: List<JourneyEvent>,
        token: String,
    ): Boolean {
        return try {
            val payload = events.map { event ->
                JourneyEventPayload(
                    eventKey = event.key,
                    sequence = event.sequence,
                    eventType = event.type.name,
                    title = event.title,
                    narrative = event.narrative,
                    placeName = event.placeName,
                    country = event.country,
                    latitude = event.latitude,
                    longitude = event.longitude,
                    progress = event.progress.toDouble(),
                )
            }
            val body = buildJsonObject {
                put("p_letter_id", letterId)
                put("p_events", MailventureJson.encodeToJsonElement(payload))
            }.toString()
            api.rpc("sync_journey_events", token, body)
            true
        } catch (e: Exception) {
            // Events are an enhancement; a failed sync must never hide letters.
            false
        }
    }

    private fun JourneyEventDto.toEvent() = JourneyEvent(
        key = eventKey,
        sequence = sequence,
        type = JourneyEventType.fromWireName(eventType),
        title = title,
        narrative = narrative,
        placeName = placeName,
        country = country,
        latitude = latitude,
        longitude = longitude,
        progress = progress.toFloat().coerceIn(0f, 1f),
        eventAtEpochMillis = parseInstant(eventAt),
    )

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
        events: List<JourneyEvent> = emptyList(),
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
            events = events,
        )
    }

    private fun parseInstant(value: String): Long =
        runCatching { Instant.parse(value).toEpochMilliseconds() }.getOrDefault(0L)

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(default)

    private companion object {
        const val EVENTS_SYNC_COOLDOWN_MILLIS = 2L * 60L * 1000L
    }
}
