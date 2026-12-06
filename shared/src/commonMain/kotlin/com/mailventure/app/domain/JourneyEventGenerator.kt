package com.mailventure.app.domain

import com.mailventure.app.model.AdventureLevel
import com.mailventure.app.model.JourneyEvent
import com.mailventure.app.model.JourneyEventType
import com.mailventure.app.model.Letter
import com.mailventure.app.model.Personality
import com.mailventure.app.model.Transport

/**
 * Turns a planned route into the letter's journey diary.
 *
 * The generator is deterministic: the same letter and route always produce the
 * same keys, order and words. That is what lets the sender store the events
 * once and the recipient read exactly the same diary.
 *
 * Events are story moments, not changes to the journey clock. In particular,
 * a DELAY event never edits journey_start or journey_end.
 */
object JourneyEventGenerator {

    /** Plans a route for [letter] and builds the complete diary for it. */
    fun generateFor(letter: Letter): List<JourneyEvent> =
        generate(letter, RoutePlanner.plan(letter.origin, letter.destination, letter.transport))

    private data class Draft(
        val key: String,
        val type: JourneyEventType,
        val progress: Float,
        val title: String,
        val narrative: String,
        val placeName: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
    )

    fun generate(letter: Letter, route: JourneyRoute): List<JourneyEvent> {
        if (route.points.size < 2) return emptyList()

        val originPoint = route.points.first()
        val destinationPoint = route.points.last()
        val origin = RoutePlace(
            name = letter.origin.name,
            country = letter.origin.country,
            latitude = originPoint.latitude,
            longitude = originPoint.longitude,
        )
        val destination = RoutePlace(
            name = letter.destination.name,
            country = letter.destination.country,
            latitude = destinationPoint.latitude,
            longitude = destinationPoint.longitude,
        )
        val stops = route.waypoints.take(6)
        val drafts = mutableListOf<Draft>()

        drafts += Draft(
            key = "departure",
            type = JourneyEventType.DEPARTURE,
            progress = 0f,
            title = "The journey begins",
            narrative = departureNarrative(letter),
            placeName = origin.name,
            country = origin.country,
            latitude = origin.latitude,
            longitude = normalizeLongitude(origin.longitude),
        )

        stops.forEachIndexed { index, waypoint ->
            val place = waypoint.place
            val progress = waypoint.progress.coerceIn(0.02f, 0.96f)
            val point = route.positionAt(progress)
            drafts += Draft(
                key = "stop-$index",
                type = JourneyEventType.CITY_STOP,
                progress = progress,
                title = "A stop in ${place.name}",
                narrative = cityStopNarrative(letter, place),
                placeName = place.name,
                country = place.country,
                latitude = point.latitude,
                longitude = normalizeLongitude(point.longitude),
            )

            if (shouldTakeCoffee(letter, index)) {
                val cafeProgress = (progress + 0.008f).coerceIn(0.02f, 0.97f)
                val cafePoint = route.positionAt(cafeProgress)
                drafts += Draft(
                    key = "cafe-$index",
                    type = JourneyEventType.CAFE,
                    progress = cafeProgress,
                    title = "Coffee in ${place.name}",
                    narrative = cafeNarrative(letter, place),
                    placeName = place.name,
                    country = place.country,
                    latitude = cafePoint.latitude,
                    longitude = normalizeLongitude(cafePoint.longitude),
                )
            }

            if (shouldMeetSomeone(letter, index)) {
                val meetingProgress = (progress + 0.014f).coerceIn(0.02f, 0.97f)
                val meetingPoint = route.positionAt(meetingProgress)
                drafts += Draft(
                    key = "meeting-$index",
                    type = JourneyEventType.MEETING,
                    progress = meetingProgress,
                    title = "A friendly face in ${place.name}",
                    narrative = meetingNarrative(letter, place),
                    placeName = place.name,
                    country = place.country,
                    latitude = meetingPoint.latitude,
                    longitude = normalizeLongitude(meetingPoint.longitude),
                )
            }
        }

        val anchors = buildList {
            add(origin)
            addAll(stops.map { it.place })
            add(destination)
        }
        val anchorProgress = buildList {
            add(0f)
            addAll(stops.map { it.progress })
            add(1f)
        }
        anchors.zipWithNext().forEachIndexed { index, (from, to) ->
            if (from.country != to.country) {
                val progress = ((anchorProgress[index] + anchorProgress[index + 1]) / 2f)
                    .coerceIn(0.03f, 0.97f)
                val point = route.positionAt(progress)
                drafts += Draft(
                    key = "border-$index",
                    type = JourneyEventType.BORDER,
                    progress = progress,
                    title = "Crossing into ${to.country}",
                    narrative = borderNarrative(letter, to),
                    placeName = to.country,
                    country = to.country,
                    latitude = point.latitude,
                    longitude = normalizeLongitude(point.longitude),
                )
            }
        }

        // Rest breaks: guaranteed on medium/long journeys (and on longer
        // routes, a second quiet pause further down the road).
        val shouldRest = route.distanceKm >= 150.0 ||
            letter.adventureLevel != AdventureLevel.CALM ||
            letter.personality == Personality.DAYDREAMER
        if (shouldRest) {
            val restProgress = restBreakProgress(letter, stops, index = 0)
            val restPoint = route.positionAt(restProgress)
            val restCountry = countryAtProgress(anchors, anchorProgress, restProgress)
            val restPlace = restPlaceName(letter, stops, restProgress, restCountry)
            drafts += Draft(
                key = "rest-0",
                type = JourneyEventType.REST,
                progress = restProgress,
                title = restTitle(letter, restPlace),
                narrative = restNarrative(letter, restPlace, restCountry),
                placeName = restPlace,
                country = restCountry,
                latitude = restPoint.latitude,
                longitude = normalizeLongitude(restPoint.longitude),
            )
        }
        if (route.distanceKm >= 2500.0) {
            val secondRestProgress = restBreakProgress(letter, stops, index = 1)
            val restPoint = route.positionAt(secondRestProgress)
            val restCountry = countryAtProgress(anchors, anchorProgress, secondRestProgress)
            val restPlace = restPlaceName(letter, stops, secondRestProgress, restCountry)
            drafts += Draft(
                key = "rest-1",
                type = JourneyEventType.REST,
                progress = secondRestProgress,
                title = restTitle(letter, restPlace),
                narrative = restNarrative(letter, restPlace, restCountry),
                placeName = restPlace,
                country = restCountry,
                latitude = restPoint.latitude,
                longitude = normalizeLongitude(restPoint.longitude),
            )
        }

        if (shouldFaceWeather(letter, route.distanceKm)) {
            val progress = (0.35 + roll(letter.id, "weather-progress") * 0.30).toFloat()
            val point = route.positionAt(progress)
            val country = countryAtProgress(anchors, anchorProgress, progress)
            val place = weatherPlace(letter, stops, progress)
            drafts += Draft(
                key = "weather",
                type = JourneyEventType.WEATHER,
                progress = progress,
                title = weatherTitle(letter),
                narrative = weatherNarrative(letter, place, country),
                placeName = place,
                country = country,
                latitude = point.latitude,
                longitude = normalizeLongitude(point.longitude),
            )
        }

        if (shouldBeDelayed(letter)) {
            val progress = (0.20 + roll(letter.id, "delay-progress") * 0.55).toFloat()
            val point = route.positionAt(progress)
            drafts += Draft(
                key = "delay",
                type = JourneyEventType.DELAY,
                progress = progress,
                title = "A small delay",
                narrative = delayNarrative(letter, stops, progress),
                placeName = nearestStopName(stops, progress) ?: "the road",
                country = countryAtProgress(anchors, anchorProgress, progress),
                latitude = point.latitude,
                longitude = normalizeLongitude(point.longitude),
            )
        }

        drafts += Draft(
            key = "approach",
            type = JourneyEventType.APPROACH,
            progress = 0.92f,
            title = "Almost there",
            narrative = approachNarrative(letter),
            placeName = destination.name,
            country = destination.country,
            latitude = destination.latitude,
            longitude = normalizeLongitude(destination.longitude),
        )

        drafts += Draft(
            key = "arrival",
            type = JourneyEventType.ARRIVAL,
            progress = 1f,
            title = "Delivered",
            narrative = arrivalNarrative(letter),
            placeName = destination.name,
            country = destination.country,
            latitude = destination.latitude,
            longitude = normalizeLongitude(destination.longitude),
        )

        val start = letter.journeyStartEpochMillis
        val end = letter.journeyEndEpochMillis
        val duration = (end - start).coerceAtLeast(1L)

        return drafts
            .distinctBy { it.key }
            .sortedWith(
                compareBy<Draft>(
                    { it.progress.coerceIn(0f, 1f) },
                    { typePriority(it.type) },
                    { it.key },
                ),
            )
            .mapIndexed { index, draft ->
                val progress = draft.progress.coerceIn(0f, 1f)
                JourneyEvent(
                    key = draft.key,
                    sequence = index,
                    type = draft.type,
                    title = draft.title,
                    narrative = draft.narrative,
                    placeName = draft.placeName,
                    country = draft.country,
                    latitude = draft.latitude.coerceIn(-90.0, 90.0),
                    longitude = normalizeLongitude(draft.longitude),
                    progress = progress,
                    eventAtEpochMillis = when {
                        progress <= 0f -> start
                        progress >= 1f -> end
                        else -> start + (duration * progress).toLong()
                    },
                )
            }
    }

    private fun typePriority(type: JourneyEventType): Int = when (type) {
        JourneyEventType.DEPARTURE -> 0
        JourneyEventType.CITY_STOP -> 1
        JourneyEventType.CAFE -> 2
        JourneyEventType.REST -> 3
        JourneyEventType.MEETING -> 4
        JourneyEventType.WEATHER -> 5
        JourneyEventType.BORDER -> 6
        JourneyEventType.DELAY -> 7
        JourneyEventType.APPROACH -> 8
        JourneyEventType.ARRIVAL -> 9
    }

    private fun shouldTakeCoffee(letter: Letter, index: Int): Boolean {
        val base = when (letter.personality) {
            Personality.DAYDREAMER -> 0.66
            Personality.CHATTERBOX -> 0.52
            Personality.REGULAR -> 0.28
            Personality.RUSHER -> 0.12
        }
        val threshold = (base * letter.adventureLevel.eventMultiplier)
            .coerceIn(0.05, 0.9)
        return roll(letter.id, "cafe-$index") < threshold
    }

    private fun shouldMeetSomeone(letter: Letter, index: Int): Boolean {
        val base = when (letter.personality) {
            Personality.CHATTERBOX -> 0.60
            Personality.DAYDREAMER -> 0.36
            Personality.REGULAR -> 0.18
            Personality.RUSHER -> 0.07
        }
        val threshold = (base * letter.adventureLevel.eventMultiplier)
            .coerceIn(0.04, 0.85)
        return roll(letter.id, "meeting-$index") < threshold
    }

    private fun shouldFaceWeather(letter: Letter, distanceKm: Double): Boolean {
        if (distanceKm >= 1200.0 && letter.adventureLevel != AdventureLevel.CALM) {
            return true
        }
        val base = when (letter.transport) {
            Transport.BOAT -> 0.80
            Transport.BICYCLE -> 0.45
            Transport.WALKING -> 0.40
            Transport.AIRPLANE -> 0.42
            Transport.CAR -> 0.30
            Transport.TRAIN -> 0.24
        }
        val threshold = (base * letter.adventureLevel.eventMultiplier)
            .coerceIn(0.1, 0.95)
        return roll(letter.id, "weather") < threshold
    }

    private fun shouldBeDelayed(letter: Letter): Boolean {
        val base = when (letter.personality) {
            Personality.RUSHER -> 0.52
            Personality.CHATTERBOX -> 0.30
            Personality.DAYDREAMER -> 0.24
            Personality.REGULAR -> 0.18
        }
        val transportBonus = when (letter.transport) {
            Transport.BOAT -> 0.16
            Transport.TRAIN -> 0.10
            Transport.AIRPLANE -> 0.10
            else -> 0.0
        }
        val threshold = ((base + transportBonus) * letter.adventureLevel.eventMultiplier)
            .coerceIn(0.05, 0.85)
        return roll(letter.id, "delay") < threshold
    }

    private fun departureNarrative(letter: Letter): String {
        val movement = when (letter.transport) {
            Transport.WALKING -> "My boots found the path"
            Transport.BICYCLE -> "The wheels began to turn"
            Transport.CAR -> "The engine settled into its rhythm"
            Transport.TRAIN -> "The rails started to hum"
            Transport.BOAT -> "The hull rocked away from the quay"
            Transport.AIRPLANE -> "The wheels left the runway"
        }
        val voice = when (letter.personality) {
            Personality.REGULAR ->
                "I sealed the letter and checked the route once more."
            Personality.RUSHER ->
                "No long goodbyes. The letter is tucked away and I am already moving."
            Personality.DAYDREAMER ->
                "I left with the morning light on my back and three places already on my mind."
            Personality.CHATTERBOX ->
                "I set off and immediately found someone to tell about the journey."
        }
        return "$movement out of ${letter.origin.name}. $voice The letter is safe with me."
    }

    private fun cityStopNarrative(letter: Letter, place: RoutePlace): String {
        val arrival = when (letter.transport) {
            Transport.TRAIN -> "The train eased into ${place.name}"
            Transport.CAR -> "I pulled into ${place.name}"
            Transport.BICYCLE -> "I rolled into ${place.name}"
            Transport.WALKING -> "I walked into ${place.name}"
            Transport.BOAT -> "We docked at ${place.name}"
            Transport.AIRPLANE -> "We touched down at ${place.name}"
        }
        val voice = when (letter.personality) {
            Personality.RUSHER -> "I did not stay long."
            Personality.DAYDREAMER -> "The light on the rooftops was worth the pause."
            Personality.CHATTERBOX -> "A shopkeeper asked where I was going, so I told the whole story."
            Personality.REGULAR -> "I checked the seal, stretched my legs and kept the letter close."
        }
        return "$arrival. $voice"
    }

    private fun cafeNarrative(letter: Letter, place: RoutePlace): String {
        val order = when (letter.personality) {
            Personality.RUSHER -> "an espresso I drank standing up"
            Personality.DAYDREAMER -> "a slow coffee by the window"
            Personality.CHATTERBOX -> "tea and a long conversation"
            Personality.REGULAR -> "a strong coffee"
        }
        return "In ${place.name} I found a small café and ordered $order. " +
            "The letter stayed dry in my bag while the town went about its morning."
    }

    private fun meetingNarrative(letter: Letter, place: RoutePlace): String {
        val who = when (letter.personality) {
            Personality.CHATTERBOX -> "a retired postman who knew every road in the region"
            Personality.DAYDREAMER -> "a painter setting up an easel by the square"
            Personality.RUSHER -> "a station guard who pointed me to the quickest platform"
            Personality.REGULAR -> "a friendly stranger with a very good map"
        }
        return "In ${place.name} I met $who. We talked about the weather and the way onward, " +
            "and I left with a better route and a lighter heart."
    }

    private fun restBreakProgress(
        letter: Letter,
        stops: List<RouteWaypoint>,
        index: Int,
    ): Float {
        val target = if (index == 0) {
            (0.42 + roll(letter.id, "rest-0-progress") * 0.14).toFloat()
        } else {
            (0.68 + roll(letter.id, "rest-1-progress") * 0.14).toFloat()
        }
        val nearestStop = stops.minByOrNull { kotlin.math.abs(it.progress - target) }
        return if (nearestStop != null && kotlin.math.abs(nearestStop.progress - target) < 0.08f) {
            (nearestStop.progress + 0.02f).coerceIn(0.15f, 0.86f)
        } else {
            target.coerceIn(0.15f, 0.86f)
        }
    }

    private fun restPlaceName(
        letter: Letter,
        stops: List<RouteWaypoint>,
        progress: Float,
        country: String,
    ): String {
        val nearest = nearestStopName(stops, progress)
        if (nearest != null) return nearest
        return when (letter.transport) {
            Transport.BOAT -> "the quiet deck"
            Transport.AIRPLANE -> "above the clouds"
            else -> country
        }
    }

    private fun restTitle(letter: Letter, placeName: String): String = when (letter.transport) {
        Transport.WALKING -> "Resting boots near $placeName"
        Transport.BICYCLE -> "A breather near $placeName"
        Transport.BOAT -> "Quiet watch on deck"
        Transport.AIRPLANE -> "A quiet stretch mid-flight"
        else -> "A rest break in $placeName"
    }

    private fun restNarrative(letter: Letter, placeName: String, country: String): String {
        val setting = when (letter.transport) {
            Transport.WALKING -> "I found a shaded bench near $placeName, untied my boots and checked the seal."
            Transport.BICYCLE -> "I leaned the bicycle against a stone wall near $placeName and drank some water."
            Transport.CAR -> "I pulled into a quiet overlook near $placeName to stretch my legs and check the map."
            Transport.TRAIN -> "I watched $country slide past the window near $placeName while the carriage grew quiet."
            Transport.BOAT -> "The sea settled into a gentle swell. I stepped out onto $placeName to catch my breath."
            Transport.AIRPLANE -> "The cabin lights dimmed $placeName. I tucked the letter close and rested for a while."
        }
        val voice = when (letter.personality) {
            Personality.RUSHER -> "Five minutes was enough — back on the move."
            Personality.DAYDREAMER -> "I lingered a little longer than planned, listening to the afternoon."
            Personality.CHATTERBOX -> "Even while resting I swapped travel tips with a fellow passenger."
            Personality.REGULAR -> "A steady pause keeps both messenger and letter in good shape."
        }
        return "$setting $voice"
    }

    private fun weatherTitle(letter: Letter): String = when (letter.transport) {
        Transport.BOAT -> "The sea turns"
        Transport.AIRPLANE -> "Turbulence above the clouds"
        Transport.BICYCLE, Transport.WALKING -> "The sky opens"
        else -> "The weather turns"
    }

    private fun weatherNarrative(letter: Letter, placeName: String, country: String): String {
        val where = when (placeName) {
            "the open sea", "above the clouds", "the open road" -> "$placeName ($country)"
            else -> "near $placeName in $country"
        }
        return when (letter.personality) {
            Personality.DAYDREAMER -> "The light shifted $where and a passing rain turned everything to silver."
            Personality.RUSHER -> "Rain, then wind, then more rain $where. I kept my head down and the letter dry."
            Personality.CHATTERBOX -> "Caught in a sudden shower $where, I ducked under an awning and waited it out with locals."
            Personality.REGULAR -> "A sudden shower caught me $where. I wrapped the letter in oilcloth and pressed on."
        }
    }

    private fun weatherPlace(letter: Letter, stops: List<RouteWaypoint>, progress: Float): String {
        val nearest = nearestStopName(stops, progress)
        return when (letter.transport) {
            Transport.BOAT -> "the open sea"
            Transport.AIRPLANE -> "above the clouds"
            else -> nearest ?: "the open road"
        }
    }

    private fun borderNarrative(letter: Letter, destination: RoutePlace): String {
        val crossing = when (letter.transport) {
            Transport.AIRPLANE ->
                "Below, the fields changed shape and the signs changed language: we are over ${destination.country}."
            Transport.BOAT ->
                "The coast changed colour and the charts said ${destination.country}."
            Transport.TRAIN ->
                "The train crossed into ${destination.country} with a long, satisfied sigh."
            Transport.CAR ->
                "The road crossed into ${destination.country} between one field and the next."
            Transport.BICYCLE ->
                "I pedalled over the border into ${destination.country} before I had finished my water."
            Transport.WALKING ->
                "I walked into ${destination.country} with the letter in my coat and the sun on my face."
        }
        val voice = when (letter.personality) {
            Personality.RUSHER -> "A new stamp, a new timetable, no time to stop."
            Personality.DAYDREAMER -> "I stopped to look back at the country I was leaving."
            Personality.CHATTERBOX -> "The border guard asked about the letter, and I told him the whole story."
            Personality.REGULAR -> "I checked the seal and adjusted my route."
        }
        return "$crossing $voice"
    }

    private fun delayNarrative(letter: Letter, stops: List<RouteWaypoint>, progress: Float): String {
        val place = nearestStopName(stops, progress) ?: "the road"
        val cause = when (letter.transport) {
            Transport.TRAIN -> "A signal failure held the train outside $place."
            Transport.BOAT -> "The tide turned late and we waited at $place."
            Transport.AIRPLANE -> "A long queue on the apron kept us on the ground at $place."
            Transport.CAR -> "A closed road sent me the long way around $place."
            Transport.BICYCLE -> "A slow puncture cost me twenty minutes near $place."
            Transport.WALKING -> "A washed-out path made me backtrack near $place."
        }
        val voice = when (letter.personality) {
            Personality.RUSHER -> "I counted every minute, but the letter was safe."
            Personality.DAYDREAMER -> "I found a bench and watched the clouds while I waited."
            Personality.CHATTERBOX -> "I made friends with the two people waiting beside me."
            Personality.REGULAR -> "It cost me a little time, but the route is still mine."
        }
        return "$cause $voice"
    }

    private fun approachNarrative(letter: Letter): String {
        val voice = when (letter.personality) {
            Personality.RUSHER -> "Almost there. I can already see the rooftops."
            Personality.DAYDREAMER -> "The rooftops of ${letter.destination.name} are close now, and the light is beautiful."
            Personality.CHATTERBOX -> "I told the last person on the road that I was nearly there."
            Personality.REGULAR -> "The rooftops of ${letter.destination.name} are close now. I can see the end of the road."
        }
        return "$voice The letter is still sealed."
    }

    private fun arrivalNarrative(letter: Letter): String {
        val voice = when (letter.personality) {
            Personality.RUSHER -> "Delivered. No ceremony, just the letter and the end of the road."
            Personality.DAYDREAMER -> "Delivered in ${letter.destination.name}. I stayed a moment to watch the light change."
            Personality.CHATTERBOX -> "Delivered in ${letter.destination.name}, after one last story at the door."
            Personality.REGULAR -> "Delivered in ${letter.destination.name}. The journey is complete."
        }
        return "$voice The words are yours now."
    }

    private fun nearestStopName(stops: List<RouteWaypoint>, progress: Float): String? {
        val nearest = stops.minByOrNull { kotlin.math.abs(it.progress - progress) } ?: return null
        return if (kotlin.math.abs(nearest.progress - progress) < 0.18f) nearest.place.name else null
    }

    private fun countryAtProgress(
        anchors: List<RoutePlace>,
        progresses: List<Float>,
        progress: Float,
    ): String {
        var country = anchors.firstOrNull()?.country ?: "En route"
        for (index in anchors.indices) {
            if (progresses[index] <= progress) {
                country = anchors[index].country
            } else {
                break
            }
        }
        return country
    }

    private fun normalizeLongitude(longitude: Double): Double {
        var value = longitude
        while (value > 180.0) value -= 360.0
        while (value < -180.0) value += 360.0
        return value
    }

    /** Stable across platforms; deliberately does not use Random or the clock. */
    private fun roll(letterId: String, key: String): Double {
        var hash = -2128831035
        val text = "$letterId|$key"
        for (character in text) {
            hash = hash xor character.code
            hash *= 16777619
        }
        return ((hash.toLong() and 0xFFFFFFFFL) % 1000L) / 1000.0
    }
}
