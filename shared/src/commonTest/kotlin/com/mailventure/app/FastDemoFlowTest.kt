package com.mailventure.app

import com.mailventure.app.data.Cities
import com.mailventure.app.demo.DemoAccounts
import com.mailventure.app.demo.DemoJourney
import com.mailventure.app.demo.DemoLetterRecord
import com.mailventure.app.demo.DemoLetterStorage
import com.mailventure.app.demo.DemoSession
import com.mailventure.app.demo.LocalDemoLetterRepository
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.JourneyEventType
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.LetterDraft
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FastDemoFlowTest {

    private class MemoryStore : DemoLetterStorage {
        private var records: List<DemoLetterRecord> = emptyList()
        override fun load(): List<DemoLetterRecord> = records
        override fun save(records: List<DemoLetterRecord>) {
            this.records = records
        }
        override fun clear() {
            records = emptyList()
        }
    }

    private val session = DemoSession()
    private val store = MemoryStore()
    private var clock = 1_000_000L
    private val repository = LocalDemoLetterRepository(
        session = session,
        storage = store,
        now = { clock },
    )

    @Test
    fun completeAdaToSamFlowStaysSealedThenUnseals() = runTest {
        session.signIn(DemoAccounts.sender)
        val sent = repository.send(draft()).getOrThrow()

        assertEquals(LetterBox.OUTBOX, sent.box)
        assertEquals("Sam", sent.recipientName)
        assertEquals("Dear Sam, the letter is on its way.", sent.message)
        assertTrue(sent.contentAvailable)
        assertTrue(sent.events.any { it.type == JourneyEventType.ARRIVAL })

        val duration = sent.journeyEndEpochMillis - sent.journeyStartEpochMillis
        assertTrue(
            duration in DemoJourney.MIN_DURATION_MILLIS..DemoJourney.MAX_DURATION_MILLIS,
            "Fast demo duration should be 90-150 seconds but was $duration ms",
        )

        session.signIn(DemoAccounts.recipient)
        repository.refresh()
        val travelling = repository.letters.value.single()
        assertEquals(LetterBox.INBOX, travelling.box)
        assertEquals("Ada", travelling.senderName)
        assertNull(travelling.message)
        assertFalse(travelling.contentAvailable)
        assertTrue(
            travelling.events.isNotEmpty(),
            "The recipient should still see the journey diary while sealed",
        )

        clock = sent.journeyEndEpochMillis
        repository.refresh()
        val arrived = repository.letters.value.single()
        assertNotNull(arrived.message)
        assertEquals("Dear Sam, the letter is on its way.", arrived.message)
        assertTrue(arrived.contentAvailable)
        assertTrue(arrived.isDeliveredAt(clock))
    }

    @Test
    fun theDemoOnlyDeliversBetweenAdaAndSam() = runTest {
        session.signIn(DemoAccounts.sender)
        val toSelf = repository.send(draft(recipientHandle = DemoAccounts.sender.handle))
        assertTrue(toSelf.isFailure)

        val unknown = repository.send(draft(recipientHandle = "someone_else"))
        assertTrue(unknown.isFailure)
    }

    @Test
    fun resetClearsTheSharedDemoLetters() = runTest {
        session.signIn(DemoAccounts.sender)
        repository.send(draft()).getOrThrow()
        assertEquals(1, repository.letters.value.size)

        repository.reset()
        assertTrue(repository.letters.value.isEmpty())
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun durationUsesTheWholeNinetyToHundredFiftySecondWindow() {
        val short = DemoJourney.durationMillis(Cities.london.id, Cities.paris.id)
        val long = DemoJourney.durationMillis(Cities.london.id, Cities.tokyo.id)

        assertTrue(short in DemoJourney.MIN_DURATION_MILLIS..DemoJourney.MAX_DURATION_MILLIS)
        assertTrue(long in DemoJourney.MIN_DURATION_MILLIS..DemoJourney.MAX_DURATION_MILLIS)
        assertTrue(long >= short, "A long haul should not arrive before a short hop")
    }

    private fun draft(
        recipientHandle: String = DemoAccounts.recipient.handle,
    ) = LetterDraft(
        recipientHandle = recipientHandle,
        recipientName = "Sam",
        message = "Dear Sam, the letter is on its way.",
        origin = Cities.london,
        destination = Cities.paris,
        transport = Transport.TRAIN,
        personality = Personality.REGULAR,
        adventureLevel = AdventureLevel.CURIOUS,
    )
}
