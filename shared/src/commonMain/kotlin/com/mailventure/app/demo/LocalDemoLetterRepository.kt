package com.mailventure.app.demo

import com.mailventure.app.data.Cities
import com.mailventure.app.data.LetterRepository
import com.mailventure.app.domain.JourneyEventGenerator
import com.mailventure.app.domain.JourneyMath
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
import kotlin.random.Random

/**
 * Fast demo timing.
 *
 * Real production journeys are clamped by the server to 30 minutes - 30 days.
 * The local demo keeps the same story and map but compresses the clock into the
 * 90-150 second showcase window. The distance only decides where inside that
 * window a route lands, so a short hop arrives quickly and a long haul takes
 * the full two and a half minutes.
 */
object DemoJourney {
    const val MIN_DURATION_MILLIS: Long = 90_000L
    const val MAX_DURATION_MILLIS: Long = 150_000L

    private const val LONG_HAUL_KM = 15_000.0

    fun durationMillis(originId: String, destinationId: String): Long {
        val origin = Cities.byId(originId) ?: return MIN_DURATION_MILLIS
        val destination = Cities.byId(destinationId) ?: return MIN_DURATION_MILLIS
        val distance = JourneyMath.distanceKm(origin, destination)
        val fraction = (distance / LONG_HAUL_KM).coerceIn(0.0, 1.0)
        return MIN_DURATION_MILLIS +
            ((MAX_DURATION_MILLIS - MIN_DURATION_MILLIS) * fraction).toLong()
    }
}

/**
 * A self-contained Ada <-> Sam demo.
 *
 * One device stores the letters and both travellers read the same records from
 * opposite sides. The recipient's words stay hidden until the journey ends,
 * mirroring the production rule, but everything runs locally: no Supabase
 * project, account, API key or network connection is involved.
 */
class LocalDemoLetterRepository(
    private val session: DemoSession,
    private val storage: DemoLetterStorage = DemoStore("-demo"),
    private val now: () -> Long = ::currentTimeMillis,
) : LetterRepository {

    private var records: List<DemoLetterRecord> = storage.load()

    private val _letters = MutableStateFlow<List<Letter>>(emptyList())
    override val letters: StateFlow<List<Letter>> = _letters.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    init {
        rebuild()
    }

    override suspend fun refresh() {
        rebuild()
    }

    override suspend fun send(draft: LetterDraft): Result<Letter> {
        val account = session.account.value
            ?: return Result.failure(IllegalStateException("Choose Ada or Sam first."))
        if (draft.message.isBlank()) {
            return Result.failure(IllegalStateException("Write a message first."))
        }
        if (draft.origin.id == draft.destination.id) {
            return Result.failure(IllegalStateException("Choose two different cities."))
        }
        val handle = draft.recipientHandle
            ?: return Result.failure(IllegalStateException("Choose the other traveller."))
        val recipient = DemoAccounts.byHandle(handle)
            ?: return Result.failure(
                IllegalStateException("The fast demo delivers between Ada and Sam."),
            )
        if (recipient.id == account.id) {
            return Result.failure(IllegalStateException("Choose the other traveller."))
        }

        val timestamp = now()
        val duration = DemoJourney.durationMillis(draft.origin.id, draft.destination.id)
        val record = DemoLetterRecord(
            id = "demo-$timestamp-${Random.nextInt(1000, 10_000)}",
            senderId = account.id,
            recipientId = recipient.id,
            message = draft.message.trim(),
            originId = draft.origin.id,
            destinationId = draft.destination.id,
            transport = draft.transport.name,
            personality = draft.personality.name,
            adventureLevel = draft.adventureLevel.name,
            createdAtEpochMillis = timestamp,
            journeyStartEpochMillis = timestamp,
            journeyEndEpochMillis = timestamp + duration,
        )
        records = records + record
        storage.save(records)
        _error.value = null
        rebuild()

        val created = _letters.value.firstOrNull { it.id == record.id }
            ?: return Result.failure(
                IllegalStateException("The letter was created but could not be shown."),
            )
        return Result.success(created)
    }

    override fun find(id: String): Letter? =
        _letters.value.firstOrNull { it.id == id }

    /**
     * Hides the current traveller's view without deleting the shared demo
     * letters. Signing back in restores them through [refresh].
     */
    override fun clear() {
        _letters.value = emptyList()
    }

    /** Wipes both travellers' local demo letters. */
    fun reset() {
        records = emptyList()
        storage.clear()
        _error.value = null
        rebuild()
    }

    private fun rebuild() {
        val account = session.account.value
        if (account == null) {
            _letters.value = emptyList()
            return
        }
        val timestamp = now()
        _letters.value = records
            .filter { it.senderId == account.id || it.recipientId == account.id }
            .mapNotNull { toLetter(it, account, timestamp) }
            .sortedByDescending { it.createdAtEpochMillis }
    }

    private fun toLetter(
        record: DemoLetterRecord,
        account: DemoAccount,
        timestamp: Long,
    ): Letter? {
        val sender = DemoAccounts.byId(record.senderId) ?: return null
        val recipient = DemoAccounts.byId(record.recipientId) ?: return null
        val box = if (record.senderId == account.id) LetterBox.OUTBOX else LetterBox.INBOX
        val delivered = timestamp >= record.journeyEndEpochMillis
        val visibleMessage = when {
            box == LetterBox.OUTBOX -> record.message
            delivered -> record.message
            else -> null
        }
        val base = Letter(
            id = record.id,
            recipientName = recipient.displayName,
            message = visibleMessage,
            origin = Cities.byId(record.originId) ?: Cities.london,
            destination = Cities.byId(record.destinationId) ?: Cities.london,
            transport = transportOf(record.transport),
            personality = personalityOf(record.personality),
            adventureLevel = adventureOf(record.adventureLevel),
            createdAtEpochMillis = record.createdAtEpochMillis,
            journeyStartEpochMillis = record.journeyStartEpochMillis,
            journeyEndEpochMillis = record.journeyEndEpochMillis,
            senderId = record.senderId,
            recipientId = record.recipientId,
            senderName = sender.displayName,
            recipientHandle = recipient.handle,
            box = box,
            isRead = record.isRead,
            contentAvailable = visibleMessage != null,
        )
        return base.copy(events = JourneyEventGenerator.generateFor(base))
    }

    private fun transportOf(value: String): Transport =
        runCatching { Transport.valueOf(value) }.getOrDefault(Transport.TRAIN)

    private fun personalityOf(value: String): Personality =
        runCatching { Personality.valueOf(value) }.getOrDefault(Personality.REGULAR)

    private fun adventureOf(value: String): AdventureLevel =
        runCatching { AdventureLevel.valueOf(value) }.getOrDefault(AdventureLevel.CURIOUS)
}
