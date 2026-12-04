package com.mailventure.app.data

import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.Letter
import com.mailventure.app.model.LetterBox
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport

/**
 * Sample journeys used by the first milestone so the map, letter list and home
 * screen feel alive before persistent user letters are introduced.
 */
object SampleData {

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun letters(now: Long): List<Letter> = listOf(
        Letter(
            id = "sample-amelia",
            recipientName = "Amelia",
            message = "I found a little bookshop by the river and thought of you. " +
                "Keep this letter somewhere the sun can reach it.",
            origin = Cities.london,
            destination = Cities.tokyo,
            transport = Transport.BOAT,
            personality = Personality.DAYDREAMER,
            adventureLevel = AdventureLevel.WILD,
            createdAtEpochMillis = now - 3L * DAY_MILLIS,
            journeyStartEpochMillis = now - 2L * DAY_MILLIS,
            journeyEndEpochMillis = now + 4L * DAY_MILLIS,
            senderName = "Amelia",
            box = LetterBox.INBOX,
        ),
        Letter(
            id = "sample-noah",
            recipientName = "Noah",
            message = "The city is louder than I remembered, but your voice is still " +
                "the quietest thing I know. Write back when the mood finds you.",
            origin = Cities.paris,
            destination = Cities.marrakech,
            transport = Transport.TRAIN,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CURIOUS,
            createdAtEpochMillis = now - 2L * DAY_MILLIS,
            journeyStartEpochMillis = now - DAY_MILLIS,
            journeyEndEpochMillis = now + DAY_MILLIS + 6L * 60L * 60L * 1000L,
            senderName = "Noah",
            box = LetterBox.INBOX,
        ),
        Letter(
            id = "sample-sofia",
            recipientName = "Sofia",
            message = "I packed light and left the window open. If the northern lights " +
                "appear, I will pretend you are watching them with me.",
            origin = Cities.newYork,
            destination = Cities.reykjavik,
            transport = Transport.AIRPLANE,
            personality = Personality.RUSHER,
            adventureLevel = AdventureLevel.CALM,
            createdAtEpochMillis = now - 4L * DAY_MILLIS,
            journeyStartEpochMillis = now - 4L * DAY_MILLIS,
            journeyEndEpochMillis = now - 3L * DAY_MILLIS - 20L * 60L * 60L * 1000L,
        ),
        Letter(
            id = "sample-leo",
            recipientName = "Leo",
            message = "Every market here smells of spices and stories. I am bringing one " +
                "of each home, though the story may arrive first.",
            origin = Cities.cairo,
            destination = Cities.capeTown,
            transport = Transport.BOAT,
            personality = Personality.CHATTERBOX,
            adventureLevel = AdventureLevel.CURIOUS,
            createdAtEpochMillis = now - 12L * DAY_MILLIS,
            journeyStartEpochMillis = now - 11L * DAY_MILLIS,
            journeyEndEpochMillis = now - 9L * DAY_MILLIS,
        ),
    )
}
