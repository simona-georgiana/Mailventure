package com.mailventure.app

import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import com.mailventure.app.util.formatDistance
import com.mailventure.app.util.formatDuration
import com.mailventure.app.util.formatEta
import com.mailventure.app.util.formatProgress
import com.mailventure.app.util.initials
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LetterJourneyTest {

    private val london = City("london", "London", "United Kingdom", 51.5074, -0.1278)
    private val paris = City("paris", "Paris", "France", 48.8566, 2.3522)

    private fun letter(start: Long, end: Long) = Letter(
        id = "test-letter",
        recipientName = "Amelia",
        message = "A letter worth waiting for.",
        origin = london,
        destination = paris,
        transport = Transport.TRAIN,
        personality = Personality.REGULAR,
        adventureLevel = AdventureLevel.CURIOUS,
        createdAtEpochMillis = start,
        journeyStartEpochMillis = start,
        journeyEndEpochMillis = end,
    )

    @Test
    fun progressIsZeroBeforeTheJourneyStarts() {
        val journey = letter(start = 1_000L, end = 2_000L)
        assertEquals(0f, journey.progressAt(500L))
    }

    @Test
    fun progressIsHalfwayAtTheMidpoint() {
        val journey = letter(start = 1_000L, end = 2_000L)
        assertEquals(0.5f, journey.progressAt(1_500L))
    }

    @Test
    fun progressIsOneAfterArrival() {
        val journey = letter(start = 1_000L, end = 2_000L)
        assertEquals(1f, journey.progressAt(5_000L))
        assertTrue(journey.isDeliveredAt(5_000L))
        assertFalse(journey.isDeliveredAt(1_500L))
    }

    @Test
    fun remainingTimeNeverGoesNegative() {
        val journey = letter(start = 1_000L, end = 2_000L)
        assertEquals(500L, journey.remainingMillisAt(1_500L))
        assertEquals(0L, journey.remainingMillisAt(9_000L))
    }

    @Test
    fun formatsJourneyDurations() {
        assertEquals("2d 4h", formatDuration(2L * 24L * 60L * 60L * 1000L + 4L * 60L * 60L * 1000L))
        assertEquals("3h 30m", formatDuration(3L * 60L * 60L * 1000L + 30L * 60L * 1000L))
        assertEquals("45m", formatDuration(45L * 60L * 1000L))
        assertEquals("Arrived", formatEta(0L))
    }

    @Test
    fun formatsProgressAndDistance() {
        assertEquals("50%", formatProgress(0.5f))
        assertEquals("100%", formatProgress(1.5f))
        assertEquals("1,234 km", formatDistance(1234.0))
    }

    @Test
    fun buildsInitialsFromNames() {
        assertEquals("AM", initials("Amelia March"))
        assertEquals("L", initials("Leo"))
        assertEquals("?", initials("   "))
    }
}
