package com.mailventure.app

import com.mailventure.app.data.profile.ProfileRepository
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Profile
import com.mailventure.app.model.Transport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileAndDeliveryTest {

    private val london = City("london", "London", "United Kingdom", 51.5074, -0.1278)
    private val paris = City("paris", "Paris", "France", 48.8566, 2.3522)

    @Test
    fun buildsInitialsFromDisplayName() {
        assertEquals("AM", Profile("1", "amelia", "Amelia March").initials)
        assertEquals("L", Profile("1", "leo", "Leo").initials)
        assertEquals("A", Profile("1", "amelia", "   ").initials)
    }

    @Test
    fun validatesHandles() {
        assertNull(ProfileRepository.validateHandle("amelia_writes"))
        assertNull(ProfileRepository.validateHandle("leo2026"))
        assertEquals(
            "Handle must be between 3 and 20 characters.",
            ProfileRepository.validateHandle("ab"),
        )
        assertEquals(
            "Use lowercase letters, numbers and underscores only.",
            ProfileRepository.validateHandle("Amelia!"),
        )
    }

    @Test
    fun aSealedInboxLetterHasNoContent() {
        val letter = letter(
            box = LetterBox.INBOX,
            message = null,
            end = 2_000L,
        )
        assertFalse(letter.contentAvailable)
        assertNull(letter.message)
    }

    @Test
    fun anOutboxLetterKeepsItsContent() {
        val letter = letter(
            box = LetterBox.OUTBOX,
            message = "The words I wrote.",
            end = 2_000L,
        )
        assertTrue(letter.contentAvailable)
        assertEquals("The words I wrote.", letter.message)
    }

    @Test
    fun contentAvailabilityFollowsTheJourney() {
        val letter = letter(box = LetterBox.INBOX, message = null, end = 2_000L)
        assertFalse(letter.isDeliveredAt(1_500L))
        assertTrue(letter.isDeliveredAt(2_500L))
    }

    private fun letter(
        box: LetterBox,
        message: String?,
        end: Long,
    ) = Letter(
        id = "test-letter",
        recipientName = "You",
        message = message,
        origin = london,
        destination = paris,
        transport = Transport.TRAIN,
        personality = Personality.REGULAR,
        adventureLevel = AdventureLevel.CURIOUS,
        createdAtEpochMillis = 1_000L,
        journeyStartEpochMillis = 1_000L,
        journeyEndEpochMillis = end,
        senderName = "Amelia",
        box = box,
    )
}
