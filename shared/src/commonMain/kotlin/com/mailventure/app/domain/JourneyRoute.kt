package com.mailventure.app.domain

import com.mailventure.app.data.JourneyPlaces
import com.mailventure.app.model.City
import com.mailventure.app.model.Transport
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A place that can shape a route or become a stop. */
data class RoutePlace(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val coastal: Boolean = false,
    val rank: Int = 8,
)

/** A latitude/longitude point on a planned route. */
data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
)

/** An intermediate place with the fraction of the route where it is reached. */
data class RouteWaypoint(
    val place: RoutePlace,
    val progress: Float,
)

/**
 * A geographically believable journey path.
 *
 * The path is a dense great-circle polyline through real intermediate places,
 * not a straight screen-space line. Longitudes are unwrapped around the
 * antimeridian, so [points] can contain values outside -180..180; the map
 * handles the seam copies.
 */
data class JourneyRoute(
    val points: List<RoutePoint>,
    val waypoints: List<RouteWaypoint>,
) {
    val distanceKm: Double

    private val cumulativeKm: DoubleArray

    init {
        require(points.size >= 2) { "A route needs at least two points." }
        cumulativeKm = DoubleArray(points.size)
        var total = 0.0
        for (index in 1 until points.size) {
            val previous = points[index - 1]
            val current = points[index]
            total += JourneyMath.distanceKm(
                previous.latitude,
                previous.longitude,
                current.latitude,
                current.longitude,
            )
            cumulativeKm[index] = total
        }
        distanceKm = total.coerceAtLeast(0.0001)
    }

    fun positionAt(progress: Float): RoutePoint {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0f) return points.first()
        if (clamped >= 1f) return points.last()

        val target = clamped.toDouble() * distanceKm
        var index = 0
        while (index < points.size - 2 && cumulativeKm[index + 1] < target) {
            index += 1
        }
        val segmentStart = cumulativeKm[index]
        val segmentLength = (cumulativeKm[index + 1] - segmentStart).coerceAtLeast(0.000001)
        val fraction = ((target - segmentStart) / segmentLength).coerceIn(0.0, 1.0)
        val start = points[index]
        val end = points[index + 1]
        return RoutePoint(
            latitude = start.latitude + (end.latitude - start.latitude) * fraction,
            longitude = start.longitude + (end.longitude - start.longitude) * fraction,
        )
    }

    /** Progress of a sampled point, measured by distance rather than index. */
    fun progressAt(index: Int): Float =
        (cumulativeKm[index.coerceIn(0, points.lastIndex)] / distanceKm).toFloat()

    /**
     * Splits the path at [progress] so the map can draw the travelled and
     * remaining halves with different styles.
     */
    fun splitAt(progress: Float): Pair<List<RoutePoint>, List<RoutePoint>> {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped <= 0f) return listOf(points.first()) to points
        if (clamped >= 1f) return points to listOf(points.last())

        val target = clamped.toDouble() * distanceKm
        var index = 0
        while (index < points.size - 2 && cumulativeKm[index + 1] < target) {
            index += 1
        }
        val split = positionAt(clamped)

        val travelled = ArrayList<RoutePoint>(index + 2)
        for (position in 0..index) travelled += points[position]
        if (travelled.last() != split) travelled += split

        val remaining = ArrayList<RoutePoint>(points.size - index + 1)
        remaining += split
        for (position in index + 1 until points.size) {
            if (remaining.last() != points[position]) remaining += points[position]
        }
        return travelled to remaining
    }
}

/**
 * Plans the route once per letter and transport. It is deterministic, so the
 * sender and recipient always see the same path and the same stop order.
 */
object RoutePlanner {

    private const val EARTH_RADIUS_KM = 6371.0
    private const val SAMPLE_KM = 85.0
    private const val MIN_ROUTE_KM = 60.0

    private data class Candidate(
        val place: RoutePlace,
        val along: Double,
        val crossKm: Double,
    )

    private data class Options(
        val corridorKm: Double,
        val maxStops: Int,
        val minSpacing: Double,
        val coastalOnly: Boolean = false,
    )

    fun plan(origin: City, destination: City, transport: Transport): JourneyRoute {
        val start = origin.toRoutePlace()
        val end = destination.toRoutePlace()
        val directKm = JourneyMath.distanceKm(
            start.latitude,
            start.longitude,
            end.latitude,
            end.longitude,
        )

        val anchors = buildList {
            add(start)
            if (directKm >= MIN_ROUTE_KM) {
                addAll(selectStops(start, end, transport))
            }
            add(end)
        }

        val rawPoints = mutableListOf<RoutePoint>()
        val anchorIndices = mutableListOf<Int>()
        anchors.forEachIndexed { index, place ->
            if (index == 0) {
                rawPoints += RoutePoint(place.latitude, place.longitude)
                anchorIndices += 0
            } else {
                val previous = anchors[index - 1]
                appendGreatCircle(rawPoints, previous, place)
                anchorIndices += rawPoints.lastIndex
            }
        }

        val points = unwrapLongitudes(rawPoints)
        val provisional = JourneyRoute(points = points, waypoints = emptyList())
        val waypoints = anchors.mapIndexedNotNull { index, place ->
            if (index == 0 || index == anchors.lastIndex) return@mapIndexedNotNull null
            RouteWaypoint(
                place = place,
                progress = provisional.progressAt(anchorIndices[index]),
            )
        }
        return JourneyRoute(points = points, waypoints = waypoints)
    }

    private fun City.toRoutePlace() = RoutePlace(
        name = name,
        country = country,
        latitude = latitude,
        longitude = longitude,
        rank = 1,
    )

    private fun selectStops(
        origin: RoutePlace,
        destination: RoutePlace,
        transport: Transport,
    ): List<RoutePlace> {
        val options = when (transport) {
            Transport.AIRPLANE -> return emptyList()
            Transport.TRAIN -> Options(corridorKm = 80.0, maxStops = 6, minSpacing = 0.08)
            Transport.CAR -> Options(corridorKm = 100.0, maxStops = 5, minSpacing = 0.10)
            Transport.BICYCLE -> Options(corridorKm = 70.0, maxStops = 4, minSpacing = 0.12)
            Transport.WALKING -> Options(corridorKm = 45.0, maxStops = 3, minSpacing = 0.15)
            Transport.BOAT -> Options(
                corridorKm = 260.0,
                maxStops = 4,
                minSpacing = 0.12,
                coastalOnly = true,
            )
        }

        val directAngle = angularDistance(origin, destination)
        if (directAngle <= 0.0) return emptyList()

        val candidates = JourneyPlaces.all.asSequence()
            .filter { !(it.name == origin.name && it.country == origin.country) }
            .filter { !(it.name == destination.name && it.country == destination.country) }
            .filter { !options.coastalOnly || it.coastal }
            .mapNotNull { place ->
                val along = alongTrackFraction(origin, destination, place)
                if (along !in 0.05..0.95) return@mapNotNull null
                val cross = abs(crossTrackKm(origin, destination, place))
                if (cross > options.corridorKm) return@mapNotNull null
                Candidate(place, along, cross)
            }
            .sortedWith(compareBy<Candidate>({ it.crossKm }, { it.place.rank }))
            .toList()

        val selected = mutableListOf<Candidate>()
        for (candidate in candidates) {
            if (selected.size >= options.maxStops) break
            if (selected.any { abs(it.along - candidate.along) < options.minSpacing }) continue
            selected += candidate
        }
        return selected.sortedBy { it.along }.map { it.place }
    }

    private fun appendGreatCircle(
        points: MutableList<RoutePoint>,
        from: RoutePlace,
        to: RoutePlace,
    ) {
        val distance = JourneyMath.distanceKm(
            from.latitude,
            from.longitude,
            to.latitude,
            to.longitude,
        )
        val steps = ceil(distance / SAMPLE_KM).toInt().coerceIn(2, 64)
        for (step in 1..steps) {
            points += interpolateGreatCircle(from, to, step.toDouble() / steps)
        }
    }

    private fun interpolateGreatCircle(
        from: RoutePlace,
        to: RoutePlace,
        fraction: Double,
    ): RoutePoint {
        val lat1 = from.latitude.toRadians()
        val lon1 = from.longitude.toRadians()
        val lat2 = to.latitude.toRadians()
        val lon2 = to.longitude.toRadians()
        val delta = angularDistance(from, to)
        if (delta < 1e-9) return RoutePoint(from.latitude, from.longitude)

        val a = sin((1.0 - fraction) * delta) / sin(delta)
        val b = sin(fraction * delta) / sin(delta)
        val x = a * cos(lat1) * cos(lon1) + b * cos(lat2) * cos(lon2)
        val y = a * cos(lat1) * sin(lon1) + b * cos(lat2) * sin(lon2)
        val z = a * sin(lat1) + b * sin(lat2)
        val latitude = atan2(z, sqrt(x * x + y * y)).toDegrees()
        val longitude = atan2(y, x).toDegrees()
        return RoutePoint(latitude, longitude)
    }

    private fun unwrapLongitudes(points: List<RoutePoint>): List<RoutePoint> {
        if (points.isEmpty()) return points
        val result = ArrayList<RoutePoint>(points.size)
        var previous = points.first().longitude
        for (point in points) {
            var longitude = point.longitude
            while (longitude - previous > 180.0) longitude -= 360.0
            while (longitude - previous < -180.0) longitude += 360.0
            result += RoutePoint(point.latitude, longitude)
            previous = longitude
        }
        return result
    }

    private fun angularDistance(from: RoutePlace, to: RoutePlace): Double {
        val lat1 = from.latitude.toRadians()
        val lat2 = to.latitude.toRadians()
        val deltaLat = (to.latitude - from.latitude).toRadians()
        val deltaLon = (to.longitude - from.longitude).toRadians()
        val a = sin(deltaLat / 2.0) * sin(deltaLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0) * sin(deltaLon / 2.0)
        return 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }

    private fun bearing(from: RoutePlace, to: RoutePlace): Double {
        val lat1 = from.latitude.toRadians()
        val lat2 = to.latitude.toRadians()
        val deltaLon = (to.longitude - from.longitude).toRadians()
        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        return atan2(y, x)
    }

    /** Signed distance along the great-circle path as a fraction of the route. */
    private fun alongTrackFraction(
        origin: RoutePlace,
        destination: RoutePlace,
        point: RoutePlace,
    ): Double {
        val total = angularDistance(origin, destination)
        if (total <= 0.0) return 0.0
        val toPoint = angularDistance(origin, point)
        val bearingOriginToPoint = bearing(origin, point)
        val bearingOriginToDestination = bearing(origin, destination)
        val along = atan2(
            sin(toPoint) * cos(bearingOriginToPoint - bearingOriginToDestination),
            cos(toPoint),
        )
        return along / total
    }

    /** Perpendicular distance from a point to the great-circle path, in km. */
    private fun crossTrackKm(
        origin: RoutePlace,
        destination: RoutePlace,
        point: RoutePlace,
    ): Double {
        val toPoint = angularDistance(origin, point)
        val bearingOriginToPoint = bearing(origin, point)
        val bearingOriginToDestination = bearing(origin, destination)
        val cross = asin(
            sin(toPoint) * sin(bearingOriginToPoint - bearingOriginToDestination),
        )
        return cross * EARTH_RADIUS_KM
    }

    private fun Double.toRadians(): Double = this * PI / 180.0

    private fun Double.toDegrees(): Double = this * 180.0 / PI
}
