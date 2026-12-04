package com.mailventure.app

import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.City
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JourneyMathTest {

    private val london = City("london", "London", "United Kingdom", 51.5074, -0.1278)
    private val paris = City("paris", "Paris", "France", 48.8566, 2.3522)
    private val tokyo = City("tokyo", "Tokyo", "Japan", 35.6762, 139.6503)

    @Test
    fun distanceBetweenLondonAndParisIsAbout344Kilometres() {
        val distance = JourneyMath.distanceKm(london, paris)
        assertTrue(
            distance in 330.0..360.0,
            "Expected roughly 344 km, but was $distance",
        )
    }

    @Test
    fun distanceToItselfIsZero() {
        assertEquals(0.0, JourneyMath.distanceKm(london, london), 0.0001)
    }

    @Test
    fun rusherArrivesSoonerThanDaydreamer() {
        val rusher = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = tokyo,
            transport = Transport.TRAIN,
            personality = Personality.RUSHER,
            adventureLevel = AdventureLevel.CURIOUS,
        )
        val daydreamer = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = tokyo,
            transport = Transport.TRAIN,
            personality = Personality.DAYDREAMER,
            adventureLevel = AdventureLevel.CURIOUS,
        )
        assertTrue(rusher < daydreamer, "Rusher should be faster than the Daydreamer")
    }

    @Test
    fun wildAdventureTakesLongerThanCalm() {
        val calm = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = paris,
            transport = Transport.BICYCLE,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CALM,
        )
        val wild = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = paris,
            transport = Transport.BICYCLE,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.WILD,
        )
        assertTrue(wild > calm, "A wild journey should leave room for detours")
    }

    @Test
    fun airplaneIsFasterThanBoat() {
        val airplane = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = paris,
            transport = Transport.AIRPLANE,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CURIOUS,
        )
        val boat = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = paris,
            transport = Transport.BOAT,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CURIOUS,
        )
        assertTrue(airplane < boat, "The airplane should arrive before the boat")
    }

    @Test
    fun durationIsAlwaysWithinSensibleBounds() {
        val sameCity = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = london,
            transport = Transport.WALKING,
            personality = Personality.RUSHER,
            adventureLevel = AdventureLevel.CALM,
        )
        val longJourney = JourneyMath.estimatedDurationMillis(
            origin = london,
            destination = tokyo,
            transport = Transport.WALKING,
            personality = Personality.DAYDREAMER,
            adventureLevel = AdventureLevel.WILD,
        )
        assertTrue(sameCity >= 30L * 60L * 1000L)
        assertTrue(longJourney <= 30L * 24L * 60L * 60L * 1000L)
    }
}
