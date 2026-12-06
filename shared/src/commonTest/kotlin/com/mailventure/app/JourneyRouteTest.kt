package com.mailventure.app

import com.mailventure.app.data.Cities
import com.mailventure.app.domain.JourneyMath
import com.mailventure.app.domain.RoutePlanner
import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JourneyRouteTest {

    @Test
    fun trainRoutePassesThroughIntermediatePlaces() {
        val route = RoutePlanner.plan(Cities.madrid, Cities.london, Transport.TRAIN)

        assertTrue(route.points.size > 4, "The route must be a sampled polyline")
        assertTrue(route.waypoints.isNotEmpty(), "A train journey should visit places")
        assertTrue(
            route.distanceKm > JourneyMath.distanceKm(Cities.madrid, Cities.london),
            "A route through towns is longer than the direct distance",
        )

        val first = route.points.first()
        val last = route.points.last()
        assertEquals(Cities.madrid.latitude, first.latitude, 0.2)
        assertEquals(Cities.madrid.longitude, first.longitude, 0.2)
        assertEquals(Cities.london.latitude, last.latitude, 0.2)
        assertEquals(Cities.london.longitude, last.longitude, 0.2)

        var previous = -1f
        route.waypoints.forEach { waypoint ->
            assertTrue(waypoint.progress in 0f..1f)
            assertTrue(waypoint.progress > previous, "Waypoints must stay in travel order")
            previous = waypoint.progress
        }
    }

    @Test
    fun positionAndSplitFollowTheRoute() {
        val route = RoutePlanner.plan(Cities.madrid, Cities.london, Transport.CAR)

        assertEquals(route.points.first(), route.positionAt(0f))
        assertEquals(route.points.last(), route.positionAt(1f))

        val half = route.positionAt(0.5f)
        assertTrue(half.latitude in 35.0..55.0)
        assertTrue(half.longitude in -20.0..10.0)

        val (travelled, remaining) = route.splitAt(0.5f)
        assertEquals(travelled.last(), remaining.first())
        assertTrue(travelled.size >= 2)
        assertTrue(remaining.size >= 2)
        assertEquals(route.points.first(), travelled.first())
        assertEquals(route.points.last(), remaining.last())
    }

    @Test
    fun airplaneUsesADirectGreatCircle() {
        val route = RoutePlanner.plan(Cities.madrid, Cities.london, Transport.AIRPLANE)
        assertTrue(route.waypoints.isEmpty(), "An airplane should not stop in every town")
        assertTrue(route.points.size > 2)
    }

    @Test
    fun antimeridianRoutesStayContinuous() {
        val route = RoutePlanner.plan(Cities.tokyo, Cities.sanFrancisco, Transport.AIRPLANE)
        for (index in 1 until route.points.size) {
            val delta = abs(route.points[index].longitude - route.points[index - 1].longitude)
            assertTrue(delta <= 180.0, "The route jumped across the seam at $index")
        }
        assertTrue(
            route.points.any { it.longitude > 180.0 || it.longitude < -180.0 },
            "A transpacific route should be unwrapped",
        )
    }

    @Test
    fun everyTransportProducesAUsableRoute() {
        Transport.entries.forEach { transport ->
            val route = RoutePlanner.plan(Cities.lisbon, Cities.athens, transport)
            assertTrue(route.points.size >= 2, "$transport should produce a route")
            assertTrue(route.distanceKm > 0.0)
            val (travelled, remaining) = route.splitAt(0.25f)
            assertEquals(travelled.last(), remaining.first())
        }
    }

    @Test
    fun fittedCameraKeepsBothEndsVisible() {
        val route = RoutePlanner.plan(Cities.madrid, Cities.london, Transport.TRAIN)
        val viewport = androidx.compose.ui.geometry.Size(1080f, 1017f)
        val points = route.points.map { point ->
            androidx.compose.ui.geometry.Offset(
                x = ((point.longitude + 180.0) / 360.0 * viewport.width).toFloat(),
                y = ((90.0 - point.latitude) / 180.0 * viewport.height).toFloat(),
            )
        }
        val camera = com.mailventure.app.ui.map.MapCamera.fitBounds(
            points = points,
            viewport = viewport,
            paddingPx = 100f,
        )
        val start = camera.worldToScreen(points.first(), viewport)
        val end = camera.worldToScreen(points.last(), viewport)

        assertTrue(start.x in 0f..viewport.width, "Origin x is outside the map: $start")
        assertTrue(start.y in 0f..viewport.height, "Origin y is outside the map: $start")
        assertTrue(end.x in 0f..viewport.width, "Destination x is outside the map: $end")
        assertTrue(end.y in 0f..viewport.height, "Destination y is outside the map: $end")
    }

    @Test
    fun frameSampledProgressMovesTheMessengerSmoothlyAlongTheRoute() {
        val start = 1_700_000_000_000L
        val end = start + 12L * 60L * 60L * 1000L
        val letter = Letter(
            id = "motion-letter",
            recipientName = "Sam",
            message = "Hello",
            origin = Cities.madrid,
            destination = Cities.london,
            transport = Transport.TRAIN,
            personality = Personality.REGULAR,
            adventureLevel = AdventureLevel.CURIOUS,
            createdAtEpochMillis = start,
            journeyStartEpochMillis = start,
            journeyEndEpochMillis = end,
        )
        val route = RoutePlanner.plan(letter.origin, letter.destination, letter.transport)

        // Mimic the frame-driven map clock: sample the wall clock many times
        // inside the journey and check that the marker takes small, continuous
        // steps along the real polyline rather than jumping between ticks.
        val frames = 600
        var previous = route.positionAt(letter.progressAt(start))
        var previousProgress = letter.progressAt(start)
        var longestStepKm = 0.0
        for (frame in 1..frames) {
            val now = start + (end - start) * frame / frames
            val progress = letter.progressAt(now)
            assertTrue(progress in 0f..1f, "Progress escaped the journey: $progress")
            assertTrue(
                progress >= previousProgress,
                "Progress went backwards: $previousProgress -> $progress",
            )
            val position = route.positionAt(progress)
            val stepKm = JourneyMath.distanceKm(
                previous.latitude,
                previous.longitude,
                position.latitude,
                position.longitude,
            )
            if (stepKm > longestStepKm) longestStepKm = stepKm
            previous = position
            previousProgress = progress
        }

        assertEquals(1f, letter.progressAt(end))
        assertEquals(route.points.first(), route.positionAt(0f))
        assertEquals(route.points.last(), route.positionAt(1f))
        assertTrue(
            longestStepKm < 25.0,
            "Frames should be short, smooth steps along the route: $longestStepKm km",
        )
    }

    @Test
    fun generatedPlacesFitTheEventServerLimits() {
        com.mailventure.app.data.JourneyPlaces.all.forEach { place ->
            assertTrue(place.name.length in 1..80, "Place name is too long: ${place.name}")
            assertTrue(place.country.length in 1..80, "Country is too long: ${place.country}")
            assertTrue(place.latitude in -90.0..90.0)
            assertTrue(place.longitude in -180.0..180.0)
        }
    }
}
