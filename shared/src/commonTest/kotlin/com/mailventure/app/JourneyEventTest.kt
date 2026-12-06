package com.mailventure.app

import com.mailventure.app.data.Cities
import com.mailventure.app.domain.JourneyEventGenerator
import com.mailventure.app.domain.RoutePlanner
import com.mailventure.app.domain.countUnreadUpdates
import com.mailventure.app.domain.formatUpdateHeadline
import com.mailventure.app.domain.journeyUpdates
import com.mailventure.app.domain.sortedDiaryEvents
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.JourneyEventType
import com.mailventure.app.model.JourneyUpdate
import com.mailventure.app.util.formatRelativeTime
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JourneyEventTest {

    private fun letter(
        id: String = "letter-1",
        transport: Transport = Transport.TRAIN,
        personality: Personality = Personality.DAYDREAMER,
        adventureLevel: AdventureLevel = AdventureLevel.CURIOUS,
        start: Long = 1_700_000_000_000L,
        end: Long = 1_700_000_000_000L + 12L * 60L * 60L * 1000L,
    ) = Letter(
        id = id,
        recipientName = "Sam",
        message = "Hello",
        origin = Cities.madrid,
        destination = Cities.london,
        transport = transport,
        personality = personality,
        adventureLevel = adventureLevel,
        createdAtEpochMillis = start,
        journeyStartEpochMillis = start,
        journeyEndEpochMillis = end,
        senderName = "Ada",
        box = LetterBox.OUTBOX,
    )

    @Test
    fun generationIsDeterministic() {
        val first = letter()
        val route = RoutePlanner.plan(first.origin, first.destination, first.transport)

        assertEquals(
            JourneyEventGenerator.generate(first, route),
            JourneyEventGenerator.generate(first, route),
        )
    }

    @Test
    fun everyEventSitsInsideTheJourneyAndStaysOrdered() {
        val subject = letter()
        val events = JourneyEventGenerator.generateFor(subject)

        assertTrue(events.size >= 4, "A diary should have a beginning, middle and end")
        assertEquals(events.map { it.sequence }, events.indices.toList())
        assertEquals(0f, events.first().progress)
        assertEquals(1f, events.last().progress)
        assertEquals(JourneyEventType.DEPARTURE, events.first().type)
        assertEquals(JourneyEventType.ARRIVAL, events.last().type)

        events.forEach { event ->
            assertTrue(event.progress in 0f..1f)
            assertTrue(event.eventAtEpochMillis in subject.journeyStartEpochMillis..subject.journeyEndEpochMillis)
            assertTrue(event.narrative.isNotBlank())
            assertTrue(event.title.isNotBlank())
            assertTrue(event.placeName.isNotBlank())
            assertTrue(event.latitude in -90.0..90.0)
            assertTrue(event.longitude in -180.0..180.0)
        }

        val progresses = events.map { it.progress }
        assertEquals(progresses.sorted(), progresses, "The diary must be chronological")
    }

    @Test
    fun senderAndRecipientReadTheSameDiary() {
        val senderCopy = letter()
        val recipientCopy = senderCopy.copy(box = LetterBox.INBOX, senderName = "Ada")

        assertEquals(
            JourneyEventGenerator.generateFor(senderCopy),
            JourneyEventGenerator.generateFor(recipientCopy),
        )
    }

    @Test
    fun personalityAndAdventureShapeTheStory() {
        val calm = JourneyEventGenerator.generateFor(
            letter(id = "same", personality = Personality.RUSHER, adventureLevel = AdventureLevel.CALM),
        )
        val wild = JourneyEventGenerator.generateFor(
            letter(id = "same", personality = Personality.CHATTERBOX, adventureLevel = AdventureLevel.WILD),
        )

        assertTrue(
            wild.size >= calm.size,
            "A wild, chatty journey should not have fewer moments than a calm one",
        )
    }

    @Test
    fun travelUpdatesOnlyIncludeKnownMomentsNewestFirst() {
        val subject = letter()
        val events = JourneyEventGenerator.generateFor(subject)
        val middle = events[events.size / 2]
        val withEvents = subject.copy(events = events)

        val updates = journeyUpdates(listOf(withEvents), middle.eventAtEpochMillis)
        assertTrue(updates.isNotEmpty())
        assertTrue(updates.all { it.event.eventAtEpochMillis <= middle.eventAtEpochMillis })
        assertEquals(
            updates.map { it.event.eventAtEpochMillis }.sortedDescending(),
            updates.map { it.event.eventAtEpochMillis },
        )
    }

    @Test
    fun mediumJourneyIncludesRestBreakStopsBordersAndChronologicalTimestamps() {
        val subject = letter(
            id = "coverage-madrid-london",
            transport = Transport.TRAIN,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CALM,
        )
        val events = JourneyEventGenerator.generateFor(subject)
        val types = events.map { it.type }

        assertEquals(JourneyEventType.DEPARTURE, events.first().type)
        assertEquals(JourneyEventType.ARRIVAL, events.last().type)
        assertTrue(types.contains(JourneyEventType.REST), "Medium journey should include a rest break")
        assertTrue(types.count { it == JourneyEventType.CITY_STOP } >= 2, "Expected at least 2 city stops")
        assertTrue(types.contains(JourneyEventType.BORDER), "International route should include border crossings")
        assertTrue(types.contains(JourneyEventType.APPROACH), "Journey should include approach")

        // Keys must be unique and timestamps non-decreasing inside the window.
        assertEquals(events.size, events.map { it.key }.toSet().size)
        val times = events.map { it.eventAtEpochMillis }
        assertEquals(times.sorted(), times)
    }

    @Test
    fun longJourneyIncludesTwoRestBreaksAndWireParsesRest() {
        assertEquals(JourneyEventType.REST, JourneyEventType.fromWireName("REST"))
        val subject = letter(id = "long-haul").copy(
            origin = Cities.london,
            destination = Cities.newYork,
            transport = Transport.AIRPLANE,
        )
        val events = JourneyEventGenerator.generateFor(subject)
        assertTrue(
            events.count { it.type == JourneyEventType.REST } >= 2,
            "Long intercontinental journey should include at least two rest breaks",
        )
    }

    @Test
    fun updateHeadlinesAreLetterCentricForOutboxAndInbox() {
        val outbox = letter(id = "outbox-1")
        val inbox = outbox.copy(box = LetterBox.INBOX, senderName = "Ada")
        val stopEvent = JourneyEvent(
            key = "stop-0",
            sequence = 1,
            type = JourneyEventType.CITY_STOP,
            title = "A stop in Paris",
            narrative = "Stopped in Paris.",
            placeName = "Paris",
            country = "France",
            latitude = 48.8566,
            longitude = 2.3522,
            progress = 0.5f,
            eventAtEpochMillis = outbox.journeyStartEpochMillis + 60_000L,
        )
        val borderEvent = stopEvent.copy(
            key = "border-0",
            type = JourneyEventType.BORDER,
            placeName = "France",
            country = "France",
        )
        val arrivalEvent = stopEvent.copy(
            key = "arrival",
            type = JourneyEventType.ARRIVAL,
            placeName = "London",
            country = "United Kingdom",
        )

        assertEquals("Your letter stopped in Paris", formatUpdateHeadline(JourneyUpdate(outbox, stopEvent)))
        assertEquals("Ada's letter stopped in Paris", formatUpdateHeadline(JourneyUpdate(inbox, stopEvent)))
        assertEquals("Your letter crossed into France", formatUpdateHeadline(JourneyUpdate(outbox, borderEvent)))
        assertEquals("Your letter arrived in London", formatUpdateHeadline(JourneyUpdate(outbox, arrivalEvent)))
    }

    @Test
    fun unreadBadgeIgnoresOldHistoryOnFirstRunAndClearsAfterSeen() {
        val now = 1_700_200_000_000L
        val oldTime = now - 3L * 24L * 60L * 60L * 1000L // 3 days ago
        val recentTime = now - 2L * 60L * 60L * 1000L // 2 hours ago
        val subject = letter(id = "badge-test", start = oldTime, end = now)
        val oldEvent = JourneyEvent(
            key = "old",
            sequence = 0,
            type = JourneyEventType.DEPARTURE,
            title = "Departed",
            narrative = "Left.",
            placeName = "Madrid",
            country = "Spain",
            latitude = 40.4,
            longitude = -3.7,
            progress = 0f,
            eventAtEpochMillis = oldTime,
        )
        val recentEvent = oldEvent.copy(
            key = "recent",
            sequence = 1,
            type = JourneyEventType.CITY_STOP,
            eventAtEpochMillis = recentTime,
        )
        val updates = listOf(JourneyUpdate(subject, recentEvent), JourneyUpdate(subject, oldEvent))

        // Fresh install (lastSeen = 0): only recent 24h update counts, not 3-day-old history.
        assertEquals(1, countUnreadUpdates(updates, lastSeenEpochMillis = 0L, nowEpochMillis = now))
        // After opening feed (markSeen = now): badge clears to 0.
        assertEquals(0, countUnreadUpdates(updates, lastSeenEpochMillis = now, nowEpochMillis = now))
        // When a newer update arrives after lastSeen: badge counts it.
        val futureNow = now + 10L * 60L * 1000L
        val newerEvent = recentEvent.copy(key = "newer", sequence = 2, eventAtEpochMillis = now + 5L * 60L * 1000L)
        val withNewer = listOf(JourneyUpdate(subject, newerEvent)) + updates
        assertEquals(1, countUnreadUpdates(withNewer, lastSeenEpochMillis = now, nowEpochMillis = futureNow))

        assertEquals("Just now", formatRelativeTime(now - 10_000L, now))
        assertEquals("2h ago", formatRelativeTime(recentTime, now))
    }

    @Test
    fun sortedDiaryEventsOrdersByTimestampThenSequenceAndFiltersFuture() {
        val base = 1_700_000_000_000L
        val e1 = JourneyEvent(
            key = "late-seq-early-time",
            sequence = 5,
            type = JourneyEventType.CITY_STOP,
            title = "First",
            narrative = "First.",
            placeName = "Bordeaux",
            country = "France",
            latitude = 44.8,
            longitude = -0.5,
            progress = 0.2f,
            eventAtEpochMillis = base + 1000L,
        )
        val e2 = e1.copy(key = "early-seq-late-time", sequence = 1, eventAtEpochMillis = base + 2000L)
        val e3 = e1.copy(key = "same-time-seq-2", sequence = 2, eventAtEpochMillis = base + 2000L)
        val future = e1.copy(key = "future", sequence = 6, eventAtEpochMillis = base + 5000L)

        val sorted = sortedDiaryEvents(listOf(future, e3, e2, e1), nowEpochMillis = base + 3000L)
        assertEquals(
            listOf("late-seq-early-time", "early-seq-late-time", "same-time-seq-2"),
            sorted.map { it.key },
        )
    }

    @Test
    fun everyGeneratedEventFitsTheServerLimits() {
        val routes = listOf(
            Cities.madrid to Cities.london,
            Cities.london to Cities.newYork,
            Cities.tokyo to Cities.sanFrancisco,
            Cities.marrakech to Cities.capeTown,
            Cities.reykjavik to Cities.singapore,
            Cities.buenosAires to Cities.sydney,
        )
        routes.forEach { (origin, destination) ->
            Transport.entries.forEach { transport ->
                Personality.entries.forEach { personality ->
                    AdventureLevel.entries.forEach { adventure ->
                        val subject = letter().copy(
                            id = "${origin.id}-${destination.id}-$transport-$personality-$adventure",
                            origin = origin,
                            destination = destination,
                            transport = transport,
                            personality = personality,
                            adventureLevel = adventure,
                        )
                        JourneyEventGenerator.generateFor(subject).forEach { event ->
                            assertTrue(event.title.length in 1..120, "Title: ${event.title}")
                            assertTrue(
                                event.narrative.length in 1..600,
                                "Narrative is ${event.narrative.length} characters: ${event.narrative}",
                            )
                            assertTrue(event.placeName.length in 1..80, "Place: ${event.placeName}")
                            assertTrue(event.country.length in 1..80, "Country: ${event.country}")
                            assertTrue(event.key.length in 1..80)
                            assertTrue(event.sequence in 0..64)
                        }
                    }
                }
            }
        }
    }
}
