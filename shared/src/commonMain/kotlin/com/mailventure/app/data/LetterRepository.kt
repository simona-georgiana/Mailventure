package com.mailventure.app.data

import com.mailventure.app.domain.JourneyEventGenerator
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.LetterDraft
import com.mailventure.app.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Storage boundary for letters. The remote implementation talks to the backend;
 * the in-memory one keeps the app usable when no backend is configured.
 */
interface LetterRepository {
    val letters: StateFlow<List<Letter>>
    val isRefreshing: StateFlow<Boolean>
    val error: StateFlow<String?>

    /** Reload letters and any content the current user is allowed to read. */
    suspend fun refresh()

    /** Create a new letter. The backend owns the journey timestamps. */
    suspend fun send(draft: LetterDraft): Result<Letter>

    fun find(id: String): Letter?

    fun clear()
}

/**
 * Local-only repository used for previews, tests and the offline demo. It
 * mirrors the server rules closely enough to exercise the UI, but it is not a
 * substitute for the real backend.
 */
class InMemoryLetterRepository(
    initialLetters: List<Letter> = emptyList(),
) : LetterRepository {

    private val state = MutableStateFlow(
        initialLetters.map { letter ->
            if (letter.events.isNotEmpty()) {
                letter
            } else {
                letter.copy(events = JourneyEventGenerator.generateFor(letter))
            }
        },
    )
    private val refreshing = MutableStateFlow(false)

    override val letters: StateFlow<List<Letter>> = state.asStateFlow()
    override val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()
    override val error: StateFlow<String?> = MutableStateFlow<String?>(null).asStateFlow()

    override suspend fun refresh() = Unit

    override suspend fun send(draft: LetterDraft): Result<Letter> {
        val now = currentTimeMillis()
        val duration = JourneyMath.estimatedDurationMillis(
            origin = draft.origin,
            destination = draft.destination,
            transport = draft.transport,
            personality = draft.personality,
            adventureLevel = draft.adventureLevel,
        )
        val letter = Letter(
            id = "local-${now}-${Random.nextInt(1000, 10_000)}",
            recipientName = draft.recipientName,
            message = draft.message,
            origin = draft.origin,
            destination = draft.destination,
            transport = draft.transport,
            personality = draft.personality,
            adventureLevel = draft.adventureLevel,
            createdAtEpochMillis = now,
            journeyStartEpochMillis = now,
            journeyEndEpochMillis = now + duration,
            senderName = "You",
            recipientHandle = draft.recipientHandle.orEmpty(),
            box = LetterBox.OUTBOX,
            contentAvailable = true,
        )
        state.value = state.value + letter.copy(
            events = JourneyEventGenerator.generateFor(letter),
        )
        return Result.success(state.value.last())
    }

    override fun find(id: String): Letter? =
        state.value.firstOrNull { it.id == id }

    override fun clear() {
        state.value = emptyList()
    }
}
